package app.listitnicer.screenshots

import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState
import app.listitnicer.domain.Item
import app.listitnicer.ui.main.MainContent
import app.listitnicer.ui.main.MainUiState
import app.listitnicer.ui.panel.ListsPanelContent
import app.listitnicer.ui.theme.ListItNicerTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class MainContentScreenshotTest {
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
                    Item(5, "Beurre", null, checked = true),
                ),
        )

    @Test
    fun mainItemsDark() {
        composeRule.setContent { ListItNicerTheme { MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) } }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_items_dark.png")
    }

    @Test
    fun mainEmptyListDark() {
        composeRule.setContent {
            ListItNicerTheme {
                MainContent(
                    state.copy(listName = "Empty", items = emptyList()),
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                    { _, _ -> },
                    {},
                )
            }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_empty_list_dark.png")
    }

    @Test
    fun mainUndoSnackbarDark() {
        composeRule.setContent {
            val host = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { host.showSnackbar("Item deleted", "Undo", duration = SnackbarDuration.Indefinite) }
            ListItNicerTheme {
                MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, snackbarHostState = host)
            }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_undo_snackbar_dark.png")
    }

    @Test
    fun mainNoListsDark() {
        composeRule.setContent {
            ListItNicerTheme { MainContent(MainUiState.NoList, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_no_lists_dark.png")
    }

    @Test
    fun listsPanelDark() {
        composeRule.setContent {
            ListItNicerTheme {
                ListsPanelContent(
                    PanelState(
                        active = ListSummary(1, "Groceries"),
                        others = listOf(ListSummary(2, "Hardware"), ListSummary(3, "Fête d'anniversaire")),
                    ),
                    onSelect = {},
                    onNewList = {},
                )
            }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/lists_panel_dark.png")
    }

    @Test
    fun panelOverMainDark() {
        composeRule.setContent {
            ListItNicerTheme {
                ModalNavigationDrawer(
                    drawerState = rememberDrawerState(DrawerValue.Open),
                    drawerContent = {
                        ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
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
                    MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
                }
            }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/panel_over_main_dark.png")
    }

    @Test
    fun listsPanelDraggingDark() {
        composeRule.setContent {
            ListItNicerTheme {
                ListsPanelContent(
                    PanelState(
                        active = ListSummary(1, "Groceries"),
                        others = listOf(ListSummary(2, "Hardware"), ListSummary(3, "Fête d'anniversaire")),
                    ),
                    onSelect = {},
                    onNewList = {},
                )
            }
        }
        composeRule.onNode(hasTestTag("list_drag_handle_2"), useUnmergedTree = true).performTouchInput {
            down(center)
            moveBy(Offset(0f, height * 1.8f))
        }

        // Let the row that makes room finish sliding into place.
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()

        composeRule.onRoot().captureRoboImage("src/test/screenshots/lists_panel_dragging_dark.png")
    }

    /** An item held still on its handle past a long press, then dragged past the next row: no menu, the rows swap. */
    @Test
    fun mainItemDraggingAfterHoldDark() {
        composeRule.setContent { ListItNicerTheme { MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) } }
        composeRule.onNode(hasTestTag("drag_handle_1"), useUnmergedTree = true).performTouchInput {
            down(center)
            advanceEventTime(1_000)
            moveBy(Offset(0f, height * 2f))
        }

        // Let the row that makes room finish sliding into place.
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_item_dragging_after_hold_dark.png")
    }

    @Test
    fun mainNothingToImportDark() {
        composeRule.setContent {
            val host = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { host.showSnackbar("Nothing to import", duration = SnackbarDuration.Indefinite) }
            ListItNicerTheme {
                MainContent(state, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, snackbarHostState = host)
            }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/main_nothing_to_import_dark.png")
    }
}
