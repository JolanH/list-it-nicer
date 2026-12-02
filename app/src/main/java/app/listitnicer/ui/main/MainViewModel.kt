package app.listitnicer.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.listitnicer.data.DeletedItem
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.domain.Item
import app.listitnicer.domain.ItemOrdering
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.toSharedItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        lists: ListRepository,
        private val items: ItemRepository,
    ) : ViewModel() {
        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<MainUiState> =
            lists.observePanel()
                .map { it.active }
                .distinctUntilChanged()
                .flatMapLatest { active ->
                    if (active == null) {
                        flowOf(MainUiState.NoList)
                    } else {
                        items.observeItems(
                            active.id,
                        ).map { MainUiState(active.id, active.name, ItemOrdering.display(it)) }
                    }
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MainUiState.NoList)

        fun toggle(item: Item) {
            val listId = uiState.value.listId ?: return
            viewModelScope.launch { items.setChecked(listId, item.id, !item.checked) }
        }

        suspend fun delete(item: Item): DeletedItem? = uiState.value.listId?.let { items.delete(it, item.id) }

        suspend fun undoDelete(deleted: DeletedItem) {
            items.undoDelete(deleted)
        }

        /** The Share Link of the Active List, in Item Order; null when there is nothing to share (FR-14). */
        suspend fun shareLink(): String? {
            val listId = uiState.value.listId ?: return null
            val inItemOrder = items.observeItems(listId).first()
            return if (inItemOrder.isEmpty()) null else ShareLink.encode(inItemOrder.map { it.toSharedItem() })
        }

        fun setAllChecked(checked: Boolean) {
            val listId = uiState.value.listId ?: return
            viewModelScope.launch { items.setAllChecked(listId, checked) }
        }

        /** [from] and [to] are positions in the Unchecked sublist (FR-12). */
        fun moveUnchecked(
            from: Int,
            to: Int,
        ) {
            val listId = uiState.value.listId ?: return
            viewModelScope.launch { items.moveUnchecked(listId, from, to) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
