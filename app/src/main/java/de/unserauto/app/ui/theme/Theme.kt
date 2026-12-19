package de.unserauto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colors from docs/design.md. One accent for primary actions, status colors only for status. */
object AppColors {
    val Background = Color(0xFF0F1113)
    val Surface = Color(0xFF181B1E)
    val SurfaceRaised = Color(0xFF202428)
    val Border = Color(0xFF2A2F34)
    val BorderStrong = Color(0xFF3A4046)
    val Text = Color(0xFFECEFF1)
    val TextMuted = Color(0xFFA3ABB2)
    val TextDisabled = Color(0xFF7D868D)
    val Accent = Color(0xFF4CB3C2)
    val OnAccent = Color(0xFF0B1A1D)
    val StatusOk = Color(0xFF74C98B)
    val StatusError = Color(0xFFEF8177)
    val ErrorSurface = Color(0xFF2A1C1B)
    val ErrorBorder = Color(0xFF5A3431)
    val BatteryBar = Color(0xFFC9D0D5)
}

private val DarkScheme = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = AppColors.OnAccent,
    background = AppColors.Background,
    onBackground = AppColors.Text,
    surface = AppColors.Surface,
    onSurface = AppColors.Text,
    surfaceVariant = AppColors.SurfaceRaised,
    onSurfaceVariant = AppColors.TextMuted,
    outline = AppColors.Border,
    outlineVariant = AppColors.BorderStrong,
    error = AppColors.StatusError,
)

/** Dark only for now; the light scheme follows once its values are approved (docs/design.md). */
@Composable
fun UnserAutoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = AppTypography,
        content = content,
    )
}
