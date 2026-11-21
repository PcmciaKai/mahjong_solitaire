package com.vortessence.mahjong.ui.theme

import android.graphics.Color.TRANSPARENT
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import com.vortessence.mahjong.data.model.DarkMode

val MahjongColorScheme = lightColorScheme(
    primary = AppThemePrimary,
    onPrimary = Color.White,
    primaryContainer = AppThemeSurface,
    onPrimaryContainer = AppThemeText,
    secondary = AppThemeSecondary,
    onSecondary = Color.White,
    secondaryContainer = AppThemeSurfaceVariant,
    onSecondaryContainer = AppThemeText,
    tertiary = AppThemeTertiary,
    onTertiary = Color.White,
    background = AppThemeBackground,
    onBackground = AppThemeText,
    surface = AppThemeSurface,
    onSurface = AppThemeText,
    surfaceVariant = AppThemeSurfaceVariant,
    onSurfaceVariant = Color(0xFF5C554E),
    outline = AppThemeBorder,
    outlineVariant = Color(0xFFC0B6AC),
    // Warm tones for floating toolbars, menus and other containers, instead of the baseline lavender
    surfaceBright = Color(0xFFF8F4F0),
    surfaceDim = Color(0xFFD9CFC6),
    surfaceContainerLowest = Color(0xFFFBF8F5),
    surfaceContainerLow = Color(0xFFF4EFEA),
    surfaceContainer = Color(0xFFF0EAE4),
    surfaceContainerHigh = Color(0xFFEAE3DC),
    surfaceContainerHighest = Color(0xFFE4DCD4),
    inverseSurface = AppThemeText,
    inverseOnSurface = Color(0xFFF4EFEA),
    inversePrimary = DarkThemePrimary,
)

/**
 * The same warm palette at night: brown-black instead of beige. The red stays the dragon's
 * cinnabar with white on it, as in the light theme, rather than Material's usual pastel tone; it
 * is only a touch brighter, so red headings and times still read on the dark background (about
 * 3.8:1 there, 4.7:1 for white text on it). As in the light scheme, `surface` is the card colour
 * and sits a step above `background`.
 */
val MahjongDarkColorScheme = darkColorScheme(
    primary = DarkThemePrimary,
    onPrimary = Color.White,
    // The deep red of the dragon behind the main menu
    primaryContainer = Color(0xFF7A2A27),
    onPrimaryContainer = Color(0xFFF4EFEA),
    secondary = Color(0xFFD5C4B7),
    onSecondary = Color(0xFF392E26),
    secondaryContainer = Color(0xFF4A3F37),
    onSecondaryContainer = Color(0xFFF1E0D3),
    tertiary = Color(0xFF8AD3C2),
    onTertiary = Color(0xFF00382F),
    background = Color(0xFF181412),
    onBackground = Color(0xFFEDE0D8),
    surface = Color(0xFF241F1C),
    onSurface = Color(0xFFEDE0D8),
    surfaceVariant = Color(0xFF342D29),
    onSurfaceVariant = Color(0xFFD2C4BA),
    outline = Color(0xFF9C8F86),
    outlineVariant = Color(0xFF4F4540),
    surfaceBright = Color(0xFF403934),
    surfaceDim = Color(0xFF181412),
    surfaceContainerLowest = Color(0xFF120F0D),
    surfaceContainerLow = Color(0xFF201C19),
    surfaceContainer = Color(0xFF2A2420),
    surfaceContainerHigh = Color(0xFF352F2A),
    surfaceContainerHighest = Color(0xFF403934),
    inverseSurface = Color(0xFFEDE0D8),
    inverseOnSurface = Color(0xFF2A2420),
    inversePrimary = AppThemePrimary,
)

@Composable
fun MahjongTheme(
    darkMode: DarkMode = DarkMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }

    // Before the content, so screens with their own bar colours (the game table) win
    SystemBars(darkTheme)

    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) MahjongDarkColorScheme else MahjongColorScheme,
        motionScheme = MotionScheme.expressive(),
        // The default Shapes() of Material 3 1.5 is already the Expressive corner scale
        shapes = Shapes(),
        typography = Typography,
        content = content,
    )
}

/** Status and navigation bar icons that follow the app's light or dark choice, not only the system's. */
@Composable
private fun SystemBars(darkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    if (LocalView.current.isInEditMode) return
    DisposableEffect(activity, darkTheme) {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LightNavigationScrim, DarkNavigationScrim) { darkTheme },
        )
        onDispose {}
    }
}

// The translucent scrims behind three-button navigation, as used by enableEdgeToEdge itself
private val LightNavigationScrim = Color(0xE6FFFFFF).toArgb()
private val DarkNavigationScrim = Color(0x801B1B1B).toArgb()
