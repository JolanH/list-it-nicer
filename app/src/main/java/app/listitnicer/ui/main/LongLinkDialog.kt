package app.listitnicer.ui.main

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.listitnicer.R

/** Warns that some messengers would cut the Share Link, before sharing it (FR-14). */
@Composable
fun LongLinkDialog(
    onShareAnyway: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.share_long_title)) },
        text = { Text(stringResource(R.string.share_long_message)) },
        confirmButton = {
            TextButton(onClick = onShareAnyway) { Text(stringResource(R.string.share_long_anyway)) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.create_list_cancel)) }
        },
    )
}
