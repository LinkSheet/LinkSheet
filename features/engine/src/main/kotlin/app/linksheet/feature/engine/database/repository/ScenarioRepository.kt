package app.linksheet.feature.engine.database.repository

import app.linksheet.feature.engine.core.EngineResult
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
import app.linksheet.feature.engine.eval.expression.Expression
import fe.std.result.*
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

    companion object {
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
        val expression = ExpressionRule(bytes = byteArrayOf(), type = ExpressionRuleType.Post, name = name)
        val id = expressionRuleDao.insertReplace(expression)
        expression.id = id
        val scenarioExpression = ScenarioExpression(scenarioId = scenarioId, expressionId = expression.id)
        scenarioExpressionDao.insertReplace(scenarioExpression)
        return id
    }

    suspend fun createRule(
        scenarioId: Long,
        name: String,
        type: ExpressionRuleType,
        expression: Expression<EngineResult?>,
    ): StdResult<Long> {
        val encodeResult = serializer.encodeToByteArray(expression = expression)
        if (encodeResult.isFailure()) {
            return +UpdateExpressionException.EncodeExpression(encodeResult.exception)
        }

        return tryCatch {
            val ruleId = expressionRuleDao.insertReplace(
                ExpressionRule(bytes = encodeResult.value, type = type, name = name.trim())
            )
            scenarioExpressionDao.insertReplace(ScenarioExpression(scenarioId, ruleId))
            ruleId
        }.mapFailure { UpdateExpressionException.WriteExpression(it) }
    }

    fun toString(rule: ExpressionRule): String {
        val bundle = toBundle(rule).getOrNull() ?: return ""
        return ExpressionStringifier.stringify(bundle)
    }

    suspend fun insertExpression(bundle: ExpressionBundle, type: ExpressionRuleType): ExpressionRule? {
        val bytes = serializer.encodeToByteArray(bundle).getOrNull() ?: return null
        val expression = ExpressionRule(bytes = bytes, type = type)
        // TODO: Insert replace drops all ScenarioExpression mappings due to delete + insert, do we really want that?
        val id = expressionRuleDao.insertReplace(expression)
        expression.id = id
        return expression
    }

    suspend fun updateExpression(
        ruleId: Long,
        type: ExpressionRuleType,
        expression: Expression<EngineResult?>,
        name: String? = null,
    ): StdResult<Unit> {
        val existing = expressionRuleDao.getById(ruleId) ?: return +UpdateExpressionException.RuleNotFound(ruleId)
        val encodeResult = serializer.encodeToByteArray(expression = expression)
        if (encodeResult.isFailure()) {
            return +UpdateExpressionException.EncodeExpression(encodeResult.exception)
        }

        val ruleName = name?.trim() ?: existing.name
        val expressionRule = ExpressionRule(id = ruleId, bytes = encodeResult.value, type = type, name = ruleName)
        return tryCatch { expressionRuleDao.update(expressionRule) }
            .mapFailure { UpdateExpressionException.WriteExpression(it) }
    }

    suspend fun insertScenarioExpression(id: Long, expression: ExpressionRule) {
        scenarioExpressionDao.insertReplace(ScenarioExpression(id, expression.id))
    }

    fun toBundle(expression: ExpressionRule): StdResult<ExpressionBundle> {
        return serializer.decodeFromByteArray(expression.bytes)
    }
}

sealed class UpdateExpressionException(cause: Throwable? = null) : Exception(cause) {
    data class RuleNotFound(val ruleId: Long) : UpdateExpressionException()

    class EncodeExpression(cause: Throwable? = null) : UpdateExpressionException(cause)

    class WriteExpression(cause: Throwable? = null) : UpdateExpressionException(cause)
}
