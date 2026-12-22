package app.linksheet.feature.engine.ui.route

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.appbar.SaneAppBarBackButton
import app.linksheet.compose.extension.collectOnIO
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.navigation.ScenarioRuleBlockPickerRoute
import app.linksheet.feature.engine.scenario.ScenarioCondition
import app.linksheet.feature.engine.viewmodel.ScenarioRuleBlocksViewModel
import app.linksheet.feature.engine.viewmodel.ScenarioViewModel
import fe.composekit.component.page.SaneScaffoldSettingsPageInternal
import fe.composekit.layout.column.group
import fe.composekit.route.Route
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import app.linksheet.compose.R as CommonR

@Composable
fun ScenarioRuleRoute(
    scenarioId: Long,
    ruleId: Long,
    onBackPressed: () -> Unit,
    navigate: (Route) -> Unit,
    blocksViewModel: ScenarioRuleBlocksViewModel,
    viewModel: ScenarioViewModel = koinViewModel(parameters = { parametersOf(scenarioId) }),
) {
    val rule by viewModel.getRule(ruleId).collectOnIO(null)
    val blocks by blocksViewModel.blocks.collectAsStateWithLifecycle()
    rule?.let {
        ScenarioRuleRoute(
            name = it.name,
            blocks = blocks,
            onBackPressed = onBackPressed,
            onAddBlock = { navigate(ScenarioRuleBlockPickerRoute) },
            onSave = {},
            onConditionChange = blocksViewModel::updateIfCondition,
        )
    }
}

@Composable
internal fun ScenarioRuleRoute(
    name: String,
    blocks: List<ScenarioBlockType>,
    onBackPressed: () -> Unit,
    onAddBlock: () -> Unit,
    onSave: () -> Unit,
    breadcrumb: String? = null,
    onConditionChange: (Int, ScenarioCondition?) -> Unit = { _, _ -> },
) {
    SaneScaffoldSettingsPageInternal(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    SaneAppBarBackButton(onBackPressed = onBackPressed)
                },
                title = {
                    Column {
                        Text(text = name)
                        if (breadcrumb != null) {
                            Text(
                                text = breadcrumb,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            Column(
                modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (blocks.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                        text = {
                            Text(text = stringResource(CommonR.string.generic__button_text_save))
                        },
                        icon = {
                            Icon(imageVector = Icons.Outlined.Save, contentDescription = null)
                        },
                        onClick = onSave,
                    )
                }
                FloatingActionButton(onClick = onAddBlock) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(CommonR.string.generic__button_text_add),
                    )
                }
            }
        },
    ) {
        if (blocks.isNotEmpty()) {
            divider(id = R.string.settings_scenario__divider_blocks)
            val indexedBlocks = blocks.withIndex().toList()
            group(list = indexedBlocks, key = { it.index }) { [index, block], padding, _ ->
                ScenarioRuleBlockListItem(
                    block = block,
                    padding = padding,
                    onConditionChange = { condition ->
                        onConditionChange(index, condition)
                    },
                )
            }
        }
    }
}

@Composable
internal fun ScenarioRuleBlockListItem(
    block: ScenarioBlockType,
    padding: PaddingValues,
    onConditionChange: (ScenarioCondition?) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding(),
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(block.title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(block.description),
            style = MaterialTheme.typography.bodySmall,
        )
        when (block) {
            is ScenarioBlockType.If -> ScenarioRuleIfBlockContent(
                block = block,
                onConditionChange = onConditionChange,
            )

            is ScenarioBlockType.Result -> ScenarioRuleResultBlockContent(block)
            ScenarioBlockType.SetState -> ScenarioRuleSetStateContent()
        }
    }
}

@Composable
private fun ScenarioRuleResultBlockContent(block: ScenarioBlockType.Result) {
    FilledTonalButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = {},
    ) {
        Text(
            block.result
                ?: stringResource(R.string.settings_scenario__block_select_result),
        )
    }
}

@Composable
private fun ScenarioRuleSetStateContent() {
}
