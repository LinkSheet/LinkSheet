package app.linksheet.feature.engine.scenario

import android.os.Parcelable
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import kotlinx.parcelize.Parcelize

sealed interface SimpleRuleAction : Parcelable {
    @Parcelize
    data class Intent(val targetApp: String) : SimpleRuleAction {
        init {
            require(targetApp.isNotEmpty()) { "targetApp must not be an empty String" }
        }
    }

    @Parcelize
    data object ForwardOtherProfile : SimpleRuleAction
}

@Parcelize
data class SimpleRuleDraft(
    val type: ExpressionRuleType,
    val regex: String?,
    val sourceApps: Set<String> = emptySet(),
    val action: SimpleRuleAction?,
) : Parcelable {
    init {
        require(regex != null || sourceApps.isNotEmpty()) { "regex must not be null or sourceApps must not be empty (regex=$regex, sourceApps=$sourceApps)" }
    }
}
