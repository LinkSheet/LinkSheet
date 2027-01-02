package app.linksheet.feature.engine.ui

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import app.linksheet.compose.extension.listIndexedHelper
import app.linksheet.compose.util.ListState
import fe.composekit.component.list.column.group.SaneLazyListScopeImpl
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ScenarioListIndexedHelperTest {
    @Test
    fun `indices remain stable when items are composed again out of order`() = runTest {
        val items = mutableMapOf<Any, @Composable LazyItemScope.() -> Unit>()
        val lazyListScope = object : LazyListScope {
            override fun item(
                key: Any?,
                contentType: Any?,
                content: @Composable LazyItemScope.() -> Unit,
            ) {
                checkNotNull(key)
                items[key] = content
            }
        }
        val observed = mutableListOf<Pair<Int, String>>()
        SaneLazyListScopeImpl(lazyListScope).listIndexedHelper(
            noItems = 0,
            listState = ListState.Items,
            list = listOf("First", "Second", "Third"),
            listKey = { it },
        ) { index, value, _, _ ->
            SideEffect { observed.add(index to value) }
        }

        val itemScope = object : LazyItemScope {
            override fun Modifier.fillParentMaxSize(fraction: Float): Modifier = this
            override fun Modifier.fillParentMaxWidth(fraction: Float): Modifier = this
            override fun Modifier.fillParentMaxHeight(fraction: Float): Modifier = this
        }
        val recomposer = Recomposer(coroutineContext)
        for (key in listOf("Third", "First", "Third", "Second")) {
            val content = checkNotNull(items[key])
            val applier = object : AbstractApplier<Unit>(Unit) {
                override fun insertTopDown(index: Int, instance: Unit) {}
                override fun insertBottomUp(index: Int, instance: Unit) {}
                override fun remove(index: Int, count: Int) {}
                override fun move(from: Int, to: Int, count: Int) {}
                override fun onClear() {}
            }
            val composition = Composition(applier, recomposer)
            composition.setContent { content(itemScope) }
            composition.dispose()
        }
        recomposer.close()

        assertEquals(listOf(2 to "Third", 0 to "First", 2 to "Third", 1 to "Second"), observed)
    }
}
