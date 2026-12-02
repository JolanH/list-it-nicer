package app.listitnicer.share

import android.content.ClipboardManager
import android.content.Context

/**
 * The text on the clipboard, or null when there is none. Only ever call this from an explicit tap (FR-16).
 * Content addresses are returned as they are and never opened.
 */
fun Context.clipboardText(): String? {
    val clip = getSystemService(ClipboardManager::class.java)?.primaryClip ?: return null
    return (0 until clip.itemCount)
        .mapNotNull { clip.getItemAt(it).run { text?.toString() ?: uri?.toString() } }
        .joinToString("\n")
        .ifEmpty { null }
}
