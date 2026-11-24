package app.listitnicer.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.listitnicer.domain.Item
import app.listitnicer.ui.item.ItemFeedback
import app.listitnicer.ui.item.ItemFormContent
import app.listitnicer.ui.item.ItemFormMode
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
class ItemFormScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(
        name: String,
        mode: ItemFormMode,
        feedback: ItemFeedback? = null,
    ) {
        composeRule.setContent {
            ListItNicerTheme {
                ItemFormContent(mode, feedback, resetCount = 0, onSubmit = {
                        _,
                        _,
                        _,
                    ->
                }, onCancel = {})
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun addDark() = capture("item_form_add_dark", ItemFormMode.Add)

    @Test
    fun editDark() = capture("item_form_edit_dark", ItemFormMode.Edit(Item(1, "Crème fraîche", "épaisse", false)))

    @Test
    fun listFullDark() = capture("item_form_list_full_dark", ItemFormMode.Add, ItemFeedback.ListFull)

    @Test
    fun foldedCheckedDark() = capture("item_form_folded_dark", ItemFormMode.Add, ItemFeedback.Folded(checked = true))
}
