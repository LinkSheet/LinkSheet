package app.linksheet.feature.engine.database.migration

import androidx.room3.RenameColumn
import androidx.room3.RenameTable
import androidx.room3.migration.AutoMigrationSpec

@RenameTable(fromTableName = "scenario_expression", toTableName = "scenario_expression_rule")
@RenameColumn(tableName = "scenario_expression", fromColumnName = "expressionId", toColumnName = "expressionRuleId")
class RenameScenarioExpressionTableSpec : AutoMigrationSpec
