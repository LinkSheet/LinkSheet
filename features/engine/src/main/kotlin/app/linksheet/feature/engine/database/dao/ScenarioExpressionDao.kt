package app.linksheet.feature.engine.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.RewriteQueriesToDropUnusedColumns
import androidx.room3.Insert
import androidx.room3.Transaction
import app.linksheet.api.database.BaseDao
import app.linksheet.api.database.UserDataDao
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpression
import kotlinx.coroutines.flow.Flow

@Dao
interface ScenarioExpressionDao : BaseDao<ScenarioExpression>, UserDataDao {
    @Query("SELECT * FROM ${ScenarioExpression.TABLE_NAME}")
    override fun getAll(): Flow<List<ScenarioExpression>>
    @Query("DELETE FROM ${ScenarioExpression.TABLE_NAME}")
    override suspend fun deleteAll()
    // Empty rules are drafts and do not contain a decodable expression yet.
    @RewriteQueriesToDropUnusedColumns
    @Query("""
        SELECT * 
        FROM ${Scenario.TABLE_NAME} s
            JOIN ${ScenarioExpression.TABLE_NAME} se ON s.id = se.scenarioId
            JOIN ${ExpressionRule.TABLE_NAME} e ON se.expressionId = e.id
        WHERE length(e.bytes) > 0
        ORDER BY position ASC
    """)
    fun getAllScenarioExpressions(): Flow<Map<Scenario, List<ExpressionRule>>>

    @Query("""
        SELECT e.* FROM ${ExpressionRule.TABLE_NAME} e
        JOIN ${ScenarioExpression.TABLE_NAME} se ON se.expressionId = e.id
        WHERE se.scenarioId = :scenarioId ORDER BY e.id ASC
    """)
    fun getRules(scenarioId: Long): Flow<List<ExpressionRule>>

    @Query("""
        SELECT e.* FROM ${ExpressionRule.TABLE_NAME} e
        JOIN ${ScenarioExpression.TABLE_NAME} se ON se.expressionId = e.id
        WHERE se.scenarioId = :scenarioId AND e.id = :ruleId
    """)
    fun getRule(scenarioId: Long, ruleId: Long): Flow<ExpressionRule?>

    @Insert
    suspend fun insertRule(rule: ExpressionRule): Long

    @Transaction
    suspend fun createRule(scenarioId: Long, name: String): Long {
        require(name.isNotBlank()) { "Rule name must not be blank" }
        val rule = ExpressionRule(bytes = byteArrayOf(), type = ExpressionRuleType.Post, name = name.trim())
        val ruleId = insertRule(rule)
        insertReplace(ScenarioExpression(scenarioId, ruleId))
        return ruleId
    }

//    @RewriteQueriesToDropUnusedColumns
//    @Query(
//        """
//        SELECT *
//        FROM scenario s
//            JOIN ${ScenarioExpression.TABLE_NAME} se ON s.id = se.scenarioId
//            JOIN expression_rule e ON se.expressionId = e.id
//        WHERE s.id = :id
//        ORDER BY position ASC
//    """)
//    fun getScenarioExpressions(id: Long): Flow<ScenarioInfo?>
}

data class ScenarioInfo(
    val scenario: Scenario,
    val rules: List<ExpressionRule>
)
