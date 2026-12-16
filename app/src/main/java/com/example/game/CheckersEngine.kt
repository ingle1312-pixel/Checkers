package com.example.game

object CheckersEngine {

    private val allDiagonalDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val crimsonForwardDirs = listOf(-1 to -1, -1 to 1)
    private val ivoryForwardDirs = listOf(1 to -1, 1 to 1)

    fun createInitialState(): BoardState {
        val pieces = LinkedHashMap<Position, Piece>(24)
        var nextId = 1
        // Ivory occupies top rows 0..2
        for (row in 0..2) {
            for (col in 0..7) {
                if ((row + col) % 2 == 1) {
                    pieces[Position(row, col)] = Piece(id = nextId++, owner = Player.IVORY)
                }
            }
        }
        // Crimson occupies bottom rows 5..7
        for (row in 5..7) {
            for (col in 0..7) {
                if ((row + col) % 2 == 1) {
                    pieces[Position(row, col)] = Piece(id = nextId++, owner = Player.CRIMSON)
                }
            }
        }
        val initialHash = computePositionKey(pieces, Player.CRIMSON)
        return BoardState(
            pieces = pieces,
            currentTurn = Player.CRIMSON,
            positionCounts = mapOf(initialHash to 1)
        )
    }

    fun getLegalMoves(state: BoardState, rules: GameRules): List<Move> {
        if (state.outcome != GameOutcome.Ongoing) return emptyList()

        // If mid-chain capture, only additional jumps with the active piece are legal.
        val chainPos = state.chainJumpPosition
        if (chainPos != null) {
            val activePiece = state.pieces[chainPos] ?: return emptyList()
            return getCaptureMovesForPiece(state.pieces, chainPos, activePiece, rules)
        }

        val captures = mutableListOf<Move>()
        val quietMoves = mutableListOf<Move>()

        for ((pos, piece) in state.pieces) {
            if (piece.owner != state.currentTurn) continue
            captures += getCaptureMovesForPiece(state.pieces, pos, piece, rules)
        }

        if (captures.isNotEmpty() && rules.forcedCapture) {
            return captures
        }

        for ((pos, piece) in state.pieces) {
            if (piece.owner != state.currentTurn) continue
            quietMoves += getQuietMovesForPiece(state.pieces, pos, piece, rules)
        }

        return if (captures.isNotEmpty()) captures + quietMoves else quietMoves
    }

    fun getLegalMovesForPosition(
        state: BoardState,
        position: Position,
        rules: GameRules
    ): List<Move> {
        return getLegalMoves(state, rules).filter { it.from == position }
    }

    fun getMandatoryJumpOrigins(state: BoardState, rules: GameRules): Set<Position> {
        if (state.outcome != GameOutcome.Ongoing) return emptySet()
        if (state.chainJumpPosition != null) return setOf(state.chainJumpPosition)
        if (!rules.forcedCapture) return emptySet()
        val legal = getLegalMoves(state, rules)
        return if (legal.any { it.isCapture }) {
            legal.mapTo(mutableSetOf()) { it.from }
        } else {
            emptySet()
        }
    }

    fun applyMove(state: BoardState, move: Move, rules: GameRules): BoardState {
        val movingPiece = state.pieces[move.from] ?: return state
        val updatedPieces = LinkedHashMap(state.pieces)
        updatedPieces.remove(move.from)
        if (move.captured != null) {
            updatedPieces.remove(move.captured)
        }

        val reachedPromotion = !movingPiece.isKing && move.to.row == movingPiece.owner.promotionRow
        val finalPiece = if (reachedPromotion) movingPiece.copy(isKing = true) else movingPiece
        updatedPieces[move.to] = finalPiece

        val newCapturedByCrimson = state.capturedByCrimson +
            if (move.isCapture && movingPiece.owner == Player.CRIMSON) 1 else 0
        val newCapturedByIvory = state.capturedByIvory +
            if (move.isCapture && movingPiece.owner == Player.IVORY) 1 else 0

        // Standard rule: promotion ends a capture chain immediately; otherwise check for follow-up jumps.
        val canContinueChain = move.isCapture && !reachedPromotion &&
            getCaptureMovesForPiece(updatedPieces, move.to, finalPiece, rules).isNotEmpty()

        val updatedHistory = appendHistory(
            previous = state.moveHistory,
            player = movingPiece.owner,
            move = move.copy(promotesToKing = reachedPromotion),
            isChainContinuation = state.chainJumpPosition != null
        )

        if (canContinueChain) {
            return state.copy(
                pieces = updatedPieces,
                currentTurn = movingPiece.owner,
                chainJumpPosition = move.to,
                halfMoveClock = 0,
                moveHistory = updatedHistory,
                lastMove = move.copy(promotesToKing = reachedPromotion),
                capturedByCrimson = newCapturedByCrimson,
                capturedByIvory = newCapturedByIvory,
                outcome = GameOutcome.Ongoing
            )
        }

        val nextTurn = movingPiece.owner.opponent()
        val resetClock = move.isCapture || !movingPiece.isKing
        val nextHalfMoveClock = if (resetClock) 0 else state.halfMoveClock + 1

        val positionKey = computePositionKey(updatedPieces, nextTurn)
        val updatedCounts = LinkedHashMap(state.positionCounts)
        val countForPosition = (updatedCounts[positionKey] ?: 0) + 1
        updatedCounts[positionKey] = countForPosition

        val provisionalState = state.copy(
            pieces = updatedPieces,
            currentTurn = nextTurn,
            chainJumpPosition = null,
            halfMoveClock = nextHalfMoveClock,
            positionCounts = updatedCounts,
            moveHistory = updatedHistory,
            lastMove = move.copy(promotesToKing = reachedPromotion),
            capturedByCrimson = newCapturedByCrimson,
            capturedByIvory = newCapturedByIvory,
            outcome = GameOutcome.Ongoing
        )

        val outcome = evaluateOutcome(provisionalState, countForPosition, rules)
        return provisionalState.copy(outcome = outcome)
    }

    private fun evaluateOutcome(
        state: BoardState,
        repetitionCount: Int,
        rules: GameRules
    ): GameOutcome {
        val nextPlayer = state.currentTurn
        val nextPlayerHasPieces = state.pieces.values.any { it.owner == nextPlayer }
        if (!nextPlayerHasPieces) {
            return GameOutcome.Win(winner = nextPlayer.opponent(), reason = WinReason.NO_PIECES)
        }

        val nextLegalMoves = getLegalMoves(state, rules)
        if (nextLegalMoves.isEmpty()) {
            return GameOutcome.Win(winner = nextPlayer.opponent(), reason = WinReason.NO_MOVES)
        }

        if (state.halfMoveClock >= 80) {
            return GameOutcome.Draw(DrawReason.FORTY_MOVE_RULE)
        }

        if (repetitionCount >= 3) {
            return GameOutcome.Draw(DrawReason.THREEFOLD_REPETITION)
        }

        return GameOutcome.Ongoing
    }

    private fun directionsFor(piece: Piece): List<Pair<Int, Int>> = when {
        piece.isKing -> allDiagonalDirs
        piece.owner == Player.CRIMSON -> crimsonForwardDirs
        else -> ivoryForwardDirs
    }

    private fun getQuietMovesForPiece(
        pieces: Map<Position, Piece>,
        from: Position,
        piece: Piece,
        rules: GameRules
    ): List<Move> {
        val result = mutableListOf<Move>()
        val dirs = directionsFor(piece)

        if (piece.isKing && rules.flyingKings) {
            for ((dr, dc) in dirs) {
                var r = from.row + dr
                var c = from.col + dc
                while (r in 0..7 && c in 0..7) {
                    val target = Position(r, c)
                    if (pieces.containsKey(target)) break
                    result += Move(from = from, to = target)
                    r += dr
                    c += dc
                }
            }
        } else {
            for ((dr, dc) in dirs) {
                val target = Position(from.row + dr, from.col + dc)
                if (target.isValid() && !pieces.containsKey(target)) {
                    val promotes = !piece.isKing && target.row == piece.owner.promotionRow
                    result += Move(from = from, to = target, promotesToKing = promotes)
                }
            }
        }
        return result
    }

    internal fun getCaptureMovesForPiece(
        pieces: Map<Position, Piece>,
        from: Position,
        piece: Piece,
        rules: GameRules
    ): List<Move> {
        val result = mutableListOf<Move>()
        val dirs = directionsFor(piece)

        if (piece.isKing && rules.flyingKings) {
            for ((dr, dc) in dirs) {
                var r = from.row + dr
                var c = from.col + dc
                var enemyPos: Position? = null
                while (r in 0..7 && c in 0..7) {
                    val cursor = Position(r, c)
                    val occupant = pieces[cursor]
                    if (enemyPos == null) {
                        if (occupant != null) {
                            if (occupant.owner == piece.owner) {
                                break
                            } else {
                                enemyPos = cursor
                            }
                        }
                    } else {
                        if (occupant != null) {
                            break
                        }
                        result += Move(from = from, to = cursor, captured = enemyPos)
                    }
                    r += dr
                    c += dc
                }
            }
        } else {
            for ((dr, dc) in dirs) {
                val mid = Position(from.row + dr, from.col + dc)
                val landing = Position(from.row + 2 * dr, from.col + 2 * dc)
                if (!landing.isValid()) continue
                val midPiece = pieces[mid]
                if (midPiece != null && midPiece.owner != piece.owner && !pieces.containsKey(landing)) {
                    val promotes = !piece.isKing && landing.row == piece.owner.promotionRow
                    result += Move(
                        from = from,
                        to = landing,
                        captured = mid,
                        promotesToKing = promotes
                    )
                }
            }
        }

        return result
    }

    private fun appendHistory(
        previous: List<MoveRecord>,
        player: Player,
        move: Move,
        isChainContinuation: Boolean
    ): List<MoveRecord> {
        val fromNum = move.from.toNotationNumber()
        val toNum = move.to.toNotationNumber()
        if (isChainContinuation && previous.isNotEmpty() && previous.last().player == player) {
            val last = previous.last()
            val updatedLast = last.copy(
                notation = "${last.notation}×$toNum",
                promoted = last.promoted || move.promotesToKing
            )
            return previous.dropLast(1) + updatedLast
        }
        val sep = if (move.isCapture) "×" else "–"
        val crownSuffix = if (move.promotesToKing) "♛" else ""
        val record = MoveRecord(
            moveNumber = previous.size + 1,
            player = player,
            notation = "$fromNum$sep$toNum$crownSuffix",
            isCapture = move.isCapture,
            promoted = move.promotesToKing
        )
        return previous + record
    }

    private fun computePositionKey(pieces: Map<Position, Piece>, turn: Player): String {
        val sb = StringBuilder(40)
        sb.append(if (turn == Player.CRIMSON) 'C' else 'I')
        for (row in 0..7) {
            for (col in 0..7) {
                if ((row + col) % 2 == 0) continue
                val p = pieces[Position(row, col)]
                sb.append(
                    when {
                        p == null -> '.'
                        p.owner == Player.CRIMSON && p.isKing -> 'R'
                        p.owner == Player.CRIMSON -> 'r'
                        p.isKing -> 'W'
                        else -> 'w'
                    }
                )
            }
        }
        return sb.toString()
    }
}
