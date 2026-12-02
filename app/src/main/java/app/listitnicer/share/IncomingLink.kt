package app.listitnicer.share

import android.content.Intent

private const val SCHEME = "listitnicer"

/** The Share Link a view intent asks to open (FR-15), or null for any other intent. */
fun Intent.shareLink(): String? =
    dataString?.takeIf { action == Intent.ACTION_VIEW && data?.scheme.equals(SCHEME, ignoreCase = true) }
