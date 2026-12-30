package app.linksheet.feature.engine.ui.route.complex

import androidx.compose.animation.animateBounds
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.scenario.ScenarioConditionId
import app.linksheet.feature.engine.scenario.ScenarioConditionMove
import app.linksheet.compose.R as ComposeR


@Composable
fun ScenarioConditionExpression(
    conditionId: ScenarioConditionId,
    parentGroupId: ScenarioConditionId?,
    siblingIndex: Int,
    subject: String,
    operator: String,
    value: String,
    canDrag: Boolean,
    dragController: ScenarioConditionDragController?,
    lookaheadScope: LookaheadScope?,
    onMoveCondition: (ScenarioConditionMove) -> Unit,
) {
    Surface(
        modifier = Modifier
            .then(
                if (lookaheadScope == null) {
                    Modifier
                } else {
                    Modifier.animateBounds(lookaheadScope)
                },
            )
            .onGloballyPositioned { coordinates ->
                dragController?.registerCondition(
                    id = conditionId,
                    parentGroupId = parentGroupId,
                    siblingIndex = siblingIndex,
                    bounds = coordinates.boundsInRoot(),
                )
            }
            .offset {
                val dragOffset = dragController
                    ?.takeIf { it.draggedId == conditionId }
                    ?.dragOffset
                if (dragOffset != null) {
                    IntOffset(dragOffset.x.fastRoundToInt(), dragOffset.y.fastRoundToInt())
                } else {
                    IntOffset(0, 0)
                }
            },
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (canDrag && dragController != null) {
                ScenarioConditionDragHandle(
                    conditionId = conditionId,
                    dragController = dragController,
                    onMoveCondition = onMoveCondition,
                )
            }
            Text(
                text = subject,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = operator,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = MaterialTheme.shapes.extraSmall,
            ) {
                Text(
                    text = value,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
            ScenarioConditionExpressionRemoveButton()
        }
    }
}

@Composable
private fun ScenarioConditionDragHandle(
    conditionId: ScenarioConditionId,
    dragController: ScenarioConditionDragController,
    onMoveCondition: (ScenarioConditionMove) -> Unit,
) {
    var layoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnMoveCondition = rememberUpdatedState(onMoveCondition)

    Box(
        modifier = Modifier
            .size(24.dp)
            .semantics { role = Role.Button }
            .onGloballyPositioned { layoutCoordinates = it }
            .pointerInput(conditionId, dragController) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { pointerPosition ->
                        dragController.start(
                            id = conditionId,
                            position = layoutCoordinates?.localToRoot(pointerPosition),
                        )
                    },
                    onDrag = { change, _ ->
                        layoutCoordinates?.let { coordinates ->
                            dragController.update(coordinates.localToRoot(change.position))
                        }
                        change.consume()
                    },
                    onDragEnd = {
                        dragController.finish()?.let(currentOnMoveCondition.value)
                    },
                    onDragCancel = dragController::cancel,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = stringResource(R.string.settings_scenario__text_drag_condition),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScenarioConditionExpressionRemoveButton() {
    Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = stringResource(ComposeR.string.generic__button_text_delete),
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClick = {},
            )
            .padding(4.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
