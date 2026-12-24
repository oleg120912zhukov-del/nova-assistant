package app.nova.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Бренд Nova (из предыдущих обсуждений)
private val DeepInk = Color(0xFF1B2430)
private val AuroraCyan = Color(0xFF7AD7FF)
private val AuroraViolet = Color(0xFF6E63FF)
private val IceWhite = Color(0xFFF5F7FA)

private val DarkColors = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = DeepInk,
    secondary = AuroraViolet,
    background = DeepInk,
    surface = Color(0xFF232B38),
    onBackground = IceWhite,
    onSurface = IceWhite,
    surfaceVariant = Color(0xFF2C3545),
    onSurfaceVariant = Color(0xFFB0B8C4)
)

private val LightColors = lightColorScheme(
    primary = AuroraViolet,
    onPrimary = IceWhite,
    secondary = AuroraCyan,
    background = IceWhite,
    surface = Color.White,
    onBackground = DeepInk,
    onSurface = DeepInk
)

@Composable
fun NovaTheme(
    darkTheme: Boolean = true, // Nova по умолчанию тёмная
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}