package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.game.BoardThemeId

// Heritage Walnut & Antique Brass palette
val EspressoBg = Color(0xFF140F0C)
val EspressoSurface = Color(0xFF1E1612)
val EspressoSurfaceContainer = Color(0xFF271D17)
val EspressoSurfaceHigh = Color(0xFF33261E)
val EspressoOutline = Color(0xFF4F3E33)

val AntiqueGold = Color(0xFFE0B465)
val AntiqueGoldBright = Color(0xFFF6D696)
val AntiqueGoldDark = Color(0xFF47310A)
val AntiqueGoldContainer = Color(0xFF523B13)

val LacquerCrimson = Color(0xFFD64545)
val LacquerCrimsonDeep = Color(0xFF8C191D)
val WarmIvory = Color(0xFFF3E7D3)
val WarmIvoryMuted = Color(0xFFBBA995)

val HintEmerald = Color(0xFF5CC98D)
val ErrorCoral = Color(0xFFFF7B73)

@Immutable
data class PiecePalette(
    val rimBottom: Color,
    val bodyLight: Color,
    val bodyDark: Color,
    val grooveDark: Color,
    val grooveLight: Color,
    val crownFill: Color,
    val crownHighlight: Color,
    val crownShadow: Color
)

@Immutable
data class BoardPalette(
    val id: BoardThemeId,
    val frameOuter: Color,
    val frameInner: Color,
    val frameInlay: Color,
    val lightSquare: Color,
    val darkSquare: Color,
    val darkSquareGrain: Color,
    val lastMoveTint: Color,
    val selectedTint: Color,
    val legalDot: Color,
    val captureRing: Color,
    val hintRing: Color,
    val coordinateColor: Color,
    val crimsonPiece: PiecePalette,
    val ivoryPiece: PiecePalette
)

val DefaultCrimsonPiece = PiecePalette(
    rimBottom = Color(0xFF560A0E),
    bodyLight = Color(0xFFD93B3F),
    bodyDark = Color(0xFF871419),
    grooveDark = Color(0xFF5F0C10),
    grooveLight = Color(0xFFF27979),
    crownFill = Color(0xFFEBC574),
    crownHighlight = Color(0xFFFFF0C2),
    crownShadow = Color(0xFF6B420B)
)

val DefaultIvoryPiece = PiecePalette(
    rimBottom = Color(0xFF8F7759),
    bodyLight = Color(0xFFFFFBF0),
    bodyDark = Color(0xFFD7C19E),
    grooveDark = Color(0xFFA68D6A),
    grooveLight = Color(0xFFFFFFFF),
    crownFill = Color(0xFFC49238),
    crownHighlight = Color(0xFFF5D88E),
    crownShadow = Color(0xFF6A4811)
)

fun boardPaletteFor(themeId: BoardThemeId): BoardPalette = when (themeId) {
    BoardThemeId.WALNUT -> BoardPalette(
        id = BoardThemeId.WALNUT,
        frameOuter = Color(0xFF281911),
        frameInner = Color(0xFF3E2618),
        frameInlay = Color(0xFFC89B52),
        lightSquare = Color(0xFFEAD7B7),
        darkSquare = Color(0xFF6E472B),
        darkSquareGrain = Color(0xFF5C3A21),
        lastMoveTint = Color(0x55E0B465),
        selectedTint = Color(0x88F6D696),
        legalDot = Color(0xDDF6D696),
        captureRing = Color(0xFFFF6D5A),
        hintRing = Color(0xFF60D394),
        coordinateColor = Color(0x99F3E7D3),
        crimsonPiece = DefaultCrimsonPiece,
        ivoryPiece = DefaultIvoryPiece
    )
    BoardThemeId.EMERALD -> BoardPalette(
        id = BoardThemeId.EMERALD,
        frameOuter = Color(0xFF13241C),
        frameInner = Color(0xFF1F382C),
        frameInlay = Color(0xFFD1AE62),
        lightSquare = Color(0xFFE7E2D1),
        darkSquare = Color(0xFF2B5E47),
        darkSquareGrain = Color(0xFF214A38),
        lastMoveTint = Color(0x55DFB468),
        selectedTint = Color(0x88F5D88E),
        legalDot = Color(0xDDF5D88E),
        captureRing = Color(0xFFFF7A63),
        hintRing = Color(0xFF80F0B8),
        coordinateColor = Color(0x99ECE7D8),
        crimsonPiece = DefaultCrimsonPiece,
        ivoryPiece = DefaultIvoryPiece
    )
    BoardThemeId.SLATE -> BoardPalette(
        id = BoardThemeId.SLATE,
        frameOuter = Color(0xFF161D28),
        frameInner = Color(0xFF242F40),
        frameInlay = Color(0xFFC2AE84),
        lightSquare = Color(0xFFDCE1EA),
        darkSquare = Color(0xFF3E4E66),
        darkSquareGrain = Color(0xFF334156),
        lastMoveTint = Color(0x55E0B465),
        selectedTint = Color(0x88F6D696),
        legalDot = Color(0xDDF6D696),
        captureRing = Color(0xFFFF7262),
        hintRing = Color(0xFF6AE0A8),
        coordinateColor = Color(0x99E5EAF2),
        crimsonPiece = DefaultCrimsonPiece,
        ivoryPiece = DefaultIvoryPiece
    )
}
