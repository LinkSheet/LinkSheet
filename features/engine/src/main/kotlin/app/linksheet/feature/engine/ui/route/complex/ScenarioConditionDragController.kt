package app.linksheet.feature.engine.ui.route.complex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.LayoutDirection
import app.linksheet.feature.engine.scenario.ScenarioConditionId
import app.linksheet.feature.engine.scenario.ScenarioConditionMove
import kotlin.math.abs

class ScenarioConditionDragController {
    var draggedId by mutableStateOf<ScenarioConditionId?>(null)
        private set
    var targetGroupId by mutableStateOf<ScenarioConditionId?>(null)
        private set
    var targetIndex by mutableStateOf<Int?>(null)
        private set
    val draggedParentGroupId: ScenarioConditionId?
        get() = draggedId?.let { conditionLayouts[it]?.parentGroupId }
    val draggedSiblingIndex: Int?
        get() = draggedId?.let { conditionLayouts[it]?.siblingIndex }
    val dragOffset: Offset
        get() {
            val pointerPosition = dragPointerPosition ?: return Offset.Zero
            val sourceId = draggedId ?: return Offset.Zero
            val sourceStart = startPosition ?: return Offset.Zero
            val anchorOffset = dragAnchorOffset ?: return pointerPosition - sourceStart
            val sourceBounds = conditionLayouts[sourceId]?.bounds
                ?: return pointerPosition - sourceStart
            return pointerPosition - anchorOffset - sourceBounds.topLeft
        }

    private val groupLayouts = mutableStateMapOf<ScenarioConditionId, GroupLayout>()
    private val conditionLayouts = mutableStateMapOf<ScenarioConditionId, ConditionLayout>()
    private var startPosition: Offset? = null
    private var dragPointerPosition by mutableStateOf<Offset?>(null)
    private var dragAnchorOffset: Offset? = null

    fun registerGroup(
        id: ScenarioConditionId,
        depth: Int,
        bounds: Rect,
        layoutDirection: LayoutDirection,
    ) {
        groupLayouts[id] = GroupLayout(depth, bounds, layoutDirection)
    }

    fun registerCondition(
        id: ScenarioConditionId,
        parentGroupId: ScenarioConditionId?,
        siblingIndex: Int,
        bounds: Rect,
    ) {
        conditionLayouts[id] = ConditionLayout(parentGroupId, siblingIndex, bounds)
    }

    fun unregisterGroup(id: ScenarioConditionId) {
        groupLayouts.remove(id)
    }

    fun unregisterCondition(id: ScenarioConditionId) {
        conditionLayouts.remove(id)
    }

    fun start(id: ScenarioConditionId, position: Offset?) {
        draggedId = id
        val source = conditionLayouts[id]
        targetGroupId = null
        targetIndex = null
        startPosition = position
        dragPointerPosition = position
        dragAnchorOffset = position?.let { pointerPosition ->
            source?.bounds?.let { bounds -> pointerPosition - bounds.topLeft }
        }
        position?.let(::updateTargetGroup)
    }

    fun update(position: Offset) {
        dragPointerPosition = position
        updateTargetGroup(position)
    }

    private fun updateTargetGroup(position: Offset) {
        var closestGroupId: ScenarioConditionId? = null
        var closestDepth = Int.MIN_VALUE
        var closestLayoutDirection = LayoutDirection.Ltr
        for ([id, layout] in groupLayouts) {
            if (layout.bounds.contains(position) && layout.depth > closestDepth) {
                closestGroupId = id
                closestDepth = layout.depth
                closestLayoutDirection = layout.layoutDirection
            }
        }
        targetGroupId = closestGroupId
        targetIndex = closestGroupId?.let { id ->
            findInsertionIndex(id, position, closestLayoutDirection)
        }
    }

    fun finish(): ScenarioConditionMove? {
        val sourceId = draggedId
        val targetId = targetGroupId
        val insertionIndex = targetIndex
        val hasMoved = startPosition != null && dragPointerPosition != startPosition
        val move = if (sourceId != null && targetId != null && insertionIndex != null && hasMoved) {
            ScenarioConditionMove(
                sourceId = sourceId,
                targetGroupId = targetId,
                targetIndex = insertionIndex,
            )
        } else {
            null
        }
        clear()
        return move
    }

    fun cancel() {
        clear()
    }

    private fun clear() {
        draggedId = null
        targetGroupId = null
        targetIndex = null
        dragPointerPosition = null
        dragAnchorOffset = null
        startPosition = null
    }

    private fun findInsertionIndex(
        groupId: ScenarioConditionId,
        position: Offset,
        layoutDirection: LayoutDirection,
    ): Int {
        val siblingBounds = conditionLayouts.entries
            .filter { entry ->
                entry.value.parentGroupId == groupId && entry.key != draggedId
            }
            .sortedBy { entry -> entry.value.siblingIndex }
            .map { entry -> entry.value.bounds }
        val rows = groupSiblingsByFlowRow(siblingBounds)

        var precedingCount = 0
        for (row in rows) {
            val rowTop = row.first().top
            val rowBottom = row.maxOf { bounds -> bounds.bottom }
            if (position.y < rowTop) {
                return precedingCount
            }
            if (position.y <= rowBottom) {
                return precedingCount + row.count { bounds ->
                    when (layoutDirection) {
                        LayoutDirection.Ltr -> position.x >= bounds.center.x
                        LayoutDirection.Rtl -> position.x <= bounds.center.x
                    }
                }
            }
            precedingCount += row.size
        }
        return precedingCount
    }

    private fun groupSiblingsByFlowRow(siblingBounds: List<Rect>): List<List<Rect>> {
        val rows = mutableListOf<MutableList<Rect>>()
        for (bounds in siblingBounds) {
            val row = rows.lastOrNull()
            if (row != null && abs(bounds.top - row.first().top) <= ROW_ALIGNMENT_TOLERANCE_PX) {
                row.add(bounds)
            } else {
                rows.add(mutableListOf(bounds))
            }
        }
        return rows
    }

    private data class GroupLayout(
        val depth: Int,
        val bounds: Rect,
        val layoutDirection: LayoutDirection,
    )

    private data class ConditionLayout(
        val parentGroupId: ScenarioConditionId?,
        val siblingIndex: Int,
        val bounds: Rect,
    )


    private companion object {
        const val ROW_ALIGNMENT_TOLERANCE_PX = 1f
    }
}
