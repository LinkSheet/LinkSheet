package app.linksheet.feature.engine.scenario

import kotlin.uuid.Uuid

internal const val SCENARIO_CONDITION_MAX_DEPTH = 8

@JvmInline
value class ScenarioConditionId(val value: Uuid) {
    companion object {
        fun generate(): ScenarioConditionId {
            return ScenarioConditionId(Uuid.random())
        }
    }
}

sealed interface ScenarioCondition {
    val id: ScenarioConditionId

    sealed interface Leaf : ScenarioCondition

    sealed interface Group : ScenarioCondition {
        val conditions: List<ScenarioCondition>
    }

    data class AllOf(
        override val conditions: List<ScenarioCondition>,
        override val id: ScenarioConditionId = ScenarioConditionId.generate(),
    ) : Group {
        init {
            require(conditions.isNotEmpty()) { "AllOf needs at least one condition" }
        }
    }

    data class AnyOf(
        override val conditions: List<ScenarioCondition>,
        override val id: ScenarioConditionId = ScenarioConditionId.generate(),
    ) : Group {
        init {
            require(conditions.isNotEmpty()) { "AnyOf needs at least one condition" }
        }
    }

    data class Not(
        val condition: ScenarioCondition?,
        override val id: ScenarioConditionId = ScenarioConditionId.generate(),
    ) : ScenarioCondition

    data class UrlMatchesPattern(
        val pattern: String,
        override val id: ScenarioConditionId = ScenarioConditionId.generate(),
    ) : Leaf

    data class UrlHostEquals(
        val host: String,
        override val id: ScenarioConditionId = ScenarioConditionId.generate(),
    ) : Leaf

    data class UrlPathMatchesPattern(
        val pattern: String,
        override val id: ScenarioConditionId = ScenarioConditionId.generate(),
    ) : Leaf
}
