package app.linksheet.compose.appbar

import assertk.assertThat
import assertk.assertions.containsOnly
import assertk.assertions.hasSize
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test

class SelectionStateTest {
    private data class Item(val id: Long)

    private fun createState() = SelectionState<Item, Long>(toId = { it.id })

    @Test
    fun `activateAndSelect enters selection mode and tracks ids`() {
        val state = createState()
        val item = Item(10L)
        state.activateAndSelect(item)
        assertThat(state.active).isTrue()
        assertThat(state.selectedIds).containsOnly(10L)

        state.toggleItem(item)
        assertThat(state.active).isTrue()
        assertThat(state.selectedIds).hasSize(0)
        state.clear()
        assertThat(state.active).isFalse()
    }

    @Test
    fun `setSelected and toggleItem only apply in selection mode`() {
        val state = createState()
        val item = Item(1L)
        state.setSelected(item, true)
        assertThat(state.selectedIds).hasSize(0)

        state.toggleMode()
        state.setSelected(item, true)
        assertThat(state.selectedIds).containsOnly(1L)
        state.setSelected(item, false)
        assertThat(state.selectedIds).hasSize(0)
    }

    @Test
    fun `selectAll toggles against current items and ignores stale counts`() {
        val state = createState()
        val first = listOf(Item(1L), Item(2L))
        state.toggleMode()
        state.selectAll(first)
        assertThat(state.selectedIds).containsOnly(1L, 2L)

        val second = listOf(Item(1L), Item(2L), Item(3L))
        state.selectAll(second)
        assertThat(state.selectedIds).containsOnly(1L, 2L, 3L)

        state.selectAll(second)
        assertThat(state.selectedIds).hasSize(0)
    }
}
