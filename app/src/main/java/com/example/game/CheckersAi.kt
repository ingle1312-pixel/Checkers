package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object CheckersAi {

    private const val WIN_SCORE = 100_000
    private const val MAN_VALUE = 100
    private const val KING_VALUE = 185

    fun chooseBestMove(
        state: BoardState,
        rules: GameRules,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): Move? {
        val legalMoves = CheckersEngine.getLegalMoves(state, rules)
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves.first()

        val aiPlayer = state.currentTurn
        val orderedMoves = orderMoves(legalMoves)

        val scoredMoves = orderedMoves.map { move ->
            val nextState = CheckersEngine.applyMove(state, move, rules)
            val nextDepth = if (nextState.currentTurn == state.currentTurn) {
                difficulty.searchDepth
            } else {
                difficulty.searchDepth - 1
            }
            val score = alphaBeta(
                state = nextState,
                depth = nextDepth,
                alpha = Int.MIN_VALUE + 1,
                beta = Int.MAX_VALUE - 1,
                maximizingPlayer = aiPlayer,
                rules = rules
            )
            move to score
        }.sortedByDescending { it.second }

        // Introduce subtle human-like imperfection on Casual/Club difficulty when not in a forced win.
        if (difficulty.mistakeProbability > 0f && scoredMoves.size >= 2) {
            val bestScore = scoredMoves.first().second
            if (bestScore < WIN_SCORE / 2 && random.nextFloat() < difficulty.mistakeProbability) {
                val poolSize = min(3, scoredMoves.size)
                return scoredMoves[random.nextInt(1, poolSize)].first
            }
        }

        // Break exact ties with slight variety so openings feel natural.
        val topScore = scoredMoves.first().second
        val nearBest = scoredMoves.filter { topScore - it.second <= 4 }
        return nearBest[random.nextInt(nearBest.size)].first
    }

    private fun alphaBeta(
        state: BoardState,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizingPlayer: Player,
        rules: GameRules
    ): Int {
        when (val outcome = state.outcome) {
            is GameOutcome.Win -> {
                return if (outcome.winner == maximizingPlayer) {
                    WIN_SCORE + depth * 10
                } else {
                    -WIN_SCORE - depth * 10
                }
            }
            is GameOutcome.Draw -> return 0
            GameOutcome.Ongoing -> Unit
        }

        if (depth <= 0 && state.chainJumpPosition == null) {
            return evaluateBoard(state, maximizingPlayer)
        }

        val legalMoves = orderMoves(CheckersEngine.getLegalMoves(state, rules))
        if (legalMoves.isEmpty()) {
            return if (state.currentTurn == maximizingPlayer) {
                -WIN_SCORE - depth * 10
            } else {
                WIN_SCORE + depth * 10
            }
        }

        val isMaximizingTurn = state.currentTurn == maximizingPlayer
        var currentAlpha = alpha
        var currentBeta = beta

        if (isMaximizingTurn) {
            var bestValue = Int.MIN_VALUE + 1
            for (move in legalMoves) {
                val nextState = CheckersEngine.applyMove(state, move, rules)
                val nextDepth = if (nextState.currentTurn == state.currentTurn) depth else depth - 1
                val value = alphaBeta(
                    state = nextState,
                    depth = nextDepth,
                    alpha = currentAlpha,
                    beta = currentBeta,
                    maximizingPlayer = maximizingPlayer,
                    rules = rules
                )
                bestValue = max(bestValue, value)
                currentAlpha = max(currentAlpha, bestValue)
                if (currentBeta <= currentAlpha) break
            }
            return bestValue
        } else {
            var bestValue = Int.MAX_VALUE - 1
            for (move in legalMoves) {
                val nextState = CheckersEngine.applyMove(state, move, rules)
                val nextDepth = if (nextState.currentTurn == state.currentTurn) depth else depth - 1
                val value = alphaBeta(
                    state = nextState,
                    depth = nextDepth,
                    alpha = currentAlpha,
                    beta = currentBeta,
                    maximizingPlayer = maximizingPlayer,
                    rules = rules
                )
                bestValue = min(bestValue, value)
                currentBeta = min(currentBeta, bestValue)
                if (currentBeta <= currentAlpha) break
            }
            return bestValue
        }
    }

    private fun orderMoves(moves: List<Move>): List<Move> {
        return moves.sortedByDescending { move ->
            var priority = 0
            if (move.isCapture) priority += 100
            if (move.promotesToKing) priority += 60
            if (move.to.row in 2..5 && move.to.col in 2..5) priority += 12
            priority
        }
    }

    private fun evaluateBoard(state: BoardState, perspective: Player): Int {
        var score = 0
        val friendlyKings = mutableListOf<Position>()
        val enemyPositions = mutableListOf<Position>()
        var friendlyMaterial = 0
        var enemyMaterial = 0

        for ((pos, piece) in state.pieces) {
            val isFriendly = piece.owner == perspective
            var pieceScore = if (piece.isKing) KING_VALUE else MAN_VALUE

            // Center control bonus
            if (pos.row in 2..5 && pos.col in 2..5) {
                pieceScore += 10
            } else if (pos.col == 0 || pos.col == 7) {
                // Edge squares are safer from jumps
                pieceScore += 4
            }

            if (!piece.isKing) {
                val advancement = if (piece.owner == Player.CRIMSON) 7 - pos.row else pos.row
                pieceScore += advancement * 5

                // Back-row defense helps block opponent promotions
                val homeRow = if (piece.owner == Player.CRIMSON) 7 else 0
                if (pos.row == homeRow) {
                    pieceScore += 9
                }
            } else {
                // Kings thrive near the center
                val centerDist = abs(pos.row - 3.5) + abs(pos.col - 3.5)
                pieceScore += ((7.0 - centerDist) * 3.0).toInt()
            }

            if (isFriendly) {
                score += pieceScore
                friendlyMaterial += if (piece.isKing) KING_VALUE else MAN_VALUE
                if (piece.isKing) friendlyKings += pos
            } else {
                score -= pieceScore
                enemyMaterial += if (piece.isKing) KING_VALUE else MAN_VALUE
                enemyPositions += pos
            }
        }

        // Endgame king pursuit heuristic: if ahead in material, encourage kings to close in.
        if (friendlyMaterial > enemyMaterial && friendlyKings.isNotEmpty() && enemyPositions.isNotEmpty()) {
            var totalDist = 0
            for (kingPos in friendlyKings) {
                val nearest = enemyPositions.minOf { enemy ->
                    abs(kingPos.row - enemy.row) + abs(kingPos.col - enemy.col)
                }
                totalDist += nearest
            }
            score -= totalDist * 2
        }

        return score
    }
}
