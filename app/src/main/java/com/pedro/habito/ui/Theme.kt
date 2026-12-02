package com.pedro.habito.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Flame = Color(0xFFFF7A1A)
val FlameLight = Color(0xFFFFB067)
val Success = Color(0xFF2EA043)
val Ice = Color(0xFF58A6FF)
val Gold = Color(0xFFFFC53D)

val HabitColors = listOf(
    0xFFFF7A1A, 0xFFE5484D, 0xFFD6409F, 0xFF8E4EC6, 0xFF3E63DD,
    0xFF0091FF, 0xFF12A594, 0xFF30A46C, 0xFF99D52A, 0xFFF5D90A,
)

private val Dark = darkColorScheme(
    primary = Flame,
    onPrimary = Color.Black,
    secondary = FlameLight,
    tertiary = Ice,
    background = Color(0xFF0E1116),
    surface = Color(0xFF161B22),
    surfaceVariant = Color(0xFF222A35),
    onBackground = Color(0xFFF0F3F6),
    onSurface = Color(0xFFF0F3F6),
    onSurfaceVariant = Color(0xFF8B96A5),
)

private val Light = lightColorScheme(
    primary = Color(0xFFE8650A),
    secondary = Flame,
    tertiary = Color(0xFF0969DA),
    background = Color(0xFFFFF8F2),
    surface = Color.White,
    surfaceVariant = Color(0xFFF3ECE6),
)

@Composable
fun HabitoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
