package app.listitnicer.ui.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.zIndex

/**
 * Drag to reorder for a lazy list whose keys are the rows' ids. The rows for which `movable` is true must be next
 * to each other, and a row can only be dragged among them. The order is reshuffled locally while dragging and
 * committed once on release, as positions among the movable rows. Dragging does not scroll the list, so a move
 * stays within the visible rows.
 */
@Composable
fun <T> rememberDragReorder(
    listState: LazyListState,
    items: List<T>,
    id: (T) -> Long,
    movable: (T) -> Boolean,
    onMove: (from: Int, to: Int) -> Unit,
): DragReorder<T> {
    // The gesture detectors outlive recompositions, so everything that can change is read through a State.
    val currentItems = rememberUpdatedState(items)
    val currentMovable = rememberUpdatedState(movable)
    val currentOnMove = rememberUpdatedState(onMove)
    return remember(listState) { DragReorder(listState, currentItems, id, currentMovable, currentOnMove) }
}

class DragReorder<T> internal constructor(
    private val listState: LazyListState,
    private val items: State<List<T>>,
    private val id: (T) -> Long,
    private val movable: State<(T) -> Boolean>,
    private val onMove: State<(Int, Int) -> Unit>,
) {
    /** A local order, shown only while the stored items are still the ones it was made from. */
    private class Preview<T>(
        val base: List<T>,
        val order: List<T>,
    )

    /** Row geometry captured when a drag starts, so the drop slot never depends on a layout that is catching up. */
    private class Session<T>(
        val id: Long,
        val from: Int,
        val dragged: T,
        /** Movable rows other than the dragged one, in order. */
        val others: List<T>,
        val tops: Map<Any, Int>,
        val sizes: Map<Any, Int>,
        val firstTop: Int,
        /** Centers of [others], with ±infinity for rows scrolled out of view. */
        val otherCenters: List<Float>,
    )

    private var preview by mutableStateOf<Preview<T>?>(null)
    private var session by mutableStateOf<Session<T>?>(null)
    private var slot by mutableIntStateOf(0)
    private var translation by mutableFloatStateOf(0f)
    private var total = 0f

    /** The rows to display, in order. */
    val shown: List<T>
        get() = preview?.takeIf { it.base === items.value }?.order ?: items.value

    /**
     * The touch area of a row's handle. It takes the pointer as soon as it goes down, so the drag starts at once or
     * after a pause, and neither the row's long press, the list's scroll nor a drawer's swipe can claim the gesture.
     */
    fun handle(rowId: Long): Modifier =
        Modifier.pointerInput(rowId) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                start(rowId)
                val released =
                    drag(down.id) { change ->
                        dragBy(change.positionChange().y)
                        change.consume()
                    }
                if (released) finish() else cancel()
            }
        }

    /** The modifier that lifts the row while it is dragged, or null for every other row. */
    fun draggedModifier(rowId: Long): Modifier? =
        if (session?.id == rowId) Modifier.zIndex(1f).graphicsLayer { translationY = translation } else null

    private fun start(rowId: Long) {
        total = 0f
        translation = 0f
        val rows = shown
        val block = rows.filter(movable.value)
        val from = block.indexOfFirst { id(it) == rowId }
        val visible = listState.layoutInfo.visibleItemsInfo.associateBy { it.key }
        val self = visible[rowId]
        if (from < 0 || self == null) return
        val others = block.filter { id(it) != rowId }
        val firstVisible = listState.firstVisibleItemIndex
        val centers =
            others.map { other ->
                val info = visible[id(other)]
                when {
                    info != null -> info.offset + info.size / 2f
                    rows.indexOfFirst { id(it) == id(other) } < firstVisible -> Float.NEGATIVE_INFINITY
                    else -> Float.POSITIVE_INFINITY
                }
            }
        slot = from
        session =
            Session(
                id = rowId,
                from = from,
                dragged = block[from],
                others = others,
                tops = visible.mapValues { it.value.offset },
                sizes = visible.mapValues { it.value.size },
                firstTop = visible[id(block.first())]?.offset ?: self.offset,
                otherCenters = centers,
            )
    }

    private fun dragBy(amount: Float) {
        total += amount
        val drag = session ?: return
        val center = drag.tops.getValue(drag.id) + drag.sizes.getValue(drag.id) / 2f + total
        val target = drag.otherCenters.count { it < center }
        val base = items.value
        val before = base.takeWhile { !movable.value(it) }
        val after = base.drop(before.size).dropWhile(movable.value)
        val block = drag.others.take(target) + drag.dragged + drag.others.drop(target)
        preview = Preview(base, before + block + after)
        slot = target
        val slotTop = drag.firstTop + drag.others.take(target).sumOf { drag.sizes[id(it)] ?: 0 }
        translation = drag.tops.getValue(drag.id) + total - slotTop
    }

    private fun cancel() {
        session = null
        preview = null
    }

    private fun finish() {
        val finished = session
        session = null
        if (finished != null && slot != finished.from) onMove.value(finished.from, slot)
    }
}
