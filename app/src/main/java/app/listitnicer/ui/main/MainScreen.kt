package app.listitnicer.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.listitnicer.R
import app.listitnicer.data.AppliedMerge
import app.listitnicer.domain.ShareLink
import app.listitnicer.share.clipboardText
import app.listitnicer.share.shareListIntent
import app.listitnicer.ui.importer.ImportRoute
import app.listitnicer.ui.importer.ImportViewModel
import app.listitnicer.ui.item.ItemFeedback
import app.listitnicer.ui.item.ItemFormContent
import app.listitnicer.ui.item.ItemFormMode
import app.listitnicer.ui.item.ItemFormViewModel
import app.listitnicer.ui.panel.CreateListDialog
import app.listitnicer.ui.panel.DeleteListDialog
import app.listitnicer.ui.panel.ListsPanelContent
import app.listitnicer.ui.panel.PanelViewModel
import app.listitnicer.ui.panel.RenameListDialog
import app.listitnicer.ui.theme.blurredBehindPanel
import app.listitnicer.ui.theme.canBlurLayers
import app.listitnicer.ui.theme.panelGlass
import kotlinx.coroutines.launch

private val PanelWidth = 280.dp

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel(),
    formViewModel: ItemFormViewModel = hiltViewModel(),
    panelViewModel: PanelViewModel = hiltViewModel(),
    importViewModel: ImportViewModel = hiltViewModel(),
    incomingLink: String? = null,
    onIncomingLinkTaken: () -> Unit = {},
    readClipboard: (() -> String?)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val panel by panelViewModel.panel.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showCreateList by rememberSaveable { mutableStateOf(false) }
    var longLink by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val shareMessage = stringResource(R.string.share_message)
    var renamingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val copyName = stringResource(R.string.panel_copy_name)
    val listDeletedMessage = stringResource(R.string.panel_list_deleted)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var formOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var feedback by remember { mutableStateOf<ItemFeedback?>(null) }
    var resetCount by remember { mutableIntStateOf(0) }
    val foldedChecked = stringResource(R.string.item_folded_checked)
    val foldedUnchecked = stringResource(R.string.item_folded_unchecked)
    val deletedMessage = stringResource(R.string.main_item_deleted)
    val undoLabel = stringResource(R.string.main_undo)

    var importLink by rememberSaveable { mutableStateOf<String?>(null) }

    fun openImport(link: String) {
        importLink = link
        // The Import Screen takes over: no dialog may stay on top of it.
        showCreateList = false
        renamingId = null
        deletingId = null
        longLink = null
    }
    LaunchedEffect(incomingLink) {
        if (incomingLink != null) {
            openImport(incomingLink)
            onIncomingLinkTaken()
        }
    }

    val nothingToImport = stringResource(R.string.main_nothing_to_import)

    fun importFromClipboard() {
        val text = if (readClipboard != null) readClipboard() else context.clipboardText()
        val link = text?.let(ShareLink::extract)
        if (link != null) {
            openImport(link)
        } else {
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(nothingToImport)
            }
        }
    }

    fun closeForm() {
        formOpen = false
        editingId = null
        feedback = null
    }

    val listId = state.listId
    val editing = state.items.firstOrNull { it.id == editingId }

    fun onMerged(applied: AppliedMerge) {
        importLink = null
        closeForm()
        scope.launch {
            drawerState.snapTo(DrawerValue.Closed)
            snackbar.currentSnackbarData?.dismiss()
            val count = applied.addedIds.size
            val message = context.resources.getQuantityString(R.plurals.import_merged, count, count)
            if (snackbar.showSnackbar(message, undoLabel, duration = SnackbarDuration.Long) ==
                SnackbarResult.ActionPerformed
            ) {
                importViewModel.undo(applied)
            }
        }
    }

    val opened = importLink
    if (opened != null) {
        ImportRoute(opened, importViewModel, onCancel = { importLink = null }, onMerged = ::onMerged)
    } else if (formOpen && listId != null && (editingId == null || editing != null)) {
        BackHandler { closeForm() }
        ItemFormContent(
            mode = if (editing == null) ItemFormMode.Add else ItemFormMode.Edit(editing),
            feedback = feedback,
            resetCount = resetCount,
            onSubmit = { text, comment, addAnother ->
                scope.launch {
                    val result =
                        if (editing == null) {
                            formViewModel.add(listId, text, comment)
                        } else {
                            formViewModel.edit(listId, editing.id, text, comment)
                        }
                    feedback = result
                    val saved = result is ItemFeedback.Saved || result is ItemFeedback.Folded
                    if (saved && addAnother && editing == null) {
                        resetCount++
                    } else if (saved) {
                        closeForm()
                        if (result is ItemFeedback.Folded) {
                            snackbar.showSnackbar(if (result.checked) foldedChecked else foldedUnchecked)
                        }
                    }
                }
            },
            onCancel = ::closeForm,
        )
    } else {
        BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                // The width is fixed: a sheet that changes size while it starts opening snaps back to closed.
                ModalDrawerSheet(
                    modifier = Modifier.width(PanelWidth),
                    drawerContainerColor = panelGlass(canBlurLayers),
                ) {
                    // Composed only while open or animating, so the closed panel is not in the semantics tree.
                    val closed = drawerState.isClosed && drawerState.targetValue == DrawerValue.Closed
                    if (!closed) {
                        ListsPanelContent(
                            panel = panel,
                            onSelect = {
                                panelViewModel.activate(it)
                                scope.launch { drawerState.close() }
                            },
                            onNewList = { showCreateList = true },
                            onRename = { renamingId = it.id },
                            onClone = { list -> panelViewModel.clone(list.id) { copyName.format(it) } },
                            onDelete = { deletingId = it.id },
                            onMove = panelViewModel::move,
                        )
                    }
                }
            },
        ) {
            MainContent(
                modifier = Modifier.blurredBehindPanel(drawerState, PanelWidth),
                state = state,
                onToggle = viewModel::toggle,
                onAdd = { formOpen = true },
                onEdit = {
                    editingId = it.id
                    formOpen = true
                },
                onDelete = { item ->
                    scope.launch {
                        val deleted = viewModel.delete(item) ?: return@launch
                        snackbar.currentSnackbarData?.dismiss()
                        if (snackbar.showSnackbar(deletedMessage, undoLabel, duration = SnackbarDuration.Long) ==
                            SnackbarResult.ActionPerformed
                        ) {
                            viewModel.undoDelete(deleted)
                        }
                    }
                },
                onCheckAll = { viewModel.setAllChecked(true) },
                onUncheckAll = { viewModel.setAllChecked(false) },
                onCreateList = { showCreateList = true },
                onMoveUnchecked = viewModel::moveUnchecked,
                onImportFromClipboard = ::importFromClipboard,
                snackbarHostState = snackbar,
                onOpenPanel = { scope.launch { drawerState.open() } },
                onShare = {
                    scope.launch {
                        val link = viewModel.shareLink() ?: return@launch
                        if (ShareLink.isTooLong(link)) {
                            longLink = link
                        } else {
                            context.startActivity(shareListIntent(shareMessage, link))
                        }
                    }
                },
            )
        }
    }

    if (showCreateList) {
        CreateListDialog(
            onConfirm = { name ->
                scope.launch {
                    if (panelViewModel.create(name)) {
                        showCreateList = false
                        drawerState.close()
                    }
                }
            },
            onDismiss = { showCreateList = false },
        )
    }

    val panelLists = listOfNotNull(panel.active) + panel.others
    panelLists.firstOrNull { it.id == renamingId }?.let { list ->
        RenameListDialog(
            currentName = list.name,
            onConfirm = { name -> scope.launch { if (panelViewModel.rename(list.id, name)) renamingId = null } },
            onDismiss = { renamingId = null },
        )
    }
    panelLists.firstOrNull { it.id == deletingId }?.let { list ->
        DeleteListDialog(
            listName = list.name,
            onConfirm = {
                deletingId = null
                scope.launch {
                    // The snackbar belongs to the main screen, so the panel has to be out of the way.
                    drawerState.close()
                    val deleted = panelViewModel.delete(list.id) ?: return@launch
                    snackbar.currentSnackbarData?.dismiss()
                    if (snackbar.showSnackbar(listDeletedMessage, undoLabel, duration = SnackbarDuration.Long) ==
                        SnackbarResult.ActionPerformed
                    ) {
                        panelViewModel.undoDelete(deleted)
                    }
                }
            },
            onDismiss = { deletingId = null },
        )
    }

    longLink?.let { link ->
        LongLinkDialog(
            onShareAnyway = {
                longLink = null
                context.startActivity(shareListIntent(shareMessage, link))
            },
            onCancel = { longLink = null },
        )
    }
}
