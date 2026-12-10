package app.listitnicer.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelGlassTest {
    @Test
    fun `where the screen behind can be blurred the panel is see-through glass`() {
        val glass = panelGlass(blurSupported = true)

        assertTrue(glass.alpha > 0f && glass.alpha < 1f)
    }

    @Test
    fun `where the screen behind cannot be blurred the panel stays opaque`() {
        assertEquals(1f, panelGlass(blurSupported = false).alpha)
    }

    @Test
    fun `the main screen is sharp while the panel is closed`() {
        assertEquals(0.dp, panelBackdropBlur(openFraction = 0f))
    }

    @Test
    fun `the main screen blurs as the panel opens`() {
        val open = panelBackdropBlur(openFraction = 1f)

        assertTrue(open > 0.dp)
        assertEquals(open / 2, panelBackdropBlur(openFraction = 0.5f))
    }

    @Test
    fun `before the panel is laid out the main screen is sharp`() {
        assertEquals(0.dp, panelBackdropBlur(openFraction = Float.NaN))
    }
}
