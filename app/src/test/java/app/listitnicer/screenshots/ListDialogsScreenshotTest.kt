package app.listitnicer.screenshots

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import app.listitnicer.ui.panel.DeleteListDialog
import app.listitnicer.ui.panel.RenameListDialog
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
// No screen size qualifier: under Robolectric a dialog holding a text field never goes idle at w411dp-h891dp.
@Config(qualifiers = "xxhdpi")
class ListDialogsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun renameListDark() {
        composeRule.setContent { ListItNicerTheme { RenameListDialog("Groceries", onConfirm = {}, onDismiss = {}) } }

        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/rename_list_dark.png")
    }

    @Test
    fun deleteListDark() {
        composeRule.setContent { ListItNicerTheme { DeleteListDialog("Groceries", onConfirm = {}, onDismiss = {}) } }

        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/delete_list_dark.png")
    }
}
