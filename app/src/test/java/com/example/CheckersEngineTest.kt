package com.example

import com.example.game.AiDifficulty
import com.example.game.BoardState
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.GameOutcome
import com.example.game.GameRules
import com.example.game.Piece
import com.example.game.Player
import com.example.game.Position
import com.example.game.WinReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckersEngineTest {

    @Test
    fun initialBoardHasTwelvePiecesPerSideAndSevenOpeningMoves() {
        val state = CheckersEngine.createInitialState()
        assertEquals(12, state.crimsonCount)
        assertEquals(12, state.ivoryCount)
        assertEquals(Player.CRIMSON, state.currentTurn)

        val openingMoves = CheckersEngine.getLegalMoves(state, GameRules())
        assertEquals(7, openingMoves.size)
        assertTrue(openingMoves.none { it.isCapture })
    }

    @Test
    fun forcedCaptureFiltersOutQuietMoves() {
        val pieces = mapOf(
            Position(5, 2) to Piece(1, Player.CRIMSON),
            Position(4, 3) to Piece(2, Player.IVORY),
            Position(6, 5) to Piece(3, Player.CRIMSON)
        )
        val state = BoardState(pieces = pieces, currentTurn = Player.CRIMSON)

        val forcedMoves = CheckersEngine.getLegalMoves(state, GameRules(forcedCapture = true))
        assertEquals(1, forcedMoves.size)
        assertTrue(forcedMoves.first().isCapture)
        assertEquals(Position(3, 4), forcedMoves.first().to)

        val optionalMoves = CheckersEngine.getLegalMoves(state, GameRules(forcedCapture = false))
        assertTrue(optionalMoves.size > 1)
    }

    @Test
    fun multiJumpKeepsSameTurnUntilChainFinishes() {
        val pieces = mapOf(
            Position(6, 1) to Piece(1, Player.CRIMSON),
            Position(5, 2) to Piece(2, Player.IVORY),
            Position(3, 4) to Piece(3, Player.IVORY)
        )
        val rules = GameRules(forcedCapture = true)
        val initial = BoardState(pieces = pieces, currentTurn = Player.CRIMSON)

        val firstJump = CheckersEngine.getLegalMoves(initial, rules).single()
        val midChain = CheckersEngine.applyMove(initial, firstJump, rules)

        assertEquals(Player.CRIMSON, midChain.currentTurn)
        assertEquals(Position(4, 3), midChain.chainJumpPosition)

        val secondJump = CheckersEngine.getLegalMoves(midChain, rules).single()
        val afterChain = CheckersEngine.applyMove(midChain, secondJump, rules)

        assertNull(afterChain.chainJumpPosition)
        assertEquals(GameOutcome.Win(Player.CRIMSON, WinReason.NO_PIECES), afterChain.outcome)
        assertEquals("25×18×11", afterChain.moveHistory.single().notation)
    }

    @Test
    fun reachingBackRankPromotesToKingAndEndsChain() {
        val pieces = mapOf(
            Position(2, 3) to Piece(1, Player.CRIMSON),
            Position(1, 4) to Piece(2, Player.IVORY),
            Position(1, 6) to Piece(3, Player.IVORY)
        )
        val rules = GameRules(forcedCapture = true)
        val state = BoardState(pieces = pieces, currentTurn = Player.CRIMSON)

        val captureMove = CheckersEngine.getLegalMoves(state, rules).single()
        val afterPromotion = CheckersEngine.applyMove(state, captureMove, rules)

        val promoted = afterPromotion.pieces[Position(0, 5)]
        assertNotNull(promoted)
        assertTrue(promoted!!.isKing)
        assertNull(afterPromotion.chainJumpPosition)
        assertEquals(Player.IVORY, afterPromotion.currentTurn)
    }

    @Test
    fun flyingKingsCanSlideAndJumpAtDistance() {
        val pieces = mapOf(
            Position(7, 0) to Piece(1, Player.CRIMSON, isKing = true),
            Position(4, 3) to Piece(2, Player.IVORY)
        )
        val flyingRules = GameRules(forcedCapture = true, flyingKings = true)
        val state = BoardState(pieces = pieces, currentTurn = Player.CRIMSON)

        val moves = CheckersEngine.getLegalMoves(state, flyingRules)
        assertEquals(4, moves.size)
        assertEquals(
            setOf(Position(3, 4), Position(2, 5), Position(1, 6), Position(0, 7)),
            moves.mapTo(mutableSetOf()) { it.to }
        )
    }

    @Test
    fun aiFindsImmediateWinningCapture() {
        val pieces = mapOf(
            Position(2, 1) to Piece(1, Player.IVORY),
            Position(3, 2) to Piece(2, Player.CRIMSON)
        )
        val state = BoardState(pieces = pieces, currentTurn = Player.IVORY)
        val aiMove = CheckersAi.chooseBestMove(state, GameRules(), AiDifficulty.MASTER)

        assertNotNull(aiMove)
        assertEquals(Position(4, 3), aiMove!!.to)
        assertEquals(Position(3, 2), aiMove.captured)
    }
}
