package app.listitnicer.screenshots

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState
import app.listitnicer.domain.Item
import app.listitnicer.ui.main.MainContent
import app.listitnicer.ui.main.MainUiState
import app.listitnicer.ui.panel.ListsPanelContent
import app.listitnicer.ui.theme.ListItNicerTheme
import app.listitnicer.ui.theme.blurredBehindPanel
import app.listitnicer.ui.theme.panelGlass
import app.listitnicer.ui.theme.windowGlass
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The see-through app over a made-up wallpaper. Robolectric draws no wallpaper and no window blur, so the backdrop
 * stands in for them: bright shapes, blurred like the window blurs them, under the window's glass.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GlassScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state =
        MainUiState(
            listId = 1,
            listName = "Groceries",
            items =
                listOf(
                    Item(1, "Crème fraîche", "épaisse", checked = false),
                    Item(2, "Baguette", null, checked = false),
                    Item(3, "Lait demi-écrémé", "x2", checked = false),
                    Item(4, "Œufs", "bio", checked = true),
                ),
        )

    @Composable
    private fun OverWallpaper(content: @Composable () -> Unit) {
        val glass = windowGlass(blurEnabled = true)
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize().background(Color(0xFF1B3A5C)).blur(glass.blurRadius)) {
                drawCircle(
                    Color(0xFFFF8A3D),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.2f, size.height * 0.2f),
                )
                drawCircle(
                    Color(0xFF3DDC97),
                    radius = size.width * 0.35f,
                    center = Offset(size.width * 0.9f, size.height * 0.55f),
                )
                drawCircle(
                    Color(0xFFE84393),
                    radius = size.width * 0.4f,
                    center = Offset(size.width * 0.3f, size.height * 0.9f),
                )
            }
            Box(Modifier.fillMaxSize().background(glass.background)) { content() }
        }
    }

    @Test
    fun mainGlassDark() {
        composeRule.setContent {
            ListItNicerTheme { OverWallpaper { MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) } }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_glass_dark.png")
    }

    @Test
    fun panelGlassDark() {
        composeRule.setContent {
            ListItNicerTheme {
                OverWallpaper {
                    val drawerState = rememberDrawerState(DrawerValue.Open)
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                modifier = Modifier.width(280.dp),
                                drawerContainerColor = panelGlass(blurSupported = true),
                            ) {
                                ListsPanelContent(
                                    PanelState(
                                        active = ListSummary(1, "Groceries"),
                                        others = listOf(ListSummary(2, "Hardware")),
                                    ),
                                    onSelect = {},
                                    onNewList = {},
                                )
                            }
                        },
                    ) {
                        MainContent(
                            state,
                            {},
                            {},
                            {},
                            {},
                            {},
                            {},
                            {},
                            { _, _ -> },
                            {},
                            modifier = Modifier.blurredBehindPanel(drawerState, 280.dp),
                        )
                    }
                }
            }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/panel_glass_dark.png")
    }
}
