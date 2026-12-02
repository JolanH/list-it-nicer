package app.listitnicer.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ClipboardTextTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clipboard = context.getSystemService(ClipboardManager::class.java)

    @Test
    fun `an empty clipboard has no text`() {
        assertNull(context.clipboardText())
    }

    @Test
    fun `reads copied text`() {
        clipboard.setPrimaryClip(ClipData.newPlainText("l", "hello"))

        assertEquals("hello", context.clipboardText())
    }

    @Test
    fun `reads a link copied as an address`() {
        clipboard.setPrimaryClip(ClipData.newRawUri("l", Uri.parse("listitnicer://import?v=1&d=abc")))

        assertEquals("listitnicer://import?v=1&d=abc", context.clipboardText())
    }
}
