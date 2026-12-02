package app.listitnicer.screenshots

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import app.listitnicer.ui.main.LongLinkDialog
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
class ShareScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longLinkWarningDark() {
        composeRule.setContent { ListItNicerTheme { LongLinkDialog(onShareAnyway = {}, onCancel = {}) } }

        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/long_link_warning_dark.png")
    }
}
