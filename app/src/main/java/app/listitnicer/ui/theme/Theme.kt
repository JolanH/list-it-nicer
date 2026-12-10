package app.listitnicer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val White = Color(0xFFE8E8E8)
private val LightGrey = Color(0xFFBDBDBD)
private val MutedGrey = Color(0xFF8C8C8C)

// Surfaces are the faint steps that translucent white would give over black. They are kept opaque so that a row
// being dragged hides the rows under it.
internal val Glass = Color(0xFF0B0B0B)
private val RaisedGlass = Color(0xFF141414)
private val HighGlass = Color(0xFF1C1C1C)
private val FaintOutline = Color(0xFF292929)

private val DarkScheme =
    darkColorScheme(
        primary = White,
        onPrimary = Color.Black,
        primaryContainer = HighGlass,
        onPrimaryContainer = White,
        inversePrimary = White,
        secondary = LightGrey,
        onSecondary = Color.Black,
        secondaryContainer = RaisedGlass,
        onSecondaryContainer = White,
        tertiary = LightGrey,
        onTertiary = Color.Black,
        tertiaryContainer = RaisedGlass,
        onTertiaryContainer = White,
        // See-through: the window's glass (WindowGlass.kt) is the background.
        background = Color.Transparent,
        onBackground = White,
        surface = Color.Transparent,
        onSurface = White,
        surfaceVariant = RaisedGlass,
        onSurfaceVariant = MutedGrey,
        surfaceTint = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Glass,
        surfaceContainer = RaisedGlass,
        surfaceContainerHigh = HighGlass,
        surfaceContainerHighest = HighGlass,
        inverseSurface = HighGlass,
        inverseOnSurface = White,
        outline = Color(0xFF5C5C5C),
        outlineVariant = FaintOutline,
    )

private val Purple = Color(0xFFD0BCFF)

// The Lists Panel is the one coloured place. It shares the black theme's panel background.
private val PanelScheme =
    darkColorScheme(
        primary = Purple,
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B),
        onPrimaryContainer = Color(0xFFEADDFF),
        surface = Color.Black,
        surfaceContainerLow = Glass,
    )

/**
 * App theme: Material 3, dark only (PRD §7), black and grey over the blurred wallpaper. The system light/dark setting
 * is ignored.
 */
@Composable
fun ListItNicerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}

/** The purple accent, for the Lists Panel only. */
@Composable
fun ListsPanelTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PanelScheme, content = content)
}
