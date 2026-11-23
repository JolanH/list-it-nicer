package app.listitnicer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Purple = Color(0xFFD0BCFF)
private val OnPurple = Color(0xFF381E72)
private val PurpleContainer = Color(0xFF4F378B)
private val OnPurpleContainer = Color(0xFFEADDFF)
private val Background = Color(0xFF141218)

private val DarkScheme =
    darkColorScheme(
        primary = Purple,
        onPrimary = OnPurple,
        primaryContainer = PurpleContainer,
        onPrimaryContainer = OnPurpleContainer,
        background = Background,
        surface = Background,
    )

/** App theme: Material 3, dark only (PRD §7), purple accent. The system light/dark setting is ignored. */
@Composable
fun ListItNicerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
