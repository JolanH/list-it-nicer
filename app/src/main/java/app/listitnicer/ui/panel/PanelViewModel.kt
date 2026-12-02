package app.listitnicer.ui.panel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.listitnicer.data.DeletedList
import app.listitnicer.data.ListRepository
import app.listitnicer.data.PanelState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PanelViewModel
    @Inject
    constructor(private val lists: ListRepository) : ViewModel() {
        val panel: StateFlow<PanelState> =
            lists.observePanel()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PanelState(null, emptyList()))

        /** Creates a List and makes it active (FR-1); false when the name is empty. */
        suspend fun create(name: String): Boolean = lists.createList(name) != null

        fun activate(id: Long) {
            viewModelScope.launch { lists.setActive(id) }
        }

        /** False when the name is empty (FR-4). */
        suspend fun rename(
            id: Long,
            name: String,
        ): Boolean = lists.renameList(id, name)

        fun clone(
            id: Long,
            copyName: (String) -> String,
        ) {
            viewModelScope.launch { lists.cloneList(id, copyName) }
        }

        /** Moves a non-active List; [from] and [to] are positions among those in Panel Order (FR-2). */
        fun move(
            from: Int,
            to: Int,
        ) {
            viewModelScope.launch {
                val ids = lists.panel().others.mapTo(mutableListOf()) { it.id }
                if (from in ids.indices && to in ids.indices) {
                    ids.add(to, ids.removeAt(from))
                    lists.reorderPanel(ids)
                }
            }
        }

        suspend fun delete(id: Long): DeletedList? = lists.deleteList(id)

        suspend fun undoDelete(deleted: DeletedList) = lists.undoDelete(deleted)

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
