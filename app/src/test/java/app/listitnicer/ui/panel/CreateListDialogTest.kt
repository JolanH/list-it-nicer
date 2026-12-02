package app.listitnicer.ui.panel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
class CreateListDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val confirmed = mutableListOf<String>()
    private var dismissed = 0

    private fun show() =
        composeRule.setContent {
            ListItNicerTheme { CreateListDialog(onConfirm = { confirmed += it }, onDismiss = { dismissed++ }) }
        }

    @Test
    fun `the name field is focused`() {
        show()

        composeRule.onNodeWithTag("list_name").assertIsFocused()
    }

    @Test
    fun `create submits the typed name`() {
        show()
        composeRule.onNodeWithTag("list_name").performTextInput("Hardware")

        composeRule.onNodeWithText("Create").performClick()

        assertEquals(listOf("Hardware"), confirmed)
    }

    @Test
    fun `an empty name is rejected with a message`() {
        show()

        composeRule.onNodeWithText("Create").performClick()

        assertEquals(emptyList<String>(), confirmed)
        composeRule.onNodeWithText("Enter a list name").assertIsDisplayed()
    }

    @Test
    fun `a whitespace only name is rejected`() {
        show()
        composeRule.onNodeWithTag("list_name").performTextInput("   ")

        composeRule.onNodeWithText("Create").performClick()

        assertEquals(emptyList<String>(), confirmed)
    }

    @Test
    fun `cancel dismisses without submitting`() {
        show()

        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, dismissed)
        assertEquals(emptyList<String>(), confirmed)
    }
}
