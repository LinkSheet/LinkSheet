package app.linksheet.feature.engine.database.migration

@RenameTable(fromTableName = "scenario_expression", toTableName = "scenario_expression_rule")
@RenameColumn(tableName = "scenario_expression", fromColumnName = "expressionId", toColumnName = "expressionRuleId")
class RenameScenarioExpressionTableSpec : AutoMigrationSpec
