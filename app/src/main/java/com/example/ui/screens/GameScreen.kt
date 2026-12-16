package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AiDifficulty
import com.example.game.DrawReason
import com.example.game.GameMode
import com.example.game.GameOutcome
import com.example.game.Player
import com.example.game.Position
import com.example.game.WinReason
import com.example.ui.CheckersUiState
import com.example.ui.components.ActionControlDock
import com.example.ui.components.CheckersBoard
import com.example.ui.components.MiniCheckerIcon
import com.example.ui.components.MoveHistoryStrip
import com.example.ui.components.PlayerHudCard
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.EspressoSurface
import com.example.ui.theme.boardPaletteFor

@Composable
fun GameScreen(
    uiState: CheckersUiState,
    onSquareClick: (Position) -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToLobby: () -> Unit,
    onDismissOutcome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (uiState.showOutcomeModal) {
            onDismissOutcome()
        } else {
            onBackToLobby()
        }
    }

    val palette = boardPaletteFor(uiState.settings.boardTheme)
    val board = uiState.boardState

    // Determine which side sits visually at the top vs bottom of the screen.
    val bottomPlayer = if (uiState.isBoardFlipped) Player.IVORY else Player.CRIMSON
    val topPlayer = bottomPlayer.opponent()

    val crimsonAdvantage = (board.crimsonCount - board.ivoryCount).coerceAtLeast(0)
    val ivoryAdvantage = (board.ivoryCount - board.crimsonCount).coerceAtLeast(0)

    val canHumanInteract = board.outcome == GameOutcome.Ongoing &&
        !uiState.isAiThinking &&
        (uiState.gameMode == GameMode.PASS_AND_PLAY || board.currentTurn == uiState.humanSide)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EspressoSurface, EspressoBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isWideLayout = maxWidth >= 680.dp && maxWidth > maxHeight

            if (isWideLayout) {
                // Tablet / landscape two-pane layout
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        CheckersBoard(
                            pieces = board.pieces,
                            selectedPosition = uiState.selectedPosition,
                            legalMovesForSelected = uiState.legalMovesForSelected,
                            mandatoryJumpOrigins = uiState.mandatoryJumpOrigins,
                            lastMove = board.lastMove,
                            hintMove = uiState.hintMove,
                            palette = palette,
                            isFlipped = uiState.isBoardFlipped,
                            showMoveHints = uiState.settings.showMoveHints,
                            showCoordinates = uiState.settings.showCoordinates,
                            isInteractionEnabled = canHumanInteract,
                            onSquareClick = onSquareClick,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GameTopBar(
                            uiState = uiState,
                            onBackToLobby = onBackToLobby
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PlayerBannerFor(
                                player = topPlayer,
                                uiState = uiState,
                                advantage = if (topPlayer == Player.CRIMSON) crimsonAdvantage else ivoryAdvantage
                            )
                            MoveHistoryStrip(moves = board.moveHistory)
                            PlayerBannerFor(
                                player = bottomPlayer,
                                uiState = uiState,
                                advantage = if (bottomPlayer == Player.CRIMSON) crimsonAdvantage else ivoryAdvantage
                            )
                        }
                        ActionControlDock(
                            canUndo = uiState.canUndo && !uiState.isAiThinking,
                            canHint = canHumanInteract && !uiState.isComputingHint,
                            onUndo = onUndo,
                            onHint = onHint,
                            onFlip = onFlip,
                            onRestart = onRestart,
                            onSettings = onOpenSettings
                        )
                    }
                }
            } else {
                // Handheld portrait tabletop layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    GameTopBar(
                        uiState = uiState,
                        onBackToLobby = onBackToLobby
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerBannerFor(
                            player = topPlayer,
                            uiState = uiState,
                            advantage = if (topPlayer == Player.CRIMSON) crimsonAdvantage else ivoryAdvantage
                        )
                        MoveHistoryStrip(moves = board.moveHistory)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CheckersBoard(
                            pieces = board.pieces,
                            selectedPosition = uiState.selectedPosition,
                            legalMovesForSelected = uiState.legalMovesForSelected,
                            mandatoryJumpOrigins = uiState.mandatoryJumpOrigins,
                            lastMove = board.lastMove,
                            hintMove = uiState.hintMove,
                            palette = palette,
                            isFlipped = uiState.isBoardFlipped,
                            showMoveHints = uiState.settings.showMoveHints,
                            showCoordinates = uiState.settings.showCoordinates,
                            isInteractionEnabled = canHumanInteract,
                            onSquareClick = onSquareClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerBannerFor(
                            player = bottomPlayer,
                            uiState = uiState,
                            advantage = if (bottomPlayer == Player.CRIMSON) crimsonAdvantage else ivoryAdvantage
                        )
                        ActionControlDock(
                            canUndo = uiState.canUndo && !uiState.isAiThinking,
                            canHint = canHumanInteract && !uiState.isComputingHint,
                            onUndo = onUndo,
                            onHint = onHint,
                            onFlip = onFlip,
                            onRestart = onRestart,
                            onSettings = onOpenSettings
                        )
                    }
                }
            }
        }

        // Victory / Draw overlay modal
        AnimatedVisibility(
            visible = uiState.showOutcomeModal && board.outcome != GameOutcome.Ongoing,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            OutcomeOverlay(
                outcome = board.outcome,
                moveCount = board.moveHistory.size,
                sessionCrimsonWins = uiState.sessionScore.crimsonWins,
                sessionIvoryWins = uiState.sessionScore.ivoryWins,
                onPlayAgain = onRestart,
                onBackToLobby = onBackToLobby,
                onReviewBoard = onDismissOutcome
            )
        }
    }
}

@Composable
private fun GameTopBar(
    uiState: CheckersUiState,
    onBackToLobby: () -> Unit
) {
    val modeLabel = if (uiState.gameMode == GameMode.VS_AI) {
        val diffName = when (uiState.difficulty) {
            AiDifficulty.CASUAL -> stringResource(R.string.difficulty_casual)
            AiDifficulty.CLUB -> stringResource(R.string.difficulty_club)
            AiDifficulty.MASTER -> stringResource(R.string.difficulty_master)
        }
        "AI · $diffName"
    } else {
        stringResource(R.string.play_pass_and_play)
    }

    val scoreText = "${uiState.sessionScore.crimsonWins} – ${uiState.sessionScore.ivoryWins}"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBackToLobby,
            modifier = Modifier.testTag("back_to_lobby_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = modeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniCheckerIcon(player = Player.CRIMSON, modifier = Modifier.size(12.dp))
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MiniCheckerIcon(player = Player.IVORY, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun PlayerBannerFor(
    player: Player,
    uiState: CheckersUiState,
    advantage: Int
) {
    val board = uiState.boardState
    val isTurn = board.outcome == GameOutcome.Ongoing && board.currentTurn == player
    val isAiPlayer = uiState.gameMode == GameMode.VS_AI && player != uiState.humanSide

    val name = when {
        uiState.gameMode == GameMode.VS_AI && !isAiPlayer -> stringResource(R.string.player_you)
        uiState.gameMode == GameMode.VS_AI && isAiPlayer -> {
            val diffName = when (uiState.difficulty) {
                AiDifficulty.CASUAL -> stringResource(R.string.difficulty_casual)
                AiDifficulty.CLUB -> stringResource(R.string.difficulty_club)
                AiDifficulty.MASTER -> stringResource(R.string.difficulty_master)
            }
            "${stringResource(R.string.player_ai)} · $diffName"
        }
        player == Player.CRIMSON -> "${stringResource(R.string.player_one)} · Crimson"
        else -> "${stringResource(R.string.player_two)} · Ivory"
    }

    val subtitle = when {
        board.outcome != GameOutcome.Ongoing -> {
            when (val out = board.outcome) {
                is GameOutcome.Win -> if (out.winner == player) "Victorious" else "Match ended"
                is GameOutcome.Draw -> "Draw"
                GameOutcome.Ongoing -> ""
            }
        }
        isTurn && isAiPlayer && uiState.isAiThinking -> stringResource(R.string.ai_thinking)
        isTurn && board.chainJumpPosition != null -> stringResource(R.string.multi_jump)
        isTurn && uiState.mandatoryJumpOrigins.isNotEmpty() -> stringResource(R.string.must_jump)
        isTurn && !isAiPlayer && uiState.gameMode == GameMode.VS_AI -> stringResource(R.string.your_turn)
        isTurn -> if (player == Player.CRIMSON) stringResource(R.string.turn_crimson) else stringResource(R.string.turn_ivory)
        else -> "Waiting"
    }

    val remaining = if (player == Player.CRIMSON) board.crimsonCount else board.ivoryCount
    val captured = if (player == Player.CRIMSON) board.capturedByCrimson else board.capturedByIvory

    PlayerHudCard(
        name = name,
        subtitle = subtitle,
        player = player,
        remainingPieces = remaining,
        capturedCount = captured,
        materialAdvantage = advantage,
        isActiveTurn = isTurn,
        isThinking = isTurn && uiState.isAiThinking
    )
}

@Composable
private fun OutcomeOverlay(
    outcome: GameOutcome,
    moveCount: Int,
    sessionCrimsonWins: Int,
    sessionIvoryWins: Int,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit,
    onReviewBoard: () -> Unit
) {
    val title = when (outcome) {
        is GameOutcome.Win -> if (outcome.winner == Player.CRIMSON) {
            stringResource(R.string.victory_crimson)
        } else {
            stringResource(R.string.victory_ivory)
        }
        is GameOutcome.Draw -> stringResource(R.string.victory_draw)
        GameOutcome.Ongoing -> ""
    }

    val reason = when (outcome) {
        is GameOutcome.Win -> when (outcome.reason) {
            WinReason.NO_PIECES -> stringResource(R.string.reason_no_pieces)
            WinReason.NO_MOVES -> stringResource(R.string.reason_no_moves)
        }
        is GameOutcome.Draw -> when (outcome.reason) {
            DrawReason.FORTY_MOVE_RULE -> stringResource(R.string.reason_forty_moves)
            DrawReason.THREEFOLD_REPETITION -> stringResource(R.string.reason_repetition)
        }
        GameOutcome.Ongoing -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(26.dp)
                )
                .testTag("outcome_modal"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (outcome) {
                    is GameOutcome.Win -> {
                        MiniCheckerIcon(
                            player = outcome.winner,
                            isKing = true,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    is GameOutcome.Draw -> {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Handshake,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    GameOutcome.Ongoing -> Unit
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$sessionCrimsonWins – $sessionIvoryWins",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "$moveCount moves",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("play_again_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_play_again),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReviewBoard,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_board_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = "View Board", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onBackToLobby,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("modal_lobby_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_back_lobby),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
