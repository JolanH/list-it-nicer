package app.listitnicer.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState
import app.listitnicer.domain.Item
import app.listitnicer.ui.importer.ImportContent
import app.listitnicer.ui.importer.ImportUiState
import app.listitnicer.ui.item.ItemFormContent
import app.listitnicer.ui.item.ItemFormMode
import app.listitnicer.ui.main.MainContent
import app.listitnicer.ui.main.MainUiState
import app.listitnicer.ui.panel.ListsPanelContent
import app.listitnicer.ui.theme.ListItNicerTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The device language switches the UI to French. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w411dp-h891dp-xxhdpi")
class FrenchScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(
        expected: String,
        file: String,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent { ListItNicerTheme { content() } }

        composeRule.onNodeWithText(expected).assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$file.png")
    }

    @Test
    fun mainFrenchDark() =
        capture("Importer depuis le presse-papiers", "main_items_fr_dark") {
            val items = listOf(Item(1, "Crème fraîche", "épaisse", false), Item(2, "Œufs", null, true))
            MainContent(MainUiState(1, "Courses", items), {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
        }

    @Test
    fun emptyStateFrenchDark() =
        capture("Aucune liste pour l'instant", "main_no_lists_fr_dark") {
            MainContent(MainUiState.NoList, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
        }

    @Test
    fun addItemFrenchDark() =
        capture("Enregistrer et ajouter un autre", "item_form_add_fr_dark") {
            ItemFormContent(ItemFormMode.Add, null, 0, { _, _, _ -> }, {})
        }

    @Test
    fun listsPanelFrenchDark() =
        capture("Nouvelle liste", "lists_panel_fr_dark") {
            val panel = PanelState(ListSummary(1, "Courses"), listOf(ListSummary(2, "Bricolage")))
            ListsPanelContent(panel, onSelect = {}, onNewList = {})
        }

    @Test
    fun importFrenchDark() =
        capture("2 nouveaux articles, 1 déjà dans la liste", "import_fr_dark") {
            val state = ImportUiState.Ready(listOf(ListSummary(1, "Courses")), null, 2, 1, 1)
            ImportContent(state, "Liste importée – 2 déc. 2026", {}, {}, {}, {})
        }

    @Test
    fun theSaveButtonKeepsItsLabelOnOneLine() {
        composeRule.setContent { ListItNicerTheme { ItemFormContent(ItemFormMode.Add, null, 0, { _, _, _ -> }, {}) } }

        val save = composeRule.onNodeWithText("Enregistrer").fetchSemanticsNode().size
        val cancel = composeRule.onNodeWithText("Annuler").fetchSemanticsNode().size
        assertEquals(cancel.height, save.height)
    }
}
