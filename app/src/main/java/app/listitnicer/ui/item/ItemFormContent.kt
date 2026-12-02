package app.listitnicer.ui.item

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.listitnicer.R
import app.listitnicer.domain.Item

sealed interface ItemFormMode {
    data object Add : ItemFormMode

    data class Edit(val item: Item) : ItemFormMode
}

/**
 * Add and edit screen (FR-7, FR-10). [feedback] is shown under the fields. Changing [resetCount] clears the
 * fields and refocuses the text field, for "save and add another".
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemFormContent(
    mode: ItemFormMode,
    feedback: ItemFeedback?,
    resetCount: Int,
    onSubmit: (text: String, comment: String, addAnother: Boolean) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editing = (mode as? ItemFormMode.Edit)?.item
    var text by rememberSaveable(resetCount) { mutableStateOf(editing?.text.orEmpty()) }
    var comment by rememberSaveable(resetCount) { mutableStateOf(editing?.comment.orEmpty()) }
    var showComment by rememberSaveable(resetCount) { mutableStateOf(comment.isNotEmpty()) }
    val focusRequester = remember { FocusRequester() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            val title = if (editing == null) R.string.item_form_add_title else R.string.item_form_edit_title
            TopAppBar(title = { Text(stringResource(title)) })
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.item_form_text_label)) },
                singleLine = true,
                isError = feedback == ItemFeedback.BlankText,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag("item_text"),
            )
            LaunchedEffect(resetCount) { focusRequester.requestFocus() }
            if (showComment) {
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(stringResource(R.string.item_form_comment_label)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("item_comment"),
                )
            } else {
                TextButton(onClick = { showComment = true }) { Text(stringResource(R.string.item_form_add_comment)) }
            }
            FeedbackText(feedback)
            // A button that does not fit moves to the next line instead of being squeezed (long French labels).
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.item_form_cancel)) }
                if (editing == null) {
                    OutlinedButton(onClick = { onSubmit(text, comment, true) }) {
                        Text(stringResource(R.string.item_form_save_add_another))
                    }
                }
                Button(onClick = { onSubmit(text, comment, false) }) { Text(stringResource(R.string.item_form_save)) }
            }
        }
    }
}

@Composable
private fun FeedbackText(feedback: ItemFeedback?) {
    val (message, isError) =
        when (feedback) {
            null, ItemFeedback.Saved -> return
            ItemFeedback.BlankText -> stringResource(R.string.item_error_blank) to true
            ItemFeedback.ListFull -> stringResource(R.string.item_error_list_full) to true
            is ItemFeedback.Folded -> {
                val id = if (feedback.checked) R.string.item_folded_checked else R.string.item_folded_unchecked
                stringResource(id) to false
            }
        }
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
