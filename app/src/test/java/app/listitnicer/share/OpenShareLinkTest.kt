package app.listitnicer.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A tapped Share Link opens the Import Screen, whether or not the app was running (FR-15). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class OpenShareLinkTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val link = "listitnicer://import?v=1&d=abc"

    private fun viewIntent(uri: String = link) =
        Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setClass(context, MainActivity::class.java)

    private fun launch(intent: Intent) = Robolectric.buildActivity(MainActivity::class.java, intent).setup()

    @Test
    fun `a browsable view intent for the scheme resolves to the app`() {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(link))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage(context.packageName)

        val found = context.packageManager.queryIntentActivities(intent, 0)

        assertEquals(listOf(MainActivity::class.java.name), found.map { it.activityInfo.name })
    }

    @Test
    fun `opening a link when the app is not running shows the import screen`() {
        launch(viewIntent()).use {
            composeRule.onNodeWithText("Import list").assertIsDisplayed()
        }
    }

    @Test
    fun `opening a link while the app is running shows the import screen`() {
        launch(Intent(context, MainActivity::class.java)).use { controller ->
            composeRule.onNodeWithText("Import list").assertDoesNotExist()

            controller.newIntent(viewIntent())

            composeRule.onNodeWithText("Import list").assertIsDisplayed()
        }
    }

    @Test
    fun `cancel leaves the import screen and the same link can be opened again`() {
        launch(viewIntent()).use { controller ->
            composeRule.onNodeWithText("Cancel").performClick()
            composeRule.onNodeWithText("Import list").assertDoesNotExist()

            controller.newIntent(viewIntent())

            composeRule.onNodeWithText("Import list").assertIsDisplayed()
        }
    }

    @Test
    fun `reopening the app from recents does not import the old link again`() {
        launch(viewIntent().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)).use {
            composeRule.onNodeWithText("Import list").assertDoesNotExist()
        }
    }

    @Test
    fun `only view intents with the scheme carry a share link`() {
        assertEquals(link, viewIntent().shareLink())
        assertNull(viewIntent("https://example.org/import").shareLink())
        assertNull(Intent(Intent.ACTION_MAIN).shareLink())
    }
}
