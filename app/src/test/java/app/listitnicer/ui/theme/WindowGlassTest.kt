package app.listitnicer.ui.theme

import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import app.listitnicer.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class WindowGlassTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the wallpaper shows behind the app`() {
        val flags = composeRule.activity.window.attributes.flags

        assertTrue(flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER != 0)
    }

    @Test
    fun `with blur the background is black at 20 percent over a blurred wallpaper`() {
        val glass = windowGlass(blurEnabled = true)

        assertEquals(Color.Black.copy(alpha = 0.2f).toArgb(), glass.background.toArgb())
        assertTrue(glass.blurRadius > 0.dp)
    }

    @Test
    fun `without blur the background is black at 80 percent and nothing is blurred`() {
        val glass = windowGlass(blurEnabled = false)

        assertEquals(Color.Black.copy(alpha = 0.8f).toArgb(), glass.background.toArgb())
        assertEquals(0.dp, glass.blurRadius)
    }

    @Test
    fun `where the device has no cross-window blur the window uses the unblurred background`() {
        // Robolectric reports cross-window blur as off, like battery saver or an unsupported device.
        val background = composeRule.runOnUiThread { composeRule.activity.window.decorView.background }

        assertEquals(windowGlass(blurEnabled = false).background.toArgb(), (background as ColorDrawable).color)
    }
}
