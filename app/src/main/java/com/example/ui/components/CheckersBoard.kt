package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.Move
import com.example.game.Piece
import com.example.game.Player
import com.example.game.Position
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.PiecePalette
import kotlin.math.roundToInt

@Composable
fun CheckersBoard(
    pieces: Map<Position, Piece>,
    selectedPosition: Position?,
    legalMovesForSelected: List<Move>,
    mandatoryJumpOrigins: Set<Position>,
    lastMove: Move?,
    hintMove: Move?,
    palette: BoardPalette,
    isFlipped: Boolean,
    showMoveHints: Boolean,
    showCoordinates: Boolean,
    isInteractionEnabled: Boolean,
    onSquareClick: (Position) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalTargets = remember(legalMovesForSelected) {
        legalMovesForSelected.associateBy { it.to }
    }

    val pulseTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    // Sculpted hardwood outer bezel with antique brass inlay
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.frameInner, palette.frameOuter)
                )
            )
            .border(
                width = 1.dp,
                color = palette.frameInlay.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(10.dp)
            .testTag("checkers_board")
    ) {
        // Thin brass inlay trim surrounding the playing field
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .border(
                    width = 1.5.dp,
                    color = palette.frameInlay.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(2.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cellSize = maxWidth / 8f
                val cellSizePx = constraints.maxWidth / 8f

                // Layer 1: Board squares, subtle wood grain, highlights, legal move indicators
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val squareW = size.width / 8f
                    val squareH = size.height / 8f

                    for (displayRow in 0..7) {
                        for (displayCol in 0..7) {
                            val boardRow = if (isFlipped) 7 - displayRow else displayRow
                            val boardCol = if (isFlipped) 7 - displayCol else displayCol
                            val pos = Position(boardRow, boardCol)
                            val isDark = pos.isDarkSquare()

                            val left = displayCol * squareW
                            val top = displayRow * squareH
                            val topLeft = Offset(left, top)
                            val squareSize = androidx.compose.ui.geometry.Size(squareW, squareH)

                            drawRect(
                                color = if (isDark) palette.darkSquare else palette.lightSquare,
                                topLeft = topLeft,
                                size = squareSize
                            )

                            // Delicate artisan wood-grain bands on dark squares
                            if (isDark) {
                                val stripeCount = 3
                                for (i in 1..stripeCount) {
                                    val y = top + squareH * (i / (stripeCount + 1f))
                                    drawLine(
                                        color = palette.darkSquareGrain.copy(alpha = 0.34f),
                                        start = Offset(left, y),
                                        end = Offset(left + squareW, y + squareH * 0.04f),
                                        strokeWidth = squareH * 0.045f
                                    )
                                }
                            }

                            // Last move highlight
                            if (lastMove != null && (pos == lastMove.from || pos == lastMove.to)) {
                                drawRect(
                                    color = palette.lastMoveTint,
                                    topLeft = topLeft,
                                    size = squareSize
                                )
                            }

                            // Selected square highlight
                            if (pos == selectedPosition) {
                                drawRect(
                                    color = palette.selectedTint,
                                    topLeft = topLeft,
                                    size = squareSize
                                )
                                drawRect(
                                    color = palette.frameInlay,
                                    topLeft = Offset(left + 2f, top + 2f),
                                    size = androidx.compose.ui.geometry.Size(squareW - 4f, squareH - 4f),
                                    style = Stroke(width = 3.5f)
                                )
                            }

                            // Mandatory jump cue on origin pieces
                            if (pos in mandatoryJumpOrigins && pos != selectedPosition && showMoveHints) {
                                drawCircle(
                                    color = palette.captureRing.copy(alpha = pulseAlpha * 0.85f),
                                    radius = squareW * 0.44f,
                                    center = Offset(left + squareW / 2f, top + squareH / 2f),
                                    style = Stroke(width = squareW * 0.065f)
                                )
                            }

                            // Smart AI Hint overlay
                            if (hintMove != null && (pos == hintMove.from || pos == hintMove.to)) {
                                val center = Offset(left + squareW / 2f, top + squareH / 2f)
                                drawCircle(
                                    color = palette.hintRing.copy(alpha = pulseAlpha),
                                    radius = if (pos == hintMove.from) squareW * 0.45f else squareW * 0.30f,
                                    center = center,
                                    style = Stroke(width = squareW * 0.075f)
                                )
                                if (pos == hintMove.to) {
                                    drawCircle(
                                        color = palette.hintRing.copy(alpha = pulseAlpha * 0.35f),
                                        radius = squareW * 0.24f,
                                        center = center
                                    )
                                }
                            }

                            // Legal destination dots / capture rings
                            val legalMove = legalTargets[pos]
                            if (legalMove != null && showMoveHints) {
                                val center = Offset(left + squareW / 2f, top + squareH / 2f)
                                if (legalMove.isCapture) {
                                    drawCircle(
                                        color = palette.captureRing.copy(alpha = 0.26f),
                                        radius = squareW * 0.36f,
                                        center = center
                                    )
                                    drawCircle(
                                        color = palette.captureRing.copy(alpha = pulseAlpha),
                                        radius = squareW * 0.36f,
                                        center = center,
                                        style = Stroke(width = squareW * 0.08f)
                                    )
                                    drawCircle(
                                        color = palette.captureRing,
                                        radius = squareW * 0.12f,
                                        center = center
                                    )
                                } else {
                                    drawCircle(
                                        color = palette.legalDot,
                                        radius = squareW * 0.15f,
                                        center = center
                                    )
                                }
                            }
                        }
                    }
                }

                // Layer 2: Optional 1..32 board notation labels & clickable square hitboxes
                for (displayRow in 0..7) {
                    for (displayCol in 0..7) {
                        val boardRow = if (isFlipped) 7 - displayRow else displayRow
                        val boardCol = if (isFlipped) 7 - displayCol else displayCol
                        val pos = Position(boardRow, boardCol)
                        val isDark = pos.isDarkSquare()

                        val pieceHere = pieces[pos]
                        val squareDesc = buildString {
                            if (isDark) append("Square ${pos.toNotationNumber()}") else append("Light square")
                            if (pieceHere != null) {
                                val ownerName = if (pieceHere.owner == Player.CRIMSON) "Crimson" else "Ivory"
                                val kind = if (pieceHere.isKing) "King" else "Piece"
                                append(", $ownerName $kind")
                            }
                            if (legalTargets.containsKey(pos)) {
                                append(", legal move target")
                            }
                        }

                        Box(
                            modifier = Modifier
                                .offset(x = cellSize * displayCol, y = cellSize * displayRow)
                                .size(cellSize)
                                .testTag("square_${boardRow}_${boardCol}")
                                .semantics { contentDescription = squareDesc }
                                .then(
                                    if (isDark && isInteractionEnabled) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button
                                        ) { onSquareClick(pos) }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            if (showCoordinates && isDark) {
                                Text(
                                    text = pos.toNotationNumber().toString(),
                                    color = palette.coordinateColor,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 3.dp, top = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Layer 3: Animated sculptural pieces (keyed by piece.id for smooth gliding moves)
                val sortedEntries = remember(pieces) {
                    pieces.entries.sortedBy { it.value.id }
                }
                for ((pos, piece) in sortedEntries) {
                    key(piece.id) {
                        val targetDisplayRow = if (isFlipped) 7 - pos.row else pos.row
                        val targetDisplayCol = if (isFlipped) 7 - pos.col else pos.col

                        val animX by animateFloatAsState(
                            targetValue = targetDisplayCol * cellSizePx,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "piece_x_${piece.id}"
                        )
                        val animY by animateFloatAsState(
                            targetValue = targetDisplayRow * cellSizePx,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "piece_y_${piece.id}"
                        )

                        val isSelected = pos == selectedPosition
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "piece_scale_${piece.id}"
                        )

                        val crownScale by animateFloatAsState(
                            targetValue = if (piece.isKing) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "crown_scale_${piece.id}"
                        )

                        val piecePalette = if (piece.owner == Player.CRIMSON) {
                            palette.crimsonPiece
                        } else {
                            palette.ivoryPiece
                        }

                        Canvas(
                            modifier = Modifier
                                .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
                                .size(cellSize)
                        ) {
                            drawCheckerPiece(
                                palette = piecePalette,
                                scale = scale,
                                liftElevation = if (isSelected) 1.45f else 1.0f,
                                crownScale = crownScale
                            )
                        }
                    }
                }
            }
        }
    }
}

fun DrawScope.drawCheckerPiece(
    palette: PiecePalette,
    scale: Float = 1f,
    liftElevation: Float = 1f,
    crownScale: Float = 0f
) {
    val radius = size.minDimension * 0.39f * scale
    val centerX = size.width / 2f
    val centerY = size.height / 2f - (size.minDimension * 0.025f * (liftElevation - 1f))
    val rimOffset = size.minDimension * 0.055f

    // 1. Soft tabletop drop shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.50f),
                Color.Black.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = Offset(centerX + rimOffset * 0.35f, centerY + rimOffset * 1.45f * liftElevation),
            radius = radius * 1.16f
        ),
        radius = radius * 1.16f,
        center = Offset(centerX + rimOffset * 0.35f, centerY + rimOffset * 1.45f * liftElevation)
    )

    // 2. Sculpted 3D lower rim thickness
    drawCircle(
        color = palette.rimBottom,
        radius = radius,
        center = Offset(centerX, centerY + rimOffset)
    )

    // 3. Main top lacquer surface with directional radial studio highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.bodyLight, palette.bodyDark),
            center = Offset(centerX - radius * 0.32f, centerY - radius * 0.32f),
            radius = radius * 1.45f
        ),
        radius = radius,
        center = Offset(centerX, centerY)
    )

    // 4. Outer subtle rim sheen
    drawCircle(
        color = palette.grooveLight.copy(alpha = 0.32f),
        radius = radius * 0.96f,
        center = Offset(centerX, centerY),
        style = Stroke(width = radius * 0.045f)
    )

    // 5. Classic turned-wood concentric ridges
    drawCircle(
        color = palette.grooveDark.copy(alpha = 0.58f),
        radius = radius * 0.77f,
        center = Offset(centerX, centerY),
        style = Stroke(width = radius * 0.075f)
    )
    drawCircle(
        color = palette.grooveLight.copy(alpha = 0.25f),
        radius = radius * 0.72f,
        center = Offset(centerX, centerY),
        style = Stroke(width = radius * 0.035f)
    )
    drawCircle(
        color = palette.grooveDark.copy(alpha = 0.45f),
        radius = radius * 0.56f,
        center = Offset(centerX, centerY),
        style = Stroke(width = radius * 0.045f)
    )

    // 6. Embossed antique gold crown for King pieces
    if (crownScale > 0.02f) {
        val cw = radius * 0.92f * crownScale
        val ch = radius * 0.64f * crownScale
        val left = centerX - cw / 2f
        val top = centerY - ch / 2f

        val crownPath = Path().apply {
            moveTo(left + cw * 0.14f, top + ch * 0.84f)
            lineTo(left + cw * 0.05f, top + ch * 0.28f)
            lineTo(left + cw * 0.31f, top + ch * 0.54f)
            lineTo(left + cw * 0.50f, top + ch * 0.10f)
            lineTo(left + cw * 0.69f, top + ch * 0.54f)
            lineTo(left + cw * 0.95f, top + ch * 0.28f)
            lineTo(left + cw * 0.86f, top + ch * 0.84f)
            close()
        }

        // Subtle embossed shadow beneath crown
        val shadowPath = Path().apply {
            addPath(crownPath, Offset(0f, ch * 0.08f))
        }
        drawPath(
            path = shadowPath,
            color = palette.crownShadow.copy(alpha = 0.55f)
        )

        drawPath(
            path = crownPath,
            brush = Brush.verticalGradient(
                colors = listOf(palette.crownHighlight, palette.crownFill),
                startY = top,
                endY = top + ch
            )
        )

        drawPath(
            path = crownPath,
            color = palette.crownShadow.copy(alpha = 0.6f),
            style = Stroke(
                width = (radius * 0.05f).coerceAtLeast(1.2f),
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )

        // Small crown base band
        drawLine(
            color = palette.crownHighlight.copy(alpha = 0.85f),
            start = Offset(left + cw * 0.17f, top + ch * 0.93f),
            end = Offset(left + cw * 0.83f, top + ch * 0.93f),
            strokeWidth = (radius * 0.08f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }
}
