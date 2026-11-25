package app.listitnicer.ui.panel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
