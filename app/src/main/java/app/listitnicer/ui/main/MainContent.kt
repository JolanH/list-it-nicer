package app.listitnicer.ui.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.listitnicer.R
import app.listitnicer.domain.Item
import app.listitnicer.ui.common.rememberDragReorder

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

/** The touch area of a drag handle, from the right edge of the screen. The icon stays 48dp. */
private val DragZoneWidth = 104.dp
private val RowShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    state: MainUiState,
    onToggle: (Item) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit,
    onCheckAll: () -> Unit,
    onUncheckAll: () -> Unit,
    onCreateList: () -> Unit,
    onMoveUnchecked: (from: Int, to: Int) -> Unit,
    onImportFromClipboard: () -> Unit,
    onOpenPanel: () -> Unit = {},
    onShare: () -> Unit = {},
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val addDescription = stringResource(R.string.main_add_item)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(state.listName.orEmpty()) },
                navigationIcon = { OpenPanelButton(onOpenPanel) },
                actions = {
                    if (state.listId != null) {
                        OverflowMenu(
                            state.items.isNotEmpty(),
                            onShare,
                            onCheckAll,
                            onUncheckAll,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
        if (state.listId == null) {
            EmptyState(onCreateList, Modifier.padding(padding))
        } else {
            ItemList(state.items, padding, onToggle, onEdit, onDelete, onMoveUnchecked)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(
    item: Item,
    onToggle: (Item) -> Unit,
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit,
    dragHandle: Modifier?,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    // Inside the row's own padding, not list spacing: dragging adds up the rows' heights.
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .heightIn(min = MinRowHeight)
                    .testTag("item_${item.id}")
                    .clip(RowShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RowShape)
                    .combinedClickable(
                        role = Role.Checkbox,
                        onClick = { onToggle(item) },
                        onLongClick = { menuOpen = true },
                    )
                    .semantics { toggleableState = ToggleableState(item.checked) }
                    .padding(horizontal = 12.dp),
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
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            if (dragHandle != null) {
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(48.dp).testTag("drag_handle_${item.id}"), contentAlignment = Alignment.Center) {
                    Text(
                        "\u2261",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (dragHandle != null) {
            // Wider than the icon and as tall as the row with its gaps: the handle is easy to catch.
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                Box(dragHandle.fillMaxHeight().width(DragZoneWidth))
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.main_edit_item)) },
                onClick = {
                    menuOpen = false
                    onEdit(item)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.main_delete_item)) },
                onClick = {
                    menuOpen = false
                    onDelete(item)
                },
            )
        }
    }
}

@Composable
private fun OverflowMenu(
    canShare: Boolean,
    onShare: () -> Unit,
    onCheckAll: () -> Unit,
    onUncheckAll: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.main_more_options)
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.semantics { contentDescription = description }) {
            Text("\u22EE", style = MaterialTheme.typography.titleLarge)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.main_share_list)) },
                enabled = canShare,
                onClick = {
                    open = false
                    onShare()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.main_check_all)) },
                onClick = {
                    open = false
                    onCheckAll()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.main_uncheck_all)) },
                onClick = {
                    open = false
                    onUncheckAll()
                },
            )
        }
    }
}

@Composable
private fun EmptyState(
    onCreateList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.main_no_lists_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.main_no_lists_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onCreateList) { Text(stringResource(R.string.main_create_list)) }
    }
}

/** The Items as a list in which Unchecked Items can be dragged by their handle (FR-12); Checked Items stay below. */
@Composable
private fun ItemList(
    items: List<Item>,
    padding: PaddingValues,
    onToggle: (Item) -> Unit,
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit,
    onMoveUnchecked: (from: Int, to: Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val reorder = rememberDragReorder(listState, items, { it.id }, { !it.checked }, onMoveUnchecked)
    // Padded rather than content-padded: the bars are see-through, so Items must not scroll under them.
    LazyColumn(state = listState, modifier = Modifier.padding(padding)) {
        items(reorder.shown, key = { it.id }) { item ->
            ItemRow(
                item = item,
                onToggle = onToggle,
                onEdit = onEdit,
                onDelete = onDelete,
                dragHandle = if (item.checked) null else reorder.handle(item.id),
                modifier = reorder.draggedModifier(item.id) ?: Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun OpenPanelButton(onOpenPanel: () -> Unit) {
    val description = stringResource(R.string.main_open_lists)
    IconButton(onClick = onOpenPanel, modifier = Modifier.semantics { contentDescription = description }) {
        Text("\u2630", style = MaterialTheme.typography.titleLarge)
    }
}
