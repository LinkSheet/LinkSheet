package app.linksheet.feature.engine.ui.route

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.appbar.SaneScaffoldTopAppBar
import app.linksheet.compose.appbar.SelectionTopAppBar
import app.linksheet.compose.appbar.rememberSelectionState
import app.linksheet.compose.page.SaneScaffoldSettingsPage
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.navigation.SimpleRuleEditRoute
import app.linksheet.feature.engine.viewmodel.ScenarioViewModel
import fe.android.compose.feedback.FeedbackType
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.text.DefaultContent.Companion.text
import fe.composekit.component.list.column.shape.ClickableShapeListItem
import fe.composekit.component.list.column.shape.ShapeListItemDefaults
import fe.composekit.component.shape.CustomShapeDefaults
import fe.composekit.layout.column.SaneLazyListScope
import fe.composekit.layout.column.SaneListKey
import fe.composekit.layout.column.group
import fe.composekit.route.Route
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import app.linksheet.compose.R as CommonR

@Composable
fun ScenarioScreen(
    id: Long,
    onBackPressed: () -> Unit,
    navigate: (Route) -> Unit,
    viewModel: ScenarioViewModel = koinViewModel(parameters = { parametersOf(id) }),
) {
    val scenario by viewModel.getScenario().collectAsStateWithLifecycle(initialValue = null)
    val rules by viewModel.getRules().collectAsStateWithLifecycle(initialValue = emptyList())
    scenario?.let {
        ScenarioScreenInternal(
            scenario = it,
            rules = rules,
            onBackPressed = onBackPressed,
            onAddRule = { navigate(SimpleRuleEditRoute(id)) },
            onRuleSelected = { ruleId -> navigate(SimpleRuleEditRoute(id, ruleId)) },
            onReorderRules = viewModel::reorderRules,
            onDeleteRules = viewModel::deleteRules,
        )
    }
}

@Composable
private fun ScenarioScreenInternal(
    scenario: Scenario,
    rules: List<ExpressionRule>,
    onBackPressed: () -> Unit,
    onAddRule: () -> Unit,
    onRuleSelected: (Long) -> Unit,
    onReorderRules: (List<ExpressionRule>) -> Unit,
    onDeleteRules: (Set<Long>) -> Unit,
) {
    var localRules by remember { mutableStateOf(rules.sortedBy { it.type.ordinal }) }
    var isDragging by remember { mutableStateOf(false) }
    LaunchedEffect(rules, isDragging) {
        if (!isDragging) {
            localRules = rules.sortedBy { it.type.ordinal }
        }
    }
    val selection = rememberSelectionState(toId = ExpressionRule::id)

    val interaction = LocalHapticFeedbackInteraction.current
    val resources = LocalResources.current
    val lazyListState = rememberLazyListState()

    fun moveRule(fromIndex: Int, toIndex: Int): Boolean {
        if (fromIndex !in localRules.indices || toIndex !in localRules.indices) return false
        if (localRules[fromIndex].type != localRules[toIndex].type) return false
        val updated = localRules.toMutableList().apply {
            add(toIndex, removeAt(fromIndex))
        }
        localRules = updated
        onReorderRules(updated)
        return true
    }

    fun moveRuleById(fromId: Long?, toId: Long?): Boolean {
        if (fromId == null || toId == null) return false
        val fromIndex = localRules.indexOfFirst { it.id == fromId }
        val toIndex = localRules.indexOfFirst { it.id == toId }
        return moveRule(fromIndex, toIndex)
    }

    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromId = (from.key as? SaneListKey.Item)?.key as? Long
        val toId = (to.key as? SaneListKey.Item)?.key as? Long
        if (moveRuleById(fromId, toId)) {
            interaction.perform(FeedbackType.SegmentFrequentTick)
        }
    }

    fun SaneLazyListScope.typeSection(
        @StringRes titleRes: Int,
        ruleType: ExpressionRuleType,
    ) {
        val sectionRules = localRules.filter { it.type == ruleType }
        divider(id = titleRes)
        if (sectionRules.isEmpty()) {
            item(key = ruleType) {
                Text(
                    text = stringResource(R.string.settings_scenario__text_empty_stage),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return
        }
        group(list = sectionRules, key = { it.id }) { rule, padding, shape ->
            ReorderableItem(
                modifier = Modifier.fillMaxWidth(),
                state = reorderableLazyListState,
                key = SaneListKey.Item(rule.id),
            ) {
                val isSelected = rule.id in selection.selectedIds
                val sectionIndex = sectionRules.indexOfFirst { it.id == rule.id }
                RuleListItem(
                    rule = rule,
                    shape = shape,
                    padding = padding,
                    customActions = buildList {
                        if (sectionIndex > 0) {
                            val neighborId = sectionRules[sectionIndex - 1].id
                            add(
                                createAction(resources, CommonR.string.generic__action_move_up) {
                                    moveRuleById(rule.id, neighborId)
                                }
                            )
                        }
                        if (sectionIndex < sectionRules.size - 1) {
                            val neighborId = sectionRules[sectionIndex + 1].id
                            add(
                                createAction(resources, CommonR.string.generic__action_move_down) {
                                    moveRuleById(rule.id, neighborId)
                                }
                            )
                        }
                    },
                    isSelected = isSelected,
                    selectionModeActive = selection.active,
                    onClick = {
                        if (selection.active) {
                            selection.toggleItem(rule)
                        } else {
                            onRuleSelected(rule.id)
                        }
                    },
                    onLongClick = {
                        if (!selection.active) {
                            selection.activateAndSelect(rule)
                        }
                    },
                    onCheckedChange = { checked ->
                        selection.setSelected(rule, checked)
                    },
                    onDragStarted = {
                        isDragging = true
                        interaction.perform(FeedbackType.DragStart)
                    },
                    onDragStopped = {
                        isDragging = false
                        interaction.perform(FeedbackType.GestureEnd)
                    },
                )
            }
        }
    }

    SaneScaffoldSettingsPage(
        appBar = SaneScaffoldTopAppBar.Custom {
            SelectionTopAppBar(
                title = text(scenario.name),
                selection = selection,
                items = localRules,
                onBackPressed = onBackPressed,
                onDelete = onDeleteRules,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()),
                onClick = onAddRule,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = CommonR.string.generic__button_text_add)
                )
            }
        },
        state = lazyListState,
    ) {
        typeSection(
            titleRes = R.string.settings_scenario__title_rule_pre,
            ruleType = ExpressionRuleType.Pre,
        )
        typeSection(
            titleRes = R.string.settings_scenario__title_rule_post,
            ruleType = ExpressionRuleType.Post,
        )
    }
}

@Composable
private fun ReorderableCollectionItemScope.RuleListItem(
    rule: ExpressionRule,
    shape: Shape = CustomShapeDefaults.SingleShape,
    padding: PaddingValues,
    customActions: List<androidx.compose.ui.semantics.CustomAccessibilityAction>,
    isSelected: Boolean,
    selectionModeActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    ClickableShapeListItem(
        modifier = Modifier.semantics { this.customActions = customActions },
        shape = shape,
        padding = padding,
        colors = ShapeListItemDefaults.colors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        onClick = onClick,
        onLongClick = onLongClick,
        headlineContent = text(rule.name),
        trailingContent = {
            if (!selectionModeActive) {
                IconButton(
                    modifier = Modifier.testTag(ScenarioScreenTestTags.RULE_DRAG_HANDLE).draggableHandle(
                        onDragStarted = { _ -> onDragStarted() },
                        onDragStopped = onDragStopped,
                        interactionSource = interactionSource,
                    ),
                    onClick = {},
                ) {
                    Icon(imageVector = Icons.Rounded.DragHandle, contentDescription = null)
                }
            } else {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = onCheckedChange
                )
            }
        }
    )
}

@Preview
@Composable
private fun ScenarioOverviewScreenPreview() {
    PreviewTheme {
        ScenarioScreenInternal(
            scenario = Scenario(id = 1, name = "Default scenario", position = 1, referrerApp = null),
            rules = listOf(
                ExpressionRule(
                    id = 1,
                    bytes = byteArrayOf(),
                    type = ExpressionRuleType.Pre,
                    name = "Example pre rule"
                ),
                ExpressionRule(
                    id = 2,
                    bytes = byteArrayOf(),
                    type = ExpressionRuleType.Post,
                    name = "Example post rule",
                    position = 0,
                ),
            ),
            onBackPressed = {},
            onAddRule = {},
            onRuleSelected = {},
            onReorderRules = {},
            onDeleteRules = {},
        )
    }
}

object ScenarioScreenTestTags {
    const val RULE_DRAG_HANDLE = "scenario_rule_drag_handle_test_tag"
}
