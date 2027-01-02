package app.linksheet.feature.engine.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey

@Entity(
    tableName = ScenarioExpressionRule.TABLE_NAME,
    primaryKeys = [ScenarioExpressionRule.COLUMN_SCENARIO_ID, ScenarioExpressionRule.COLUMN_EXPRESSION_RULE_ID],
    foreignKeys = [
        ForeignKey(
            entity = Scenario::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf(ScenarioExpressionRule.COLUMN_SCENARIO_ID),
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExpressionRule::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf(ScenarioExpressionRule.COLUMN_EXPRESSION_RULE_ID),
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ScenarioExpressionRule(
    @ColumnInfo(name = COLUMN_SCENARIO_ID, index = true) val scenarioId: Long,
    @ColumnInfo(name = COLUMN_EXPRESSION_RULE_ID, index = true) val expressionRuleId: Long,
) {
    companion object {
        const val TABLE_NAME = "scenario_expression_rule"
        const val COLUMN_SCENARIO_ID = "scenarioId"
        const val COLUMN_EXPRESSION_RULE_ID = "expressionRuleId"
    }
}
