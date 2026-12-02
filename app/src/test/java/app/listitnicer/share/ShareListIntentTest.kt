package app.listitnicer.share

import android.content.Intent
import androidx.core.content.IntentCompat
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareListIntentTest {
    private fun Intent.target(): Intent =
        IntentCompat.getParcelableExtra(this, Intent.EXTRA_INTENT, Intent::class.java)!!

    @Test
    fun `opens the share sheet with plain text`() {
        val intent = shareListIntent("Here is my list:", "listitnicer://import?v=1&d=abc")

        assertEquals(Intent.ACTION_CHOOSER, intent.action)
        assertEquals(Intent.ACTION_SEND, intent.target().action)
        assertEquals("text/plain", intent.target().type)
    }

    @Test
    fun `the text is the message followed by the link alone on the next line`() {
        val intent = shareListIntent("Here is my list:", "listitnicer://import?v=1&d=abc")

        assertEquals(
            "Here is my list:\nlistitnicer://import?v=1&d=abc",
            intent.target().getStringExtra(Intent.EXTRA_TEXT),
        )
    }
}
