package app.listitnicer.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.listitnicer.R
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState
import app.listitnicer.ui.common.rememberDragReorder
import app.listitnicer.ui.theme.ListsPanelTheme

private val MinRowHeight = 56.dp

/** Lists Panel (FR-2): the Active List highlighted and pinned on top, then the others, draggable, in Panel Order. */
@Composable
fun ListsPanelContent(
    panel: PanelState,
    onSelect: (Long) -> Unit,
    onNewList: () -> Unit,
    onRename: (ListSummary) -> Unit = {},
    onClone: (ListSummary) -> Unit = {},
    onDelete: (ListSummary) -> Unit = {},
    onMove: (from: Int, to: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val actions = ListActions(onSelect, onRename, onClone, onDelete)
    val listState = rememberLazyListState()
    val rows = remember(panel) { listOfNotNull(panel.active) + panel.others }
    val reorder = rememberDragReorder(listState, rows, { it.id }, { it.id != panel.active?.id }, onMove)
    ListsPanelTheme {
        Column(modifier = modifier.padding(vertical = 16.dp)) {
            LazyColumn(state = listState, modifier = Modifier.weight(1f, fill = false)) {
                items(reorder.shown, key = { it.id }) { list ->
                    val selected = list.id == panel.active?.id
                    ListRow(
                        list = list,
                        selected = selected,
                        actions = actions,
                        dragHandle = if (selected) null else reorder.handle(list.id),
                        modifier = reorder.draggedModifier(list.id) ?: Modifier.animateItem(),
                    )
                }
            }
            FilledTonalButton(onClick = onNewList, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(stringResource(R.string.panel_new_list))
            }
        }
    }
}

private data class ListActions(
    val select: (Long) -> Unit,
    val rename: (ListSummary) -> Unit,
    val clone: (ListSummary) -> Unit,
    val delete: (ListSummary) -> Unit,
)

@Composable
private fun ListRow(
    list: ListSummary,
    selected: Boolean,
    actions: ListActions,
    dragHandle: Modifier?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val background = if (selected) colors.primaryContainer else colors.surfaceContainerLow
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MinRowHeight)
                .background(background)
                .clickable(role = Role.Button) { actions.select(list.id) }
                .semantics { this.selected = selected }
                .padding(start = 24.dp, end = 8.dp),
    ) {
        Text(
            text = list.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = content,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        if (dragHandle != null) {
            Box(dragHandle.size(48.dp).testTag("list_drag_handle_${list.id}"), contentAlignment = Alignment.Center) {
                Text("\u2261", style = MaterialTheme.typography.headlineSmall, color = content)
            }
        }
        ListOptions(list, content, actions)
    }
}

@Composable
private fun ListOptions(
    list: ListSummary,
    tint: Color,
    actions: ListActions,
) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.panel_list_options, list.name)

    fun choose(action: (ListSummary) -> Unit) {
        open = false
        action(list)
    }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.semantics { contentDescription = description }) {
            Text("\u22EE", style = MaterialTheme.typography.titleLarge, color = tint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.panel_rename)) },
                onClick = { choose(actions.rename) },
            )
            DropdownMenuItem(text = { Text(stringResource(R.string.panel_clone)) }, onClick = { choose(actions.clone) })
            DropdownMenuItem(
                text = { Text(stringResource(R.string.panel_delete)) },
                onClick = { choose(actions.delete) },
            )
        }
    }
}
