package app.linksheet.feature.engine.database.repository

import androidx.room3.withWriteTransaction
import app.linksheet.feature.engine.core.EngineResult
import app.linksheet.feature.engine.database.EngineDatabase
import app.linksheet.feature.engine.database.dao.ExpressionRuleDao
import app.linksheet.feature.engine.database.dao.ScenarioDao
import app.linksheet.feature.engine.database.dao.ScenarioExpressionRuleDao
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpressionRule
import app.linksheet.feature.engine.eval.BundleSerializer
import app.linksheet.feature.engine.eval.ExpressionBundle
import app.linksheet.feature.engine.eval.ExpressionStringifier
import app.linksheet.feature.engine.eval.expression.Expression
import fe.std.result.*
import kotlinx.coroutines.flow.Flow

class ScenarioRepository internal constructor(
    private val db: EngineDatabase,
    private val scenarioDao: ScenarioDao,
    private val expressionRuleDao: ExpressionRuleDao,
    private val scenarioExpressionRuleDao: ScenarioExpressionRuleDao,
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

    fun getAllScenarioExpressionRules(): Flow<Map<Scenario, List<ExpressionRule>>> {
        return scenarioExpressionRuleDao.getAllScenarioExpressionRules()
    }

    fun getAllScenarios(): Flow<List<Scenario>> {
        return scenarioDao.getAllScenarios()
    }

    fun move(from: Scenario, to: Scenario): Boolean {
        scenarioDao.update(from.id, to.position)
        scenarioDao.update(to.id, from.position)
        return true
    }

//    fun getScenarioExpressionRulesById(id: Long): Flow<ScenarioInfo?> {
//        return scenarioExpressionRuleDao.getScenarioExpressionRules(id)
//    }

    fun getById(id: Long): Flow<Scenario> {
        return scenarioDao.getById(id)
    }

    fun getRules(scenarioId: Long): Flow<List<ExpressionRule>> {
        return scenarioExpressionRuleDao.getRules(scenarioId)
    }

    suspend fun updateRulePositions(rules: List<ExpressionRule>) {
        val nextIndexByType = mutableMapOf<ExpressionRuleType, Int>()
        val changes = mutableMapOf<Long, Int>()
        for (rule in rules) {
            val index = nextIndexByType[rule.type] ?: 0
            if (rule.position != index) {
                changes[rule.id] = index
            }
            nextIndexByType[rule.type] = index + 1
        }
        if (changes.isNotEmpty()) {
            expressionRuleDao.updatePositions(changes)
        }
    }

    suspend fun deleteRules(ids: Collection<Long>) {
        if (ids.isNotEmpty()) {
            expressionRuleDao.deleteByIds(ids)
        }
    }

    fun getRule(scenarioId: Long, ruleId: Long): Flow<ExpressionRule?> {
        return scenarioExpressionRuleDao.getRule(scenarioId, ruleId)
    }

    suspend fun createRule(scenarioId: Long, name: String): Long {
        return db.withWriteTransaction {
            val position = scenarioExpressionRuleDao.nextPosition(scenarioId, ExpressionRuleType.Post)
            val expression = ExpressionRule(bytes = byteArrayOf(), type = ExpressionRuleType.Post, name = name, position = position)
            val id = expressionRuleDao.insertReplace(expression)
            expression.id = id
            val scenarioExpressionRule = ScenarioExpressionRule(scenarioId = scenarioId, expressionRuleId = expression.id)
            scenarioExpressionRuleDao.insertReplace(scenarioExpressionRule)
            id
        }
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
            db.withWriteTransaction {
                val position = scenarioExpressionRuleDao.nextPosition(scenarioId, type)
                val ruleId = expressionRuleDao.insertReplace(
                    ExpressionRule(bytes = encodeResult.value, type = type, name = name.trim(), position = position)
                )
                scenarioExpressionRuleDao.insertReplace(ScenarioExpressionRule(scenarioId, ruleId))
                ruleId
            }
        }.mapFailure { UpdateExpressionException.WriteExpression(it) }
    }

    fun toString(rule: ExpressionRule): String {
        val bundle = toBundle(rule).getOrNull() ?: return ""
        return ExpressionStringifier.stringify(bundle)
    }

    suspend fun insertExpression(bundle: ExpressionBundle, type: ExpressionRuleType): ExpressionRule? {
        val bytes = serializer.encodeToByteArray(bundle).getOrNull() ?: return null
        val expression = ExpressionRule(bytes = bytes, type = type)
        // TODO: Insert replace drops all ScenarioExpressionRule mappings due to delete + insert, do we really want that?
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
        val expressionRule = ExpressionRule(
            id = ruleId,
            bytes = encodeResult.value,
            type = type,
            name = ruleName,
            position = existing.position,
        )
        return tryCatch { expressionRuleDao.update(expressionRule) }
            .mapFailure { UpdateExpressionException.WriteExpression(it) }
    }

    suspend fun insertScenarioExpressionRule(id: Long, expression: ExpressionRule) {
        scenarioExpressionRuleDao.insertReplace(ScenarioExpressionRule(id, expression.id))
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
