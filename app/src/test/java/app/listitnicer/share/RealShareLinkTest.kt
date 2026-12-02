package app.listitnicer.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.MainActivity
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.SharedItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A real link, from the view intent to the merged List, through the app's own wiring and database.
 * It runs on its own SDK level to get its own Robolectric sandbox: work the real app leaves behind otherwise
 * stops the Compose tests that run after it from going idle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class RealShareLinkTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun waitForText(text: String) =
        composeRule.waitUntil(15_000) { composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun `a link opened from outside can be merged into the app`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val link = ShareLink.encode(listOf(SharedItem("Crème fraîche", "épaisse"), SharedItem("Baguette", null)))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).setClass(context, MainActivity::class.java)

        Robolectric.buildActivity(MainActivity::class.java, intent).setup().use {
            waitForText("2 new items, 0 already in the list")
            composeRule.onNodeWithText("Merge").performClick()

            waitForText("Baguette")
            composeRule.onNodeWithText("Crème fraîche").assertIsDisplayed()
            composeRule.onNodeWithText("épaisse").assertIsDisplayed()
        }
    }
}
