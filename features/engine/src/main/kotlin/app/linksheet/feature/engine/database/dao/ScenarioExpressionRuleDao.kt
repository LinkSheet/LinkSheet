package app.linksheet.feature.engine.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.RewriteQueriesToDropUnusedColumns
import app.linksheet.api.database.BaseDao
import app.linksheet.api.database.UserDataDao
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpressionRule
import kotlinx.coroutines.flow.Flow

@Dao
interface ScenarioExpressionRuleDao : BaseDao<ScenarioExpressionRule>, UserDataDao {
    @Query("SELECT * FROM ${ScenarioExpressionRule.TABLE_NAME}")
    override fun getAll(): Flow<List<ScenarioExpressionRule>>
    @Query("DELETE FROM ${ScenarioExpressionRule.TABLE_NAME}")
    override suspend fun deleteAll()

    @RewriteQueriesToDropUnusedColumns
    @Query("""
        SELECT * 
        FROM ${Scenario.TABLE_NAME} s
            JOIN ${ScenarioExpressionRule.TABLE_NAME} se ON s.id = se.scenarioId
            JOIN ${ExpressionRule.TABLE_NAME} e ON se.expressionRuleId = e.id
        WHERE length(e.bytes) > 0
        ORDER BY s.position ASC, e.type ASC, e.position ASC
    """)
    fun getAllScenarioExpressionRules(): Flow<Map<Scenario, List<ExpressionRule>>>

    @Query("""
        SELECT e.* FROM ${ExpressionRule.TABLE_NAME} e
        JOIN ${ScenarioExpressionRule.TABLE_NAME} se ON se.expressionRuleId = e.id
        WHERE se.scenarioId = :scenarioId ORDER BY e.type ASC, e.position ASC, e.id ASC
    """)
    fun getRules(scenarioId: Long): Flow<List<ExpressionRule>>

    @Query("""
        SELECT COALESCE(MAX(e.position), -1) + 1 FROM ${ExpressionRule.TABLE_NAME} e
        JOIN ${ScenarioExpressionRule.TABLE_NAME} se ON se.expressionRuleId = e.id
        WHERE se.scenarioId = :scenarioId AND e.type = :type
    """)
    suspend fun nextPosition(scenarioId: Long, type: ExpressionRuleType): Int

    @Query("""
        SELECT e.* FROM ${ExpressionRule.TABLE_NAME} e
        JOIN ${ScenarioExpressionRule.TABLE_NAME} se ON se.expressionRuleId = e.id
        WHERE se.scenarioId = :scenarioId AND e.id = :ruleId
    """)
    fun getRule(scenarioId: Long, ruleId: Long): Flow<ExpressionRule?>

//    @RewriteQueriesToDropUnusedColumns
//    @Query(
//        """
//        SELECT *
//        FROM scenario s
//            JOIN ${ScenarioExpressionRule.TABLE_NAME} se ON s.id = se.scenarioId
//            JOIN expression_rule e ON se.expressionRuleId = e.id
//        WHERE s.id = :id
//        ORDER BY position ASC
//    """)
//    fun getScenarioExpressionRules(id: Long): Flow<ScenarioInfo?>
}

data class ScenarioInfo(
    val scenario: Scenario,
    val rules: List<ExpressionRule>
)
