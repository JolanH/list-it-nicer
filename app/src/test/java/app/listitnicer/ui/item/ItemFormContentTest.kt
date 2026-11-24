package app.listitnicer.ui.item

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.listitnicer.domain.Item
import app.listitnicer.ui.theme.ListItNicerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ItemFormContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private data class Submit(val text: String, val comment: String, val addAnother: Boolean)

    private val submits = mutableListOf<Submit>()
    private var cancelled = 0

    private fun show(
        mode: ItemFormMode = ItemFormMode.Add,
        feedback: ItemFeedback? = null,
        resetCount: Int = 0,
    ) = composeRule.setContent {
        ListItNicerTheme {
            ItemFormContent(
                mode = mode,
                feedback = feedback,
                resetCount = resetCount,
                onSubmit = { text, comment, again -> submits += Submit(text, comment, again) },
                onCancel = { cancelled++ },
            )
        }
    }

    @Test
    fun `the text field is focused when the add screen opens`() {
        show()

        composeRule.onNodeWithTag("item_text").assertIsFocused()
    }

    @Test
    fun `the comment field is hidden until plus comment is tapped`() {
        show()
        composeRule.onNodeWithTag("item_comment").assertDoesNotExist()

        composeRule.onNodeWithText("+ comment").performClick()

        composeRule.onNodeWithTag("item_comment").assertIsDisplayed()
    }

    @Test
    fun `save submits the typed text and comment`() {
        show()
        composeRule.onNodeWithTag("item_text").performTextInput("Milk")
        composeRule.onNodeWithText("+ comment").performClick()
        composeRule.onNodeWithTag("item_comment").performTextInput("2 L")

        composeRule.onNodeWithText("Save").performClick()

        assertEquals(listOf(Submit("Milk", "2 L", false)), submits)
    }

    @Test
    fun `save and add another submits with the add another flag`() {
        show()
        composeRule.onNodeWithTag("item_text").performTextInput("Milk")

        composeRule.onNodeWithText("Save and add another").performClick()

        assertEquals(listOf(Submit("Milk", "", true)), submits)
    }

    @Test
    fun `cancel calls back without submitting`() {
        show()

        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, cancelled)
        assertEquals(emptyList<Submit>(), submits)
    }

    @Test
    fun `edit mode is prefilled shows the comment and has no add another button`() {
        show(ItemFormMode.Edit(Item(5, "Milk", "2 L", checked = false)))

        composeRule.onNodeWithTag("item_text").assertTextContains("Milk")
        composeRule.onNodeWithTag("item_comment").assertTextContains("2 L")
        composeRule.onNodeWithText("Save and add another").assertDoesNotExist()
        composeRule.onNodeWithText("Edit item").assertIsDisplayed()
    }

    @Test
    fun `edit of an item without a comment keeps the comment field hidden`() {
        show(ItemFormMode.Edit(Item(5, "Milk", null, checked = false)))

        composeRule.onNodeWithTag("item_comment").assertDoesNotExist()
    }

    @Test
    fun `feedback is shown as a message`() {
        show(feedback = ItemFeedback.BlankText)
        composeRule.onNodeWithText("Enter an item name").assertIsDisplayed()
    }

    @Test
    fun `a full list shows the list full message`() {
        show(feedback = ItemFeedback.ListFull)
        composeRule.onNodeWithText("List full (100 items)").assertIsDisplayed()
    }

    @Test
    fun `a fold message says whether the item is checked`() {
        show(feedback = ItemFeedback.Folded(checked = true))
        composeRule.onNodeWithText("Already in the list (checked)").assertIsDisplayed()
    }

    @Test
    fun `an unchecked fold says it is not checked`() {
        show(feedback = ItemFeedback.Folded(checked = false))
        composeRule.onNodeWithText("Already in the list (not checked)").assertIsDisplayed()
    }

    @Test
    fun `a plain save shows no message`() {
        show(feedback = ItemFeedback.Saved)
        composeRule.onNodeWithText("Enter an item name").assertDoesNotExist()
    }
}
