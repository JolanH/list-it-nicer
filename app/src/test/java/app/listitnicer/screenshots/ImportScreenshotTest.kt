package app.listitnicer.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.listitnicer.ui.importer.ImportContent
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
class ImportScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun importScreenDark() {
        composeRule.setContent { ListItNicerTheme { ImportContent(onCancel = {}) } }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/import_dark.png")
    }
}
