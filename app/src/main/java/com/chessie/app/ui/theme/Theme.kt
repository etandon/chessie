package com.chessie.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Cream = Color(0xFFFFF7E8)
val Sunny = Color(0xFFFFD166)
val Grass = Color(0xFF6BBF59)
val Sky = Color(0xFF7BC8F6)
val Berry = Color(0xFFEF6F6C)
val Cocoa = Color(0xFF5B3A29)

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
