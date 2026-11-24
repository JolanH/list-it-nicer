package app.listitnicer.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import app.listitnicer.R
import app.listitnicer.ui.item.ItemFeedback
import app.listitnicer.ui.item.ItemFormContent
import app.listitnicer.ui.item.ItemFormMode
import app.listitnicer.ui.item.ItemFormViewModel
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel(),
    formViewModel: ItemFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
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

    fun closeForm() {
        formOpen = false
        editingId = null
        feedback = null
    }

    val listId = state.listId
    val editing = state.items.firstOrNull { it.id == editingId }
    if (formOpen && listId != null && (editingId == null || editing != null)) {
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
        // Import from clipboard is wired in T20.
        MainContent(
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
            // Create list is wired to the create-list flow in T15.
            onCreateList = {},
            onMoveUnchecked = viewModel::moveUnchecked,
            onImportFromClipboard = {},
            snackbarHostState = snackbar,
        )
    }
}
