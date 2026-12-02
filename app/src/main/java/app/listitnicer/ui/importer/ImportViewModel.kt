package app.listitnicer.ui.importer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.listitnicer.data.AppliedMerge
import app.listitnicer.data.ImportRepository
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.data.ListSummary
import app.listitnicer.data.MergeTarget
import app.listitnicer.domain.DecodeResult
import app.listitnicer.domain.Merge
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.ShareLinkError
import app.listitnicer.domain.SharedItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface ImportUiState {
    data object Loading : ImportUiState

    /** The link cannot be read (FR-18). */
    data class Invalid(val error: ShareLinkError) : ImportUiState

    /** [targetId] is null for a new List. The counts describe a Merge into that target (FR-17). */
    data class Ready(
        val lists: List<ListSummary>,
        val targetId: Long?,
        val newCount: Int,
        val alreadyPresent: Int,
        val wontFit: Int,
    ) : ImportUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ImportViewModel
    @Inject
    constructor(
        private val lists: ListRepository,
        private val items: ItemRepository,
        private val imports: ImportRepository,
    ) : ViewModel() {
        /** The target the user picked; a null [listId] is a new List. */
        private data class Choice(val listId: Long?)

        private val link = MutableStateFlow<String?>(null)
        private val choice = MutableStateFlow<Choice?>(null)

        val uiState: StateFlow<ImportUiState> =
            link
                .flatMapLatest { opened ->
                    if (opened == null) {
                        flowOf(ImportUiState.Loading)
                    } else {
                        when (val decoded = ShareLink.decode(opened)) {
                            is DecodeResult.Failure -> flowOf(ImportUiState.Invalid(decoded.error))
                            is DecodeResult.Success -> preview(decoded.items)
                        }
                    }
                }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS, replayExpirationMillis = 0),
                    ImportUiState.Loading,
                )

        /** Shows [shareLink]. Opening the link already shown keeps the chosen target. */
        fun open(shareLink: String) {
            if (link.value != shareLink) {
                choice.value = null
                link.value = shareLink
            }
        }

        fun select(listId: Long?) {
            choice.value = Choice(listId)
        }

        fun close() {
            link.value = null
            choice.value = null
        }

        /** Merges into the target shown; null if nothing was merged, for instance on a second tap. */
        suspend fun merge(newName: String): AppliedMerge? {
            val state = uiState.value as? ImportUiState.Ready ?: return null
            val opened = link.value ?: return null
            val decoded = ShareLink.decode(opened) as? DecodeResult.Success ?: return null
            val target = state.targetId?.let { MergeTarget.Existing(it) } ?: MergeTarget.New(newName)
            // Claimed before the first suspension, so a second tap finds nothing to merge.
            link.value = null
            val applied = imports.merge(target, decoded.items)
            if (applied == null) link.value = opened
            return applied
        }

        suspend fun undo(applied: AppliedMerge) = imports.undo(applied)

        private fun preview(incoming: List<SharedItem>): Flow<ImportUiState> =
            combine(lists.observePanel(), choice) { panel, picked ->
                val all = listOfNotNull(panel.active) + panel.others
                val target =
                    when {
                        picked == null -> panel.active?.id
                        picked.listId == null -> null
                        else -> all.firstOrNull { it.id == picked.listId }?.id ?: panel.active?.id
                    }
                all to target
            }
                .distinctUntilChanged()
                .flatMapLatest { (all, target) ->
                    val current = if (target == null) flowOf(emptyList()) else items.observeItems(target)
                    current.map {
                        val result = Merge.apply(it, incoming) { 0 }
                        ImportUiState.Ready(all, target, result.newCount, result.alreadyPresent, result.wontFit)
                    }
                }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
