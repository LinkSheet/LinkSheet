package app.linksheet.feature.engine.ui.route.complex

import androidx.compose.animation.animateBounds
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.scenario.*
import app.linksheet.feature.engine.ui.composable.DashedBorderBox

internal fun createScenarioRulePreviewIfBlock(): ScenarioBlockType.If {
    return ScenarioBlockType.If(
        condition = ScenarioCondition.AllOf(
            conditions = listOf(
                ScenarioCondition.UrlHostEquals(host = "www.youtube.com"),
                ScenarioCondition.AnyOf(
                    conditions = listOf(
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts/[^/?#]+"),
                        ScenarioCondition.UrlPathMatchesPattern(
                            pattern = "watch",
                        ),
                    ),
                ),
                ScenarioCondition.Not(
                    condition = ScenarioCondition.UrlMatchesPattern(
                        pattern = ".*[?&]list=.*",
                    ),
                ),
            ),
        ),
        body = listOf(
            ScenarioBlockType.Result(result = "Open URL"),
            ScenarioBlockType.If(
                condition = ScenarioCondition.Not(
                    condition = ScenarioCondition.UrlPathMatchesPattern(
                        pattern = "embed/[^/?#]+",
                    ),
                ),
                body = listOf(ScenarioBlockType.SetState),
            ),
        ),
    )
}

@Composable
internal fun ScenarioRuleIfBlockContent(
    block: ScenarioBlockType.If,
    onConditionChange: (ScenarioCondition?) -> Unit = {},
) {
    var condition by remember(block) { mutableStateOf(block.condition) }
    val dragController = remember { ScenarioConditionDragController() }
    LookaheadScope {
        ScenarioRuleIfBlockWhenContent(
            condition = condition,
            dragController = dragController,
            lookaheadScope = this,
            onMoveCondition = { move ->
                val updatedCondition = moveScenarioCondition(condition, move)
                if (updatedCondition != null) {
                    condition = updatedCondition
                    onConditionChange(updatedCondition)
                }
            },
        )
    }
    ScenarioRuleIfBlockThenContent(body = block.body)
}

@Composable
private fun ScenarioRuleIfBlockWhenContent(
    condition: ScenarioCondition?,
    dragController: ScenarioConditionDragController = remember {
        ScenarioConditionDragController()
    },
    lookaheadScope: LookaheadScope? = null,
    onMoveCondition: (ScenarioConditionMove) -> Unit = {},
) {
    Text(
        text = stringResource(R.string.settings_scenario__title_block_when),
        style = MaterialTheme.typography.labelSmall,
    )
    condition?.let {
        ScenarioConditionTree(
            condition = it,
            parentGroupId = null,
            siblingIndex = 0,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )
    }
    if (!condition.containsGroup()) {
        ScenarioConditionAddButton()
    }
}

@Composable
private fun ScenarioConditionAddButton() {
    ScenarioConditionActionButton(
        icon = Icons.Rounded.Add,
        label = stringResource(R.string.settings_scenario__button_add_condition),
    )
}

@Composable
private fun ScenarioConditionRemoveButton() {
    ScenarioConditionActionButton(
        icon = Icons.Rounded.DeleteOutline,
        label = stringResource(R.string.settings_scenario__button_remove_condition),
    )
}


@Composable
private fun ScenarioConditionActionButton(
    icon: ImageVector,
    label: String,
) {
    Row(
        modifier = Modifier
            .clickable(
                role = Role.Button,
                onClick = {},
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}


@Composable
private fun ScenarioRuleIfBlockThenContent(body: List<ScenarioBlockType>) {
    Text(
        text = stringResource(R.string.settings_scenario__title_block_then),
        style = MaterialTheme.typography.labelSmall,
    )
    if (body.isEmpty()) {
        ToggleButton(
            checked = false,
            onCheckedChange = {},
        ) {
            Text(stringResource(R.string.settings_scenario__button_add_body))
        }
    } else {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.settings_scenario__title_block_body_count,
                        body.size,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                for (childBlock in body) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = childBlock.icon,
                            contentDescription = null,
                        )
                        Column {
                            Text(text = stringResource(childBlock.title))
                            Text(
                                text = stringResource(childBlock.description),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenarioConditionTree(
    condition: ScenarioCondition,
    parentGroupId: ScenarioConditionId?,
    siblingIndex: Int,
    depth: Int = 0,
    canDrag: Boolean = false,
    dragController: ScenarioConditionDragController?,
    lookaheadScope: LookaheadScope? = null,
    onMoveCondition: (ScenarioConditionMove) -> Unit,
) {
    check(depth <= SCENARIO_CONDITION_MAX_DEPTH) {
        "Scenario condition nesting exceeds $SCENARIO_CONDITION_MAX_DEPTH"
    }
    if (dragController != null) {
        DisposableEffect(dragController, condition.id) {
            onDispose { dragController.unregisterCondition(condition.id) }
        }
    }

    when (condition) {
        is ScenarioCondition.Group -> ScenarioConditionGroup(
            condition = condition,
            parentGroupId = parentGroupId,
            siblingIndex = siblingIndex,
            depth = depth,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )

        is ScenarioCondition.Not -> ScenarioConditionNotGroup(
            condition = condition,
            parentGroupId = parentGroupId,
            siblingIndex = siblingIndex,
            depth = depth,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )

        is ScenarioCondition.Leaf -> ScenarioConditionDisplay(
            condition = condition,
            parentGroupId = parentGroupId,
            siblingIndex = siblingIndex,
            canDrag = canDrag,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )
    }
}

@Composable
private fun ScenarioConditionGroup(
    condition: ScenarioCondition.Group,
    parentGroupId: ScenarioConditionId?,
    siblingIndex: Int,
    depth: Int,
    dragController: ScenarioConditionDragController?,
    lookaheadScope: LookaheadScope?,
    onMoveCondition: (ScenarioConditionMove) -> Unit,
) {
    val label = when (condition) {
        is ScenarioCondition.AllOf -> stringResource(R.string.settings_scenario__text_condition_all_of)
        is ScenarioCondition.AnyOf -> stringResource(R.string.settings_scenario__text_condition_any_of)
    }
    ScenarioConditionGroupContent(
        label = label,
        conditions = condition.conditions,
        id = condition.id,
        parentGroupId = parentGroupId,
        siblingIndex = siblingIndex,
        depth = depth,
        dragController = dragController,
        lookaheadScope = lookaheadScope,
        onMoveCondition = onMoveCondition,
    )
}

@Composable
private fun rememberScenarioConditionGroupBorderColor(
    id: ScenarioConditionId?,
    dragController: ScenarioConditionDragController?,
): () -> Color {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    return remember(id, dragController, primaryColor, outlineColor) {
        {
            if (id != null && dragController?.targetGroupId == id) {
                primaryColor
            } else {
                outlineColor
            }
        }
    }
}

@Composable
private fun ScenarioConditionGroupContent(
    label: String,
    conditions: List<ScenarioCondition>,
    depth: Int,
    id: ScenarioConditionId? = null,
    parentGroupId: ScenarioConditionId? = null,
    siblingIndex: Int = 0,
    dragController: ScenarioConditionDragController? = null,
    lookaheadScope: LookaheadScope? = null,
    onMoveCondition: (ScenarioConditionMove) -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val borderColor = rememberScenarioConditionGroupBorderColor(id, dragController)
    if (dragController != null && id != null) {
        DisposableEffect(dragController, id) {
            onDispose { dragController.unregisterGroup(id) }
        }
    }

    val insertionIndex = dragController
        ?.takeIf { id != null && it.targetGroupId == id }
        ?.targetIndex
    val sourceIndex = if (id != null && dragController?.targetGroupId == id) {
        dragController
            .takeIf { it.draggedParentGroupId == id }
            ?.draggedSiblingIndex
    } else {
        null
    }
    val displayIndices = if (sourceIndex != null && insertionIndex != null) {
        conditions.indices
            .filterNot { it == sourceIndex }
            .toMutableList()
            .apply { add(insertionIndex, sourceIndex) }
    } else {
        conditions.indices.toList()
    }

    val itemModifier = if (lookaheadScope == null) {
        Modifier
    } else {
        Modifier.animateBounds(lookaheadScope)
    }

    DashedBorderBox(
        modifier = itemModifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInRoot()
            if (id != null) {
                dragController?.registerGroup(
                    id = id,
                    depth = depth,
                    bounds = bounds,
                    layoutDirection = layoutDirection,
                )
                dragController?.registerCondition(
                    id = id,
                    parentGroupId = parentGroupId,
                    siblingIndex = siblingIndex,
                    bounds = bounds,
                )
            }
        },
        text = AnnotatedString(label),
        surface = MaterialTheme.colorScheme.surface,
        color = borderColor,
        padding = 8.dp,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (conditions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (index in displayIndices) {
                    val childCondition = conditions[index]
                    key(childCondition.id) {
                        ScenarioConditionTree(
                            condition = childCondition,
                            parentGroupId = id,
                            siblingIndex = index,
                            depth = depth + 1,
                            canDrag = childCondition is ScenarioCondition.Leaf && conditions.size > 1,
                            dragController = dragController,
                            lookaheadScope = lookaheadScope,
                            onMoveCondition = onMoveCondition,
                        )
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScenarioConditionAddButton()
            ScenarioConditionRemoveButton()
        }
    }
}

@Composable
private fun ScenarioConditionNotGroup(
    condition: ScenarioCondition.Not,
    parentGroupId: ScenarioConditionId?,
    siblingIndex: Int,
    depth: Int,
    dragController: ScenarioConditionDragController?,
    lookaheadScope: LookaheadScope?,
    onMoveCondition: (ScenarioConditionMove) -> Unit,
) {
    val isDropTarget = canAcceptScenarioCondition(condition)
    val layoutDirection = LocalLayoutDirection.current
    val borderColor = rememberScenarioConditionGroupBorderColor(condition.id, dragController)
    if (dragController != null && isDropTarget) {
        DisposableEffect(dragController, condition.id) {
            onDispose { dragController.unregisterGroup(condition.id) }
        }
    }

    val itemModifier = if (lookaheadScope == null) {
        Modifier
    } else {
        Modifier.animateBounds(lookaheadScope)
    }

    DashedBorderBox(
        modifier = itemModifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInRoot()
            dragController?.registerCondition(
                id = condition.id,
                parentGroupId = parentGroupId,
                siblingIndex = siblingIndex,
                bounds = bounds,
            )
            if (isDropTarget) {
                dragController?.registerGroup(
                    id = condition.id,
                    depth = depth,
                    bounds = bounds,
                    layoutDirection = layoutDirection,
                )
            }
        },
        text = AnnotatedString(stringResource(R.string.settings_scenario__text_condition_not)),
        surface = MaterialTheme.colorScheme.surface,
        color = borderColor,
        padding = 8.dp,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (condition.condition != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ScenarioConditionTree(
                    condition = condition.condition,
                    parentGroupId = condition.id,
                    siblingIndex = 0,
                    depth = depth + 1,
                    canDrag = condition.condition is ScenarioCondition.Leaf,
                    dragController = dragController,
                    lookaheadScope = lookaheadScope,
                    onMoveCondition = onMoveCondition,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (condition.condition == null) {
                ScenarioConditionAddButton()
            }
            ScenarioConditionRemoveButton()
        }
    }
}

private fun ScenarioCondition?.containsGroup(): Boolean {
    return when (this) {
        null -> false
        is ScenarioCondition.Group -> true
        is ScenarioCondition.Not -> condition.containsGroup()
        is ScenarioCondition.Leaf -> false
    }
}

@Composable
private fun ScenarioConditionDisplay(
    condition: ScenarioCondition.Leaf,
    parentGroupId: ScenarioConditionId?,
    siblingIndex: Int,
    canDrag: Boolean,
    dragController: ScenarioConditionDragController?,
    lookaheadScope: LookaheadScope?,
    onMoveCondition: (ScenarioConditionMove) -> Unit,
) {
    when (condition) {
        is ScenarioCondition.UrlMatchesPattern -> ScenarioConditionExpression(
            conditionId = condition.id,
            parentGroupId = parentGroupId,
            siblingIndex = siblingIndex,
            subject = stringResource(R.string.settings_scenario__label_condition_type_url),
            operator = stringResource(R.string.settings_scenario__label_condition_operator_matches_regex),
            value = condition.pattern,
            canDrag = canDrag,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )

        is ScenarioCondition.UrlHostEquals -> ScenarioConditionExpression(
            conditionId = condition.id,
            parentGroupId = parentGroupId,
            siblingIndex = siblingIndex,
            subject = stringResource(R.string.settings_scenario__label_condition_type_url_host),
            operator = stringResource(R.string.settings_scenario__label_condition_operator_equals),
            value = condition.host,
            canDrag = canDrag,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )

        is ScenarioCondition.UrlPathMatchesPattern -> ScenarioConditionExpression(
            conditionId = condition.id,
            parentGroupId = parentGroupId,
            siblingIndex = siblingIndex,
            subject = stringResource(R.string.settings_scenario__label_condition_type_url_path),
            operator = stringResource(R.string.settings_scenario__label_condition_operator_matches_regex),
            value = condition.pattern,
            canDrag = canDrag,
            dragController = dragController,
            lookaheadScope = lookaheadScope,
            onMoveCondition = onMoveCondition,
        )
    }
}

private class ScenarioRuleIfBlockWhenPreviewProvider :
    PreviewParameterProvider<ScenarioCondition> {
    override val values: Sequence<ScenarioCondition> = sequenceOf(
        ScenarioCondition.UrlHostEquals(host = "example.com"),
        ScenarioCondition.UrlPathMatchesPattern(pattern = "docs/[^/?#]+"),
        ScenarioCondition.AnyOf(
            conditions = listOf(
                ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
                ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts/[^/?#]+"),
            ),
        ),
        ScenarioCondition.AllOf(
            conditions = listOf(
                ScenarioCondition.UrlHostEquals(host = "www.youtube.com"),
                ScenarioCondition.AnyOf(
                    conditions = listOf(
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts/[^/?#]+"),
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
                    ),
                ),
                ScenarioCondition.Not(
                    condition = ScenarioCondition.UrlMatchesPattern(
                        pattern = ".*[?&]list=.*",
                    ),
                ),
            ),
        ),
        ScenarioCondition.Not(
            condition = ScenarioCondition.UrlMatchesPattern(
                pattern = ".*[?&]list=.*",
            ),
        ),
        ScenarioCondition.Not(
            condition = null
        )
    )
}

@Preview(name = "Empty condition group", widthDp = 400)
@Composable
private fun ScenarioConditionGroupEmptyPreview() {
    PreviewTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ScenarioConditionGroupContent(
                    label = stringResource(R.string.settings_scenario__text_condition_all_of),
                    conditions = emptyList(),
                    depth = 0,
                )
            }
        }
    }
}

private class ScenarioRuleIfBlockPreviewProvider :
    PreviewParameterProvider<ScenarioBlockType.If> {
    override val values: Sequence<ScenarioBlockType.If> = sequenceOf(
        createScenarioRulePreviewIfBlock(),
        ScenarioBlockType.If(),
    )
}

@Preview(name = "If block: When", widthDp = 400, heightDp = 600)
@Composable
private fun ScenarioRuleIfBlockWhenContentPreview(
    @PreviewParameter(ScenarioRuleIfBlockWhenPreviewProvider::class)
    condition: ScenarioCondition,
) {
    PreviewTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ScenarioRuleIfBlockWhenContent(condition = condition)
            }
        }
    }
}

@Preview(name = "If block: Then", widthDp = 400, heightDp = 900)
@Composable
private fun ScenarioRuleIfBlockThenContentPreview(
    @PreviewParameter(ScenarioRuleIfBlockPreviewProvider::class)
    block: ScenarioBlockType.If,
) {
    PreviewTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ScenarioRuleIfBlockThenContent(body = block.body)
            }
        }
    }
}

@Preview(name = "Interactive condition drag", widthDp = 400, heightDp = 700)
@Composable
private fun ScenarioConditionDragPreview() {
    val block = ScenarioBlockType.If(
        condition = ScenarioCondition.AllOf(
            conditions = listOf(
                ScenarioCondition.UrlHostEquals(host = "www.youtube.com"),
                ScenarioCondition.AnyOf(
                    conditions = listOf(
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts/[^/?#]+"),
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
                    ),
                ),
                ScenarioCondition.Not(
                    condition = ScenarioCondition.UrlMatchesPattern(
                        pattern = ".*[?&]list=.*",
                    ),
                ),
                ScenarioCondition.Not(condition = null),
            ),
        ),
    )

    PreviewTheme {
        Surface(
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Long-press a drag handle and drop into a highlighted group.",
                    style = MaterialTheme.typography.bodySmall,
                )
                ScenarioRuleIfBlockContent(block = block)
            }
        }
    }
}
