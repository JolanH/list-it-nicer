package app.listitnicer.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState
import app.listitnicer.domain.Item
import app.listitnicer.ui.main.MainContent
import app.listitnicer.ui.main.MainUiState
import app.listitnicer.ui.panel.ListsPanelContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ThemeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appScheme(): ColorScheme {
        lateinit var scheme: ColorScheme
        composeRule.setContent { ListItNicerTheme { scheme = MaterialTheme.colorScheme } }
        composeRule.waitForIdle()
        return scheme
    }

    private fun Color.isGrey() = red == green && green == blue

    /** The colour on screen [x] pixels from the left of the node, at [y] pixels from its top. */
    private fun SemanticsNodeInteraction.pixel(
        x: Int,
        y: Int? = null,
    ): Color {
        val bounds = fetchSemanticsNode().boundsInRoot
        // captureToImage never returns under Robolectric, so the window is drawn into a bitmap here.
        val bitmap =
            composeRule.runOnUiThread {
                val view = composeRule.activity.window.decorView
                Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    .also { view.draw(Canvas(it)) }
            }
        val row = bounds.top.toInt() + (y ?: (bounds.height.toInt() / 2))
        return Color(bitmap.getPixel(bounds.left.toInt() + x, row))
    }

    @Test
    fun theScreenBackgroundIsSeeThroughToTheWindowGlass() {
        val scheme = appScheme()

        assertEquals(Color.Transparent, scheme.background)
        assertEquals(Color.Transparent, scheme.surface)
    }

    @Test
    fun outsideTheListsPanelTheAccentColoursAreGreys() {
        val scheme = appScheme()
        val accents =
            mapOf(
                "primary" to scheme.primary,
                "primaryContainer" to scheme.primaryContainer,
                "secondary" to scheme.secondary,
                "secondaryContainer" to scheme.secondaryContainer,
                "surfaceVariant" to scheme.surfaceVariant,
                "surfaceContainer" to scheme.surfaceContainer,
                "surfaceContainerHigh" to scheme.surfaceContainerHigh,
                "inversePrimary" to scheme.inversePrimary,
                "outline" to scheme.outline,
            )

        assertEquals(emptyList<String>(), accents.filterValues { !it.isGrey() }.keys.toList())
    }

    @Test
    fun anItemRowHasAnOutline() {
        val state = MainUiState(1, "Groceries", listOf(Item(1, "Baguette", null, checked = false)))
        composeRule.setContent { ListItNicerTheme { MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) } }

        val row = composeRule.onNodeWithTag("item_1")
        val edge = row.pixel(x = 1)
        val inside = row.pixel(x = 18)

        assertNotEquals(inside, edge)
        assertNotEquals(Color.Black, edge)
    }

    @Test
    fun theActiveListKeepsItsColourInThePanel() {
        val panel = PanelState(active = ListSummary(1, "Groceries"), others = emptyList())
        composeRule.setContent { ListItNicerTheme { ListsPanelContent(panel, onSelect = {}, onNewList = {}) } }

        assertTrue(!composeRule.onNodeWithText("Groceries").pixel(x = 3, y = 3).isGrey())
    }
}
