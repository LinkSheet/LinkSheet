package app.linksheet.feature.engine.database.repository

import app.linksheet.feature.engine.database.dao.ExpressionRuleDao
import app.linksheet.feature.engine.database.dao.ScenarioDao
import app.linksheet.feature.engine.database.dao.ScenarioExpressionDao
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpression
import app.linksheet.feature.engine.eval.BundleSerializer
import app.linksheet.feature.engine.eval.ExpressionBundle
import app.linksheet.feature.engine.eval.ExpressionStringifier
import kotlinx.coroutines.flow.Flow

class ScenarioRepository internal constructor(
    private val scenarioDao: ScenarioDao,
    private val expressionRuleDao: ExpressionRuleDao,
    private val scenarioExpressionDao: ScenarioExpressionDao,
    private val serializer: BundleSerializer = BundleSerializer.Default
) {
    suspend fun createScenario(name: String): Scenario {
        val count = scenarioDao.getCount()
        val scenario = Scenario(name = name, position = count + 1, referrerApp = null)
        val id = scenarioDao.insertReplace(scenario)
        scenario.id = id
        return scenario
    }

    companion object{
        val DefaultScenario = mapOf<Scenario, List<ExpressionRule>>(
            Scenario(name = "Default", position = 0, referrerApp = null) to emptyList()
        )
    }

    fun getAllScenarioExpressions(): Flow<Map<Scenario, List<ExpressionRule>>> {
        return scenarioExpressionDao.getAllScenarioExpressions()
    }

    fun getAllScenarios(): Flow<List<Scenario>> {
        return scenarioDao.getAllScenarios()
    }

    fun move(from: Scenario, to: Scenario): Boolean {
        scenarioDao.update(from.id, to.position)
        scenarioDao.update(to.id, from.position)
        return true
    }

//    fun getScenarioExpressionsById(id: Long): Flow<ScenarioInfo?> {
//        return scenarioExpressionDao.getScenarioExpressions(id)
//    }

    fun getById(id: Long): Flow<Scenario> {
        return scenarioDao.getById(id)
    }

    fun getRules(scenarioId: Long): Flow<List<ExpressionRule>> {
        return scenarioExpressionDao.getRules(scenarioId)
    }

    fun getRule(scenarioId: Long, ruleId: Long): Flow<ExpressionRule?> {
        return scenarioExpressionDao.getRule(scenarioId, ruleId)
    }

    suspend fun createRule(scenarioId: Long, name: String): Long {
        return scenarioExpressionDao.createRule(scenarioId, name)
    }

    fun toString(rule: ExpressionRule): String {
        val bundle = toBundle(rule)
        return ExpressionStringifier.stringify(bundle)
    }

    suspend fun insertExpression(bundle: ExpressionBundle, type: ExpressionRuleType): ExpressionRule {
        val expression = ExpressionRule(bytes = serializer.encodeToByteArray(bundle), type = type)
        val id = expressionRuleDao.insertReplace(expression)
        expression.id = id
        return expression
    }

    suspend fun insertScenarioExpression(id: Long, expression: ExpressionRule) {
        scenarioExpressionDao.insertReplace(ScenarioExpression(id, expression.id))
    }

    fun toBundle(expression: ExpressionRule): StdResult<ExpressionBundle> {
        return serializer.decodeFromByteArray(expression.bytes)
    }
}
