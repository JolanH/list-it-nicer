package app.listitnicer.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.listitnicer.R
import app.listitnicer.domain.Item

/** What the main screen shows. [items] are already in display order (Unchecked first, then Checked). */
data class MainUiState(
    val listId: Long?,
    val listName: String?,
    val items: List<Item>,
) {
    companion object {
        val NoList = MainUiState(listId = null, listName = null, items = emptyList())
    }
}

private val MinRowHeight = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    state: MainUiState,
    onToggle: (Item) -> Unit,
    onAdd: () -> Unit,
    onImportFromClipboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val addDescription = stringResource(R.string.main_add_item)
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(state.listName.orEmpty()) }) },
        floatingActionButton = {
            if (state.listId != null) {
                SmallFloatingActionButton(
                    onClick = onAdd,
                    modifier = Modifier.semantics { contentDescription = addDescription },
                ) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                FilledTonalButton(
                    onClick = onImportFromClipboard,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                ) {
                    Text(stringResource(R.string.main_import_clipboard))
                }
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            items(state.items, key = { it.id }) { item -> ItemRow(item, onToggle) }
        }
    }
}

@Composable
private fun ItemRow(
    item: Item,
    onToggle: (Item) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinRowHeight)
                .testTag("item_${item.id}")
                .toggleable(value = item.checked, role = Role.Checkbox, onValueChange = { onToggle(item) })
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Checkbox(checked = item.checked, onCheckedChange = null)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.padding(vertical = 8.dp)) {
            val colors = MaterialTheme.colorScheme
            val color = if (item.checked) colors.onSurfaceVariant else colors.onSurface
            Text(
                text = item.text,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
            )
            item.comment?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
