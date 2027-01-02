package app.linksheet.feature.engine.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.repository.ScenarioRepository
import app.linksheet.feature.engine.eval.BundleSerializer
import fe.std.result.getOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ScenarioViewModel(
    private val context: Application,
    private val scenarioRepository: ScenarioRepository,
    private val id: Long,
) : ViewModel() {
    fun getScenario(): Flow<Scenario> {
        return scenarioRepository.getById(id)
    }

    fun getRules(): Flow<List<ExpressionRule>> {
        return scenarioRepository.getRules(id)
    }

    fun getRule(ruleId: Long): Flow<ExpressionRule?> {
        return scenarioRepository.getRule(id, ruleId)
    }

    fun createRule(name: String) = viewModelScope.async {
        scenarioRepository.createRule(id, name)
    }

    fun reorderRules(rules: List<ExpressionRule>) = viewModelScope.launch(Dispatchers.IO) {
        scenarioRepository.updateRulePositions(rules)
    }

    fun deleteRules(ids: Collection<Long>) {
        val idList = ids.toList()
        viewModelScope.launch(Dispatchers.IO) {
            scenarioRepository.deleteRules(idList)
        }
    }

//    fun getScenarioExpressionRules(): Flow<ScenarioInfo?> {
//        return scenarioRepository.getScenarioExpressionRulesById(id)
//    }

    fun toString(rule: ExpressionRule): String {
        return scenarioRepository.toString(rule)
    }

    fun save(rule: String) = viewModelScope.launch(Dispatchers.IO) {
        val bundle = BundleSerializer.decodeFromHexString(rule).getOrNull() ?: return@launch
        val expression = scenarioRepository.insertExpression(bundle, ExpressionRuleType.Post) ?: return@launch
        scenarioRepository.insertScenarioExpressionRule(id, expression)
    }
}
