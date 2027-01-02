package app.linksheet.compose.appbar

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable

@Stable
class SelectionState<T, Id : Any>(private val toId: (T) -> Id) {
    val selectedIds = mutableStateSetOf<Id>()
    var active by mutableStateOf(false)
        private set

    fun toggleMode() {
        if (active) {
            clear()
        } else {
            active = true
        }
    }

    fun clear() {
        selectedIds.clear()
        active = false
    }

    fun activateAndSelect(item: T) {
        active = true
        selectedIds.add(toId(item))
    }

    fun toggleItem(item: T) {
        if (!active) return
        val id = toId(item)
        if (id in selectedIds) {
            selectedIds.remove(id)
        } else {
            selectedIds.add(id)
        }
    }

    fun setSelected(item: T, selected: Boolean) {
        if (!active) return
        if (selected) {
            selectedIds.add(toId(item))
        } else {
            selectedIds.remove(toId(item))
        }
    }

    fun selectAll(items: List<T>) {
        if (!active) return
        val ids = items.map(toId)
        if (ids.isNotEmpty() && selectedIds.containsAll(ids)) {
            selectedIds.clear()
        } else {
            selectedIds.addAll(ids)
        }
    }

    companion object {
        private const val SavedSelectedIds = "selected_ids"
        private const val SavedActive = "active"

        @Suppress("UNCHECKED_CAST")
        fun <T, Id : Any> Saver(toId: (T) -> Id): Saver<SelectionState<T, Id>, Any> {
            return mapSaver(
                save = {
                    mapOf(
                        SavedSelectedIds to ArrayList(it.selectedIds),
                        SavedActive to it.active,
                    )
                },
                restore = { saved ->
                    val state = SelectionState(toId)
                    val restoredIds = (saved[SavedSelectedIds] as? List<Id>).orEmpty()
                    state.selectedIds.addAll(restoredIds)
                    state.active = saved[SavedActive] as? Boolean == true
                    state
                },
            )
        }
    }
}

@Composable
fun <T, Id : Any> rememberSelectionState(toId: (T) -> Id): SelectionState<T, Id> {
    val saver = remember(toId) { SelectionState.Saver(toId) }
    return rememberSaveable(saver = saver) {
        SelectionState(toId)
    }
}
