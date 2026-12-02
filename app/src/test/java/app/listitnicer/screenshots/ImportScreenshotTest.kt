package app.listitnicer.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.listitnicer.data.ListSummary
import app.listitnicer.domain.ShareLinkError
import app.listitnicer.ui.importer.ImportContent
import app.listitnicer.ui.importer.ImportUiState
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

    private val ready =
        ImportUiState.Ready(
            lists = listOf(ListSummary(1, "Groceries"), ListSummary(2, "Hardware")),
            targetId = 1,
            newCount = 3,
            alreadyPresent = 1,
            wontFit = 0,
        )

    private fun capture(
        state: ImportUiState,
        file: String,
    ) {
        composeRule.setContent {
            ListItNicerTheme { ImportContent(state, "Imported list – 2 Dec 2026", {}, {}, {}, {}) }
        }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/$file.png")
    }

    @Test
    fun importScreenDark() = capture(ready, "import_dark")

    @Test
    fun importNewListWontFitDark() = capture(ready.copy(targetId = null, wontFit = 2), "import_new_list_dark")

    @Test
    fun importInvalidLinkDark() = capture(ImportUiState.Invalid(ShareLinkError.Corrupt), "import_invalid_dark")
}
