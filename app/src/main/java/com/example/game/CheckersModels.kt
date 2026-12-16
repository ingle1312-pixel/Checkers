package com.example.game

enum class Player {
    CRIMSON,
    IVORY;

    fun opponent(): Player = if (this == CRIMSON) IVORY else CRIMSON

    /** Forward row delta: CRIMSON starts at bottom (rows 5..7) and moves up (-1); IVORY moves down (+1). */
    val forwardRowDelta: Int
        get() = if (this == CRIMSON) -1 else 1

    /** Target row where a regular piece is promoted to a King. */
    val promotionRow: Int
        get() = if (this == CRIMSON) 0 else 7
}

data class Position(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7

    fun isDarkSquare(): Boolean = (row + col) % 2 == 1

    /** Classic 1..32 checkers square notation (top-left dark square is 1, bottom-right dark square is 32). */
    fun toNotationNumber(): Int = row * 4 + (col / 2) + 1
}

data class Piece(
    val id: Int,
    val owner: Player,
    val isKing: Boolean = false
)

data class Move(
    val from: Position,
    val to: Position,
    val captured: Position? = null,
    val promotesToKing: Boolean = false
) {
    val isCapture: Boolean get() = captured != null
}

data class GameRules(
    val forcedCapture: Boolean = true,
    val flyingKings: Boolean = false
)

enum class GameMode {
    VS_AI,
    PASS_AND_PLAY
}

enum class AiDifficulty(
    val searchDepth: Int,
    val mistakeProbability: Float
) {
    CASUAL(searchDepth = 2, mistakeProbability = 0.24f),
    CLUB(searchDepth = 4, mistakeProbability = 0.04f),
    MASTER(searchDepth = 6, mistakeProbability = 0f)
}

enum class WinReason {
    NO_PIECES,
    NO_MOVES
}

enum class DrawReason {
    FORTY_MOVE_RULE,
    THREEFOLD_REPETITION
}

sealed interface GameOutcome {
    data object Ongoing : GameOutcome
    data class Win(val winner: Player, val reason: WinReason) : GameOutcome
    data class Draw(val reason: DrawReason) : GameOutcome
}

data class MoveRecord(
    val moveNumber: Int,
    val player: Player,
    val notation: String,
    val isCapture: Boolean,
    val promoted: Boolean
)

data class BoardState(
    val pieces: Map<Position, Piece>,
    val currentTurn: Player = Player.CRIMSON,
    val chainJumpPosition: Position? = null,
    val halfMoveClock: Int = 0,
    val positionCounts: Map<String, Int> = emptyMap(),
    val moveHistory: List<MoveRecord> = emptyList(),
    val lastMove: Move? = null,
    val capturedByCrimson: Int = 0,
    val capturedByIvory: Int = 0,
    val outcome: GameOutcome = GameOutcome.Ongoing
) {
    val crimsonCount: Int
        get() = pieces.values.count { it.owner == Player.CRIMSON }

    val ivoryCount: Int
        get() = pieces.values.count { it.owner == Player.IVORY }
}

enum class BoardThemeId {
    WALNUT,
    EMERALD,
    SLATE
}
