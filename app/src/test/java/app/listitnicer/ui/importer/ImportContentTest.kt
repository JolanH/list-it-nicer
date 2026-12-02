package app.listitnicer.ui.importer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.listitnicer.data.ListSummary
import app.listitnicer.domain.ShareLinkError
import app.listitnicer.ui.theme.ListItNicerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ImportContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val ready =
        ImportUiState.Ready(
            lists = listOf(ListSummary(1, "Groceries"), ListSummary(2, "Hardware")),
            targetId = 1,
            newCount = 3,
            alreadyPresent = 1,
            wontFit = 0,
        )

    private fun show(
        state: ImportUiState,
        newName: String = "Imported list",
    ) = composeRule.setContent {
        ListItNicerTheme {
            ImportContent(
                state = state,
                newName = newName,
                onNewNameChange = {},
                onSelect = { calls += "select $it" },
                onMerge = { calls += "merge" },
                onCancel = { calls += "cancel" },
            )
        }
    }

    @Test
    fun `shows the summary and the selected target`() {
        show(ready)

        composeRule.onNodeWithText("3 new items, 1 already in the list").assertIsDisplayed()
        composeRule.onNodeWithText("Groceries").assertIsSelected()
        composeRule.onNodeWithTag("import_new_name").assertDoesNotExist()
        composeRule.onNodeWithText("won't fit", substring = true).assertDoesNotExist()
    }

    @Test
    fun `shows how many items will not fit`() {
        show(ready.copy(newCount = 1, wontFit = 2))

        composeRule.onNodeWithText("1 new item, 1 already in the list").assertIsDisplayed()
        composeRule.onNodeWithText("2 items won't fit (100 per list)").assertIsDisplayed()
    }

    @Test
    fun `another list or a new list can be chosen`() {
        show(ready)

        composeRule.onNodeWithText("Hardware").performClick()
        composeRule.onNodeWithText("New list").performClick()

        assertEquals(listOf("select 2", "select null"), calls)
    }

    @Test
    fun `a new list has an editable name`() {
        show(ready.copy(targetId = null))

        composeRule.onNodeWithTag("import_new_name").assertIsDisplayed()
        composeRule.onNodeWithText("Merge").assertIsEnabled()
    }

    @Test
    fun `a new list without a name cannot be merged`() {
        show(ready.copy(targetId = null), newName = " ")

        composeRule.onNodeWithText("Merge").assertIsNotEnabled()
    }

    @Test
    fun `merge and cancel call back`() {
        show(ready)

        composeRule.onNodeWithText("Merge").performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(listOf("merge", "cancel"), calls)
    }

    @Test
    fun `a damaged link shows an error and cannot be merged`() {
        show(ImportUiState.Invalid(ShareLinkError.Corrupt))

        composeRule.onNodeWithText("This link is damaged or incomplete. Nothing was changed.").assertIsDisplayed()
        composeRule.onNodeWithText("Merge").assertDoesNotExist()
    }

    @Test
    fun `a link from a newer version says so`() {
        show(ImportUiState.Invalid(ShareLinkError.UnsupportedVersion))

        composeRule
            .onNodeWithText("This link needs a newer version of List It Nicer. Nothing was changed.")
            .assertIsDisplayed()
    }
}
