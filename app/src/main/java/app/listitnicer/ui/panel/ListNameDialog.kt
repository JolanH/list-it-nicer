package app.listitnicer.ui.panel

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.listitnicer.R

/** Asks for the name of a new List (FR-1). */
@Composable
fun CreateListDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) = ListNameDialog(R.string.create_list_title, R.string.create_list_create, "", onConfirm, onDismiss)

/** Asks for the new name of a List (FR-4). */
@Composable
fun RenameListDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) = ListNameDialog(R.string.rename_list_title, R.string.rename_list_save, currentName, onConfirm, onDismiss)

/** A dialog with one name field. An empty or whitespace-only name is rejected with a message. */
@Composable
private fun ListNameDialog(
    @StringRes title: Int,
    @StringRes confirmLabel: Int,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var showError by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                label = { Text(stringResource(R.string.create_list_name_label)) },
                singleLine = true,
                isError = showError,
                supportingText = { if (showError) Text(stringResource(R.string.create_list_error_blank)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag("list_name"),
            )
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isBlank()) showError = true else onConfirm(name) },
            ) { Text(stringResource(confirmLabel)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.create_list_cancel)) }
        },
    )
}
