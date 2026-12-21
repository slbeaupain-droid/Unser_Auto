package de.unserauto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Accent colors the user can pick in the settings. Petrol is the default; yellow is only
 * offered as a personal choice, never as the default (rule R5: no confusion with the official app).
 * Every pair keeps a contrast of at least 4.5:1 between [accent] and [onAccent].
 */
enum class AccentChoice(val accent: Color, val onAccent: Color) {
    PETROL(Color(0xFF4CB3C2), Color(0xFF0B1A1D)),
    YELLOW(Color(0xFFE8C547), Color(0xFF1A1600)),
    COPPER(Color(0xFFD08A5C), Color(0xFF1E0F06)),
    GREEN(Color(0xFF8CC26B), Color(0xFF0E1A07)),
    RED(Color(0xFFE5675F), Color(0xFF1F0605)),
    WHITE(Color(0xFFE6E9EB), Color(0xFF0F1113)),
}

/** Colors from docs/design.md. One accent for primary actions, status colors only for status. */
object AppColors {
    /** Current accent; reading it inside a composable recomposes when the user picks another. */
    var accentChoice by mutableStateOf(AccentChoice.PETROL)

    val Background = Color(0xFF0F1113)
    val Surface = Color(0xFF181B1E)
    val SurfaceRaised = Color(0xFF202428)
    val Border = Color(0xFF2A2F34)
    val BorderStrong = Color(0xFF3A4046)
    val Text = Color(0xFFECEFF1)
    val TextMuted = Color(0xFFA3ABB2)
    val TextDisabled = Color(0xFF7D868D)
    val Accent: Color get() = accentChoice.accent
    val OnAccent: Color get() = accentChoice.onAccent
    val StatusOk = Color(0xFF74C98B)
    val StatusError = Color(0xFFEF8177)
    val ErrorSurface = Color(0xFF2A1C1B)
    val ErrorBorder = Color(0xFF5A3431)
    val BatteryBar = Color(0xFFC9D0D5)
}

/** Dark only for now; the light scheme follows once its values are approved (docs/design.md). */
@Composable
fun UnserAutoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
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
        ),
        typography = AppTypography,
        content = content,
    )
}
