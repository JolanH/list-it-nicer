package app.listitnicer.ui.item

import androidx.lifecycle.ViewModel
import app.listitnicer.data.ItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ItemFormViewModel
    @Inject
    constructor(private val items: ItemRepository) : ViewModel() {
        suspend fun add(
            listId: Long,
            text: String,
            comment: String?,
        ): ItemFeedback = items.add(listId, text, comment).toFeedback()

        suspend fun edit(
            listId: Long,
            id: Long,
            text: String,
            comment: String?,
        ): ItemFeedback = items.edit(listId, id, text, comment).toFeedback()
    }
