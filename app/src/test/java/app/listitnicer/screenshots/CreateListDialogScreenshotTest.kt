package app.listitnicer.screenshots

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.listitnicer.ui.panel.CreateListDialog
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
class CreateListDialogScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show() =
        composeRule.setContent {
            ListItNicerTheme {
                CreateListDialog(
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

    @Test
    fun createListDark() {
        show()

        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/create_list_dark.png")
    }

    @Test
    fun createListErrorDark() {
        show()
        composeRule.onNodeWithText("Create").performClick()

        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/create_list_error_dark.png")
    }
}
