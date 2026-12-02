package app.listitnicer.ui.panel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.listitnicer.ui.theme.ListItNicerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// No screen size qualifier: under Robolectric a dialog holding a text field never goes idle at w411dp-h891dp.
@Config(qualifiers = "xxhdpi")
class RenameListDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val confirmed = mutableListOf<String>()

    private fun show() =
        composeRule.setContent {
            ListItNicerTheme { RenameListDialog("Groceries", onConfirm = { confirmed += it }, onDismiss = {}) }
        }

    @Test
    fun `the field is prefilled with the current name`() {
        show()

        composeRule.onNodeWithTag("list_name").assertTextContains("Groceries")
    }

    @Test
    fun `save submits the new name`() {
        show()
        composeRule.onNodeWithTag("list_name").performTextReplacement("Market")

        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf("Market"), confirmed)
    }

    @Test
    fun `an empty name is rejected with a message`() {
        show()
        composeRule.onNodeWithTag("list_name").performTextReplacement(" ")

        composeRule.onNodeWithText("Save").performClick()

        assertEquals(emptyList<String>(), confirmed)
        composeRule.onNodeWithText("Enter a list name").assertIsDisplayed()
    }
}
