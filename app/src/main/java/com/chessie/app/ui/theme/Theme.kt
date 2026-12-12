package com.chessie.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Cream = Color(0xFFFFF7E8)
val Sunny = Color(0xFFFFD166)
val Grass = Color(0xFF6BBF59)
val Sky = Color(0xFF7BC8F6)
val Berry = Color(0xFFEF6F6C)
val Cocoa = Color(0xFF5B3A29)

val Warm = Color(0xFFFFE8B8)
val BoardLight = Color(0xFFF6E7C8)
val BoardDark = Color(0xFF8FBF7F)
val WhitePiece = Color(0xFFFFF9EC)

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalHighContrast = staticCompositionLocalOf { false }

private val ChessieColors = lightColorScheme(
    primary = Grass,
    onPrimary = Color.White,
    secondary = Sunny,
    onSecondary = Cocoa,
    tertiary = Sky,
    background = Cream,
    onBackground = Cocoa,
    surface = Color.White,
    onSurface = Cocoa,
    error = Berry,
)

@Composable
fun ChessieTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ChessieColors, content = content)
}
