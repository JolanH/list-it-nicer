package app.listitnicer.ui.panel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.listitnicer.ui.theme.ListItNicerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class DeleteListDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show() =
        composeRule.setContent {
            ListItNicerTheme {
                DeleteListDialog("Groceries", onConfirm = { calls += "delete" }, onDismiss = { calls += "dismiss" })
            }
        }

    @Test
    fun `the confirmation names the list`() {
        show()

        composeRule.onNodeWithText("Delete list?").assertIsDisplayed()
        composeRule.onNodeWithText("\"Groceries\" and its items will be deleted.").assertIsDisplayed()
    }

    @Test
    fun `delete confirms and cancel dismisses`() {
        show()

        composeRule.onNodeWithText("Delete").performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(listOf("delete", "dismiss"), calls)
    }
}
