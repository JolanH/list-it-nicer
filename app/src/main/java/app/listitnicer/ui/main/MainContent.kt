package app.listitnicer.ui.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.zIndex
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
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit,
    onCheckAll: () -> Unit,
    onUncheckAll: () -> Unit,
    onCreateList: () -> Unit,
    onMoveUnchecked: (from: Int, to: Int) -> Unit,
    onImportFromClipboard: () -> Unit,
    onOpenPanel: () -> Unit = {},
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
                actions = { if (state.listId != null) OverflowMenu(onCheckAll, onUncheckAll) },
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
                    .heightIn(min = MinRowHeight)
                    .testTag("item_${item.id}")
                    .combinedClickable(
                        role = Role.Checkbox,
                        onClick = { onToggle(item) },
                        onLongClick = { menuOpen = true },
                    )
                    .semantics { toggleableState = ToggleableState(item.checked) }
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
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            if (dragHandle != null) {
                Spacer(Modifier.weight(1f))
                Box(dragHandle.size(48.dp).testTag("drag_handle_${item.id}"), contentAlignment = Alignment.Center) {
                    Text(
                        "\u2261",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

/** Row geometry captured when a drag starts, so the drop slot never depends on a layout that is catching up. */
private class DragSession(
    val id: Long,
    val from: Int,
    /** Unchecked Items other than the dragged one, in order. */
    val others: List<Item>,
    val tops: Map<Long, Int>,
    val sizes: Map<Long, Int>,
    val firstTop: Int,
    /** Centers of [others], with ±infinity for rows scrolled out of view. */
    val otherCenters: List<Float>,
)

/**
 * The Items as a list in which Unchecked Items can be dragged by their handle (FR-12). The order is reshuffled
 * locally while dragging and committed once on release; Checked Items have no handle and stay below.
 * Dragging does not scroll the list, so a move stays within the visible rows.
 */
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
    // Local order while dragging and until the stored order arrives (a new `items` resets it).
    var local by remember(items) { mutableStateOf(items) }
    val onMove = rememberUpdatedState(onMoveUnchecked)
    var session by remember { mutableStateOf<DragSession?>(null) }
    var slot by remember { mutableIntStateOf(0) }
    var translation by remember { mutableFloatStateOf(0f) }
    var dragTotal by remember { mutableFloatStateOf(0f) }

    fun startDrag(id: Long) {
        val unchecked = local.filter { !it.checked }
        val visible = listState.layoutInfo.visibleItemsInfo.associateBy { it.key }
        val self = visible[id] ?: return
        val others = unchecked.filter { it.id != id }
        val firstVisible = listState.firstVisibleItemIndex
        val centers =
            others.map { other ->
                val info = visible[other.id]
                when {
                    info != null -> info.offset + info.size / 2f
                    local.indexOfFirst { it.id == other.id } < firstVisible -> Float.NEGATIVE_INFINITY
                    else -> Float.POSITIVE_INFINITY
                }
            }
        val from = unchecked.indexOfFirst { it.id == id }
        val first = visible[unchecked.first().id]?.offset ?: self.offset
        session =
            DragSession(
                id, from, others,
                tops = visible.mapValues { it.value.offset }.mapKeys { it.key as Long },
                sizes = visible.mapValues { it.value.size }.mapKeys { it.key as Long },
                firstTop = first,
                otherCenters = centers,
            )
        slot = from
        translation = 0f
    }

    fun dragBy(total: Float) {
        val drag = session ?: return
        val center = drag.tops.getValue(drag.id) + drag.sizes.getValue(drag.id) / 2f + total
        val k = drag.otherCenters.count { it < center }
        val dragged = items.first { it.id == drag.id }
        val unchecked = drag.others.take(k) + dragged + drag.others.drop(k)
        local = unchecked + items.filter { it.checked }
        slot = k
        val slotTop = drag.firstTop + drag.others.take(k).sumOf { drag.sizes[it.id] ?: 0 }
        translation = drag.tops.getValue(drag.id) + total - slotTop
    }

    LazyColumn(state = listState, contentPadding = padding) {
        items(local, key = { it.id }) { item ->
            val handle =
                if (item.checked) {
                    null
                } else {
                    Modifier.pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = {
                                dragTotal = 0f
                                startDrag(item.id)
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragTotal += amount.y
                                dragBy(dragTotal)
                            },
                            onDragEnd = {
                                val finished = session
                                session = null
                                translation = 0f
                                if (finished != null && slot != finished.from) onMove.value(finished.from, slot)
                            },
                            onDragCancel = {
                                session = null
                                translation = 0f
                                local = items
                            },
                        )
                    }
                }
            ItemRow(
                item = item,
                onToggle = onToggle,
                onEdit = onEdit,
                onDelete = onDelete,
                dragHandle = handle,
                modifier =
                    if (session?.id == item.id) {
                        Modifier.zIndex(1f).graphicsLayer { translationY = translation }
                    } else {
                        Modifier.animateItem()
                    },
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
