package app.listitnicer.ui.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.listitnicer.R
import app.listitnicer.domain.ShareLinkError

private val MinRowHeight = 56.dp

/** The Import Screen (FR-17), including the invalid link error (FR-18). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportContent(
    state: ImportUiState,
    newName: String,
    onNewNameChange: (String) -> Unit,
    onSelect: (Long?) -> Unit,
    onMerge: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.import_title)) }) },
        bottomBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            ) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.import_cancel)) }
                if (state is ImportUiState.Ready) {
                    Button(onClick = onMerge, enabled = state.targetId != null || newName.isNotBlank()) {
                        Text(stringResource(R.string.import_merge))
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            when (state) {
                ImportUiState.Loading -> Unit
                is ImportUiState.Invalid -> InvalidLink(state.error)
                is ImportUiState.Ready -> {
                    Summary(state)
                    state.lists.forEach { list ->
                        TargetRow(list.name, state.targetId == list.id) { onSelect(list.id) }
                    }
                    TargetRow(stringResource(R.string.import_new_list), state.targetId == null) { onSelect(null) }
                    if (state.targetId == null) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = onNewNameChange,
                            label = { Text(stringResource(R.string.create_list_name_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("import_new_name"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvalidLink(error: ShareLinkError) {
    val message =
        if (error == ShareLinkError.UnsupportedVersion) {
            R.string.import_error_version
        } else {
            R.string.import_error_damaged
        }
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(16.dp),
    )
}

@Composable
private fun Summary(state: ImportUiState.Ready) {
    val padding = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    val added = pluralStringResource(R.plurals.import_new_items, state.newCount, state.newCount)
    val present = pluralStringResource(R.plurals.import_already_present, state.alreadyPresent, state.alreadyPresent)
    Text(
        stringResource(R.string.import_summary, added, present),
        style = MaterialTheme.typography.titleMedium,
        modifier = padding,
    )
    if (state.wontFit > 0) {
        Text(
            pluralStringResource(R.plurals.import_wont_fit, state.wontFit, state.wontFit),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = padding,
        )
    }
    Text(
        stringResource(R.string.import_target),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
    )
}

@Composable
private fun TargetRow(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinRowHeight)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 16.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Text(name, style = MaterialTheme.typography.titleMedium)
    }
}
