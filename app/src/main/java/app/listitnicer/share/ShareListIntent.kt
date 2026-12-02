package app.listitnicer.share

import android.content.Intent

/** The Android share sheet for a List: a one-line [message] and the [link] alone on the next line (FR-14). */
fun shareListIntent(
    message: String,
    link: String,
): Intent {
    val send =
        Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "$message\n$link")
    return Intent.createChooser(send, null)
}
