package app.linksheet.feature.engine.ui.route.complex

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import app.linksheet.compose.page.SaneScaffoldSettingsPage
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.scenario.ScenarioCondition
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.list.item.default.DefaultTwoLineIconClickableShapeListItem
import fe.composekit.layout.column.group

sealed interface ScenarioBlockType {
    data class If(
        val condition: ScenarioCondition? = null,
        val body: List<ScenarioBlockType> = emptyList(),
    ) : ScenarioBlockType

    data class Result(
        val result: String? = null,
    ) : ScenarioBlockType

    data object SetState : ScenarioBlockType
}

val ScenarioBlockType.icon: ImageVector
    get() = when (this) {
        is ScenarioBlockType.If -> Icons.AutoMirrored.Rounded.Rule
        is ScenarioBlockType.Result -> Icons.Rounded.CheckCircle
        ScenarioBlockType.SetState -> Icons.Rounded.Tune
    }

@get:StringRes
val ScenarioBlockType.title: Int
    get() = when (this) {
        is ScenarioBlockType.If -> R.string.settings_scenario__title_block_if
        is ScenarioBlockType.Result -> R.string.settings_scenario__title_block_result
        ScenarioBlockType.SetState -> R.string.settings_scenario__title_block_set_state
    }

@get:StringRes
val ScenarioBlockType.description: Int
    get() = when (this) {
        is ScenarioBlockType.If -> R.string.settings_scenario__text_block_if_description
        is ScenarioBlockType.Result -> R.string.settings_scenario__text_block_result_description
        ScenarioBlockType.SetState -> R.string.settings_scenario__text_block_set_state_description
    }

private val scenarioBlockTemplates = listOf(
    ScenarioBlockType.If(),
    ScenarioBlockType.Result(),
    ScenarioBlockType.SetState,
)

@Composable
fun ScenarioRuleBlockPickerScreen(
    onBackPressed: () -> Unit,
    onBlockSelected: (ScenarioBlockType) -> Unit,
) {
    SaneScaffoldSettingsPage(
        headline = stringResource(R.string.settings_scenario__title_add_block),
        onBackPressed = onBackPressed,
        state = rememberLazyListState(),
    ) {
        group(list = scenarioBlockTemplates, key = { it.title }) { block, padding, shape ->
            DefaultTwoLineIconClickableShapeListItem(
                padding = padding,
                shape = shape,
                headlineContent = textContent(block.title),
                supportingContent = textContent(block.description),
                icon = block.icon.iconPainter,
                onClick = { onBlockSelected(block) },
            )
        }
    }
}

@Preview
@Composable
private fun ScenarioRuleBlockPickerScreenPreview() {
    PreviewTheme {
        ScenarioRuleBlockPickerScreen(onBackPressed = {}, onBlockSelected = {})
    }
}
