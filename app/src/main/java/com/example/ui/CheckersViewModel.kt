package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.UserPreferencesRepository
import com.example.data.UserSettings
import com.example.game.AiDifficulty
import com.example.game.BoardState
import com.example.game.BoardThemeId
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.GameMode
import com.example.game.GameOutcome
import com.example.game.Move
import com.example.game.Player
import com.example.game.Position
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    LOBBY,
    GAME
}

enum class HapticEvent {
    SELECT,
    MOVE,
    CAPTURE,
    KING_PROMOTION,
    VICTORY
}

data class SessionScore(
    val crimsonWins: Int = 0,
    val ivoryWins: Int = 0,
    val draws: Int = 0
)

data class CheckersUiState(
    val screen: AppScreen = AppScreen.LOBBY,
    val settings: UserSettings = UserSettings(),
    val selectedDifficulty: AiDifficulty = AiDifficulty.CLUB,
    val selectedHumanSide: Player = Player.CRIMSON,
    val gameMode: GameMode = GameMode.VS_AI,
    val humanSide: Player = Player.CRIMSON,
    val difficulty: AiDifficulty = AiDifficulty.CLUB,
    val boardState: BoardState = CheckersEngine.createInitialState(),
    val hasActiveMatch: Boolean = false,
    val selectedPosition: Position? = null,
    val legalMovesForSelected: List<Move> = emptyList(),
    val mandatoryJumpOrigins: Set<Position> = emptySet(),
    val hintMove: Move? = null,
    val isAiThinking: Boolean = false,
    val isComputingHint: Boolean = false,
    val isBoardFlipped: Boolean = false,
    val canUndo: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showOutcomeModal: Boolean = false,
    val sessionScore: SessionScore = SessionScore()
)

class CheckersViewModel(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CheckersUiState())
    val uiState: StateFlow<CheckersUiState> = _uiState.asStateFlow()

    private val _hapticEvents = MutableSharedFlow<HapticEvent>(extraBufferCapacity = 4)
    val hapticEvents: SharedFlow<HapticEvent> = _hapticEvents.asSharedFlow()

    private val undoStack = ArrayDeque<BoardState>()
    private var aiJob: Job? = null
    private var hintJob: Job? = null
    private var initializedDifficultyFromPrefs = false

    init {
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collect { loadedSettings ->
                _uiState.update { current ->
                    val updatedDifficulty = if (!initializedDifficultyFromPrefs) {
                        initializedDifficultyFromPrefs = true
                        loadedSettings.defaultDifficulty
                    } else {
                        current.selectedDifficulty
                    }
                    val newMandatory = CheckersEngine.getMandatoryJumpOrigins(
                        current.boardState,
                        loadedSettings.rules
                    )
                    val refreshedMoves = current.selectedPosition?.let { pos ->
                        CheckersEngine.getLegalMovesForPosition(
                            current.boardState,
                            pos,
                            loadedSettings.rules
                        )
                    } ?: emptyList()

                    current.copy(
                        settings = loadedSettings,
                        selectedDifficulty = updatedDifficulty,
                        mandatoryJumpOrigins = newMandatory,
                        legalMovesForSelected = refreshedMoves
                    )
                }
            }
        }
    }

    fun selectLobbyDifficulty(difficulty: AiDifficulty) {
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
        viewModelScope.launch { preferencesRepository.updateDefaultDifficulty(difficulty) }
    }

    fun selectLobbyHumanSide(side: Player) {
        _uiState.update { it.copy(selectedHumanSide = side) }
    }

    fun startNewMatch(mode: GameMode) {
        cancelAsyncWork()
        undoStack.clear()
        val current = _uiState.value
        val freshBoard = CheckersEngine.createInitialState()
        val humanSide = if (mode == GameMode.VS_AI) current.selectedHumanSide else Player.CRIMSON
        val flipped = mode == GameMode.VS_AI && humanSide == Player.IVORY

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = mode,
                humanSide = humanSide,
                difficulty = current.selectedDifficulty,
                boardState = freshBoard,
                hasActiveMatch = true,
                selectedPosition = null,
                legalMovesForSelected = emptyList(),
                mandatoryJumpOrigins = CheckersEngine.getMandatoryJumpOrigins(freshBoard, it.settings.rules),
                hintMove = null,
                isAiThinking = false,
                isComputingHint = false,
                isBoardFlipped = flipped,
                canUndo = false,
                showOutcomeModal = false
            )
        }
        maybeScheduleAiTurn()
    }

    fun resumeMatch() {
        _uiState.update { it.copy(screen = AppScreen.GAME) }
        maybeScheduleAiTurn()
    }

    fun returnToLobby() {
        cancelAsyncWork()
        _uiState.update {
            it.copy(
                screen = AppScreen.LOBBY,
                isAiThinking = false,
                isComputingHint = false,
                hintMove = null
            )
        }
    }

    fun restartCurrentMatch() {
        cancelAsyncWork()
        undoStack.clear()
        val current = _uiState.value
        val freshBoard = CheckersEngine.createInitialState()
        _uiState.update {
            it.copy(
                boardState = freshBoard,
                hasActiveMatch = true,
                selectedPosition = null,
                legalMovesForSelected = emptyList(),
                mandatoryJumpOrigins = CheckersEngine.getMandatoryJumpOrigins(freshBoard, it.settings.rules),
                hintMove = null,
                isAiThinking = false,
                isComputingHint = false,
                canUndo = false,
                showOutcomeModal = false
            )
        }
        maybeScheduleAiTurn()
    }

    fun toggleBoardFlip() {
        _uiState.update { it.copy(isBoardFlipped = !it.isBoardFlipped) }
        emitHaptic(HapticEvent.SELECT)
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettingsSheet = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsSheet = false) }
    }

    fun dismissOutcomeModal() {
        _uiState.update { it.copy(showOutcomeModal = false) }
    }

    fun onSquareClicked(position: Position) {
        val state = _uiState.value
        if (state.boardState.outcome != GameOutcome.Ongoing) return
        if (state.isAiThinking) return
        if (state.gameMode == GameMode.VS_AI && state.boardState.currentTurn != state.humanSide) return

        val rules = state.settings.rules
        val board = state.boardState

        // 1. If the user tapped a legal move destination for the selected piece, execute the move.
        val matchingMove = state.legalMovesForSelected.firstOrNull { it.to == position }
        if (matchingMove != null) {
            executeMove(matchingMove, recordUndo = true)
            return
        }

        // 2. If mid-chain jump, lock selection to the active jumping piece.
        val chainPos = board.chainJumpPosition
        if (chainPos != null) {
            val chainMoves = CheckersEngine.getLegalMovesForPosition(board, chainPos, rules)
            _uiState.update {
                it.copy(
                    selectedPosition = chainPos,
                    legalMovesForSelected = chainMoves,
                    hintMove = null
                )
            }
            return
        }

        // 3. Otherwise, select a friendly piece if it has legal moves (or deselect if tapping the same piece).
        val clickedPiece = board.pieces[position]
        if (clickedPiece != null && clickedPiece.owner == board.currentTurn) {
            if (position == state.selectedPosition) {
                _uiState.update {
                    it.copy(selectedPosition = null, legalMovesForSelected = emptyList(), hintMove = null)
                }
                return
            }

            val pieceMoves = CheckersEngine.getLegalMovesForPosition(board, position, rules)
            if (pieceMoves.isNotEmpty()) {
                emitHaptic(HapticEvent.SELECT)
                _uiState.update {
                    it.copy(
                        selectedPosition = position,
                        legalMovesForSelected = pieceMoves,
                        hintMove = null
                    )
                }
            } else {
                // Piece has no legal moves (e.g. another piece has a mandatory capture)
                _uiState.update {
                    it.copy(selectedPosition = null, legalMovesForSelected = emptyList(), hintMove = null)
                }
            }
        } else {
            _uiState.update {
                it.copy(selectedPosition = null, legalMovesForSelected = emptyList())
            }
        }
    }

    fun undoLastMove() {
        val state = _uiState.value
        if (undoStack.isEmpty()) return
        cancelAsyncWork()

        var restored: BoardState = undoStack.removeLast()
        if (state.gameMode == GameMode.VS_AI) {
            // Unwind back to the human player's turn so undo feels intuitive
            while (restored.currentTurn != state.humanSide && undoStack.isNotEmpty()) {
                restored = undoStack.removeLast()
            }
        }

        val rules = state.settings.rules
        val chainPos = restored.chainJumpPosition
        val restoredSelection = chainPos
        val restoredMoves = chainPos?.let {
            CheckersEngine.getLegalMovesForPosition(restored, it, rules)
        } ?: emptyList()

        emitHaptic(HapticEvent.SELECT)
        _uiState.update {
            it.copy(
                boardState = restored,
                selectedPosition = restoredSelection,
                legalMovesForSelected = restoredMoves,
                mandatoryJumpOrigins = CheckersEngine.getMandatoryJumpOrigins(restored, rules),
                hintMove = null,
                isAiThinking = false,
                isComputingHint = false,
                canUndo = undoStack.isNotEmpty(),
                showOutcomeModal = false
            )
        }

        if (state.gameMode == GameMode.VS_AI && restored.currentTurn != state.humanSide) {
            maybeScheduleAiTurn()
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.isAiThinking || state.isComputingHint) return
        if (state.boardState.outcome != GameOutcome.Ongoing) return
        if (state.gameMode == GameMode.VS_AI && state.boardState.currentTurn != state.humanSide) return

        hintJob?.cancel()
        _uiState.update { it.copy(isComputingHint = true) }

        val snapshot = state.boardState
        val rules = state.settings.rules
        hintJob = viewModelScope.launch {
            val recommended = withContext(Dispatchers.Default) {
                CheckersAi.chooseBestMove(
                    state = snapshot,
                    rules = rules,
                    difficulty = AiDifficulty.CLUB
                )
            }
            _uiState.update { current ->
                if (current.boardState != snapshot) {
                    current.copy(isComputingHint = false)
                } else {
                    val selectedMoves = recommended?.from?.let { origin ->
                        CheckersEngine.getLegalMovesForPosition(snapshot, origin, rules)
                    } ?: emptyList()
                    current.copy(
                        isComputingHint = false,
                        hintMove = recommended,
                        selectedPosition = recommended?.from,
                        legalMovesForSelected = selectedMoves
                    )
                }
            }
            if (recommended != null) {
                emitHaptic(HapticEvent.SELECT)
            }
        }
    }

    fun updateBoardTheme(theme: BoardThemeId) {
        viewModelScope.launch { preferencesRepository.updateBoardTheme(theme) }
    }

    fun updateForcedCapture(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateForcedCapture(enabled) }
    }

    fun updateFlyingKings(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateFlyingKings(enabled) }
    }

    fun updateShowMoveHints(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateShowMoveHints(enabled) }
    }

    fun updateShowCoordinates(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateShowCoordinates(enabled) }
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateHapticsEnabled(enabled) }
    }

    private fun executeMove(move: Move, recordUndo: Boolean) {
        hintJob?.cancel()
        val current = _uiState.value
        val previousBoard = current.boardState
        if (recordUndo) {
            undoStack.addLast(previousBoard)
        }

        val rules = current.settings.rules
        val nextBoard = CheckersEngine.applyMove(previousBoard, move, rules)

        // Emit tactile feedback appropriate for what just happened
        when {
            nextBoard.outcome != GameOutcome.Ongoing -> emitHaptic(HapticEvent.VICTORY)
            nextBoard.lastMove?.promotesToKing == true -> emitHaptic(HapticEvent.KING_PROMOTION)
            move.isCapture -> emitHaptic(HapticEvent.CAPTURE)
            else -> emitHaptic(HapticEvent.MOVE)
        }

        val updatedScore = when (val outcome = nextBoard.outcome) {
            is GameOutcome.Win -> {
                if (outcome.winner == Player.CRIMSON) {
                    current.sessionScore.copy(crimsonWins = current.sessionScore.crimsonWins + 1)
                } else {
                    current.sessionScore.copy(ivoryWins = current.sessionScore.ivoryWins + 1)
                }
            }
            is GameOutcome.Draw -> current.sessionScore.copy(draws = current.sessionScore.draws + 1)
            GameOutcome.Ongoing -> current.sessionScore
        }

        val isHumanStillChaining = nextBoard.chainJumpPosition != null &&
            (current.gameMode == GameMode.PASS_AND_PLAY || nextBoard.currentTurn == current.humanSide)

        val autoSelectPos = if (isHumanStillChaining) nextBoard.chainJumpPosition else null
        val autoSelectMoves = autoSelectPos?.let {
            CheckersEngine.getLegalMovesForPosition(nextBoard, it, rules)
        } ?: emptyList()

        _uiState.update {
            it.copy(
                boardState = nextBoard,
                selectedPosition = autoSelectPos,
                legalMovesForSelected = autoSelectMoves,
                mandatoryJumpOrigins = CheckersEngine.getMandatoryJumpOrigins(nextBoard, rules),
                hintMove = null,
                isComputingHint = false,
                canUndo = undoStack.isNotEmpty(),
                showOutcomeModal = nextBoard.outcome != GameOutcome.Ongoing,
                sessionScore = updatedScore
            )
        }

        maybeScheduleAiTurn()
    }

    private fun maybeScheduleAiTurn() {
        val state = _uiState.value
        if (state.screen != AppScreen.GAME) return
        if (state.gameMode != GameMode.VS_AI) return
        if (state.boardState.outcome != GameOutcome.Ongoing) return
        if (state.boardState.currentTurn == state.humanSide) {
            _uiState.update { it.copy(isAiThinking = false) }
            return
        }

        aiJob?.cancel()
        val isChainHop = state.boardState.chainJumpPosition != null
        val snapshot = state.boardState
        val rules = state.settings.rules
        val difficulty = state.difficulty

        _uiState.update { it.copy(isAiThinking = true, selectedPosition = null, legalMovesForSelected = emptyList()) }

        aiJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val chosenMove = withContext(Dispatchers.Default) {
                CheckersAi.chooseBestMove(
                    state = snapshot,
                    rules = rules,
                    difficulty = difficulty
                )
            }
            val elapsed = System.currentTimeMillis() - startTime
            val minDelayMs = if (isChainHop) 340L else 430L
            if (elapsed < minDelayMs) {
                delay(minDelayMs - elapsed)
            }

            if (chosenMove != null && _uiState.value.boardState == snapshot) {
                _uiState.update { it.copy(isAiThinking = false) }
                // Record AI moves only if undoStack is non-empty, or keep undo focused on human turns.
                executeMove(chosenMove, recordUndo = false)
            } else {
                _uiState.update { it.copy(isAiThinking = false) }
            }
        }
    }

    private fun emitHaptic(event: HapticEvent) {
        if (_uiState.value.settings.hapticsEnabled) {
            _hapticEvents.tryEmit(event)
        }
    }

    private fun cancelAsyncWork() {
        aiJob?.cancel()
        aiJob = null
        hintJob?.cancel()
        hintJob = null
    }

    override fun onCleared() {
        cancelAsyncWork()
        super.onCleared()
    }

    class Factory(
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CheckersViewModel(preferencesRepository) as T
        }
    }
}
