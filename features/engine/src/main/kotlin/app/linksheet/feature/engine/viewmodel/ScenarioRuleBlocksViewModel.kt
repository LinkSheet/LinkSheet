package app.linksheet.feature.engine.viewmodel

import androidx.lifecycle.ViewModel
import app.linksheet.feature.engine.scenario.ScenarioCondition
import app.linksheet.feature.engine.ui.route.complex.ScenarioBlockType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ScenarioRuleBlocksViewModel : ViewModel() {
    private val mutableBlocks = MutableStateFlow<List<ScenarioBlockType>>(emptyList())
    val blocks = mutableBlocks.asStateFlow()

    fun addBlock(block: ScenarioBlockType) {
        mutableBlocks.update { it + block }
    }

    fun updateIfCondition(index: Int, condition: ScenarioCondition?) {
        mutableBlocks.update { currentBlocks ->
            check(index in currentBlocks.indices) { "Scenario block index is outside the list" }
            val block = currentBlocks[index]
            check(block is ScenarioBlockType.If) { "Only If blocks have conditions" }
            currentBlocks.toMutableList().apply {
                this[index] = block.copy(condition = condition)
            }
        }
    }
}
