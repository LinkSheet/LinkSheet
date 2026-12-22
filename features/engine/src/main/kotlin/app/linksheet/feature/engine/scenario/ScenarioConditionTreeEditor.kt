package app.linksheet.feature.engine.scenario

data class ScenarioConditionMove(
    val sourceId: ScenarioConditionId,
    val targetGroupId: ScenarioConditionId,
    val targetIndex: Int,
)

internal fun canMoveScenarioCondition(
    root: ScenarioCondition?,
    sourcePath: List<Int>,
): Boolean {
    return root?.findMovableCondition(sourcePath) != null
}

internal fun canAcceptScenarioCondition(
    condition: ScenarioCondition,
): Boolean {
    return when (condition) {
        is ScenarioCondition.Group -> true
        is ScenarioCondition.Not -> condition.condition == null
        is ScenarioCondition.Leaf -> false
    }
}

internal fun moveScenarioCondition(
    root: ScenarioCondition?,
    move: ScenarioConditionMove,
): ScenarioCondition? {
    val currentRoot = root ?: return null
    val sourcePath = currentRoot.findPath(move.sourceId) ?: return null
    val targetGroupPath = currentRoot.findPath(move.targetGroupId) ?: return null
    val source = currentRoot.findMovableCondition(sourcePath) ?: return null

    val target = currentRoot.getConditionAtPath(targetGroupPath) ?: return null
    if (!canAcceptScenarioCondition(target)) {
        return null
    }

    val sourceRemoved = currentRoot.removeConditionAtPath(sourcePath)
    val adjustedTargetPath = sourceRemoved.findPath(move.targetGroupId) ?: return null
    val adjustedTarget = sourceRemoved.getConditionAtPath(adjustedTargetPath) ?: return null
    if (!canAcceptScenarioCondition(adjustedTarget)) {
        return null
    }
    if (adjustedTarget is ScenarioCondition.Group) {
        if (move.targetIndex !in 0..adjustedTarget.conditions.size) {
            return null
        }
    } else if (move.targetIndex != 0) {
        return null
    }

    return sourceRemoved.insertConditionAtPath(
        adjustedTargetPath,
        move.targetIndex,
        source,
    )
}

private fun ScenarioCondition.findMovableCondition(
    sourcePath: List<Int>,
): ScenarioCondition.Leaf? {
    if (sourcePath.isEmpty()) {
        return null
    }

    val source = getConditionAtPath(sourcePath) as? ScenarioCondition.Leaf ?: return null
    return when (val parent = getConditionAtPath(sourcePath.dropLast(1))) {
        is ScenarioCondition.Group -> source.takeIf { parent.conditions.size > 1 }
        is ScenarioCondition.Not -> source.takeIf { parent.condition != null }
        else -> null
    }
}

private fun ScenarioCondition.findPath(id: ScenarioConditionId): List<Int>? {
    if (this.id == id) {
        return emptyList()
    }

    return when (this) {
        is ScenarioCondition.Group -> {
            for (index in conditions.indices) {
                val childPath = conditions[index].findPath(id)
                if (childPath != null) {
                    return listOf(index) + childPath
                }
            }
            null
        }

        is ScenarioCondition.Not -> condition?.findPath(id)?.let { listOf(0) + it }
        is ScenarioCondition.Leaf -> null
    }
}

private fun ScenarioCondition.getConditionAtPath(path: List<Int>): ScenarioCondition? {
    var current: ScenarioCondition = this
    for (index in path) {
        current = when (val condition = current) {
            is ScenarioCondition.Group -> condition.conditions.getOrNull(index) ?: return null
            is ScenarioCondition.Not -> {
                if (index != 0) {
                    return null
                }
                condition.condition ?: return null
            }

            is ScenarioCondition.Leaf -> return null
        }
    }
    return current
}

private fun ScenarioCondition.removeConditionAtPath(path: List<Int>): ScenarioCondition {
    require(path.isNotEmpty()) { "A root condition cannot be moved from a group" }

    val index = path.first()
    return when (this) {
        is ScenarioCondition.Group -> {
            check(index in conditions.indices) { "Condition path is outside the group" }
            val updatedConditions = if (path.size == 1) {
                check(conditions.size > 1) { "A logical group must retain a condition" }
                conditions.filterIndexed { childIndex, _ -> childIndex != index }
            } else {
                conditions.mapIndexed { childIndex, child ->
                    if (childIndex == index) {
                        child.removeConditionAtPath(path.drop(1))
                    } else {
                        child
                    }
                }
            }
            withConditions(updatedConditions)
        }

        is ScenarioCondition.Not -> {
            check(index == 0) { "Not conditions have only one child" }
            val child = condition ?: error("Cannot remove a child from an empty Not condition")
            val updatedCondition = if (path.size == 1) {
                null
            } else {
                child.removeConditionAtPath(path.drop(1))
            }
            copy(condition = updatedCondition)
        }

        is ScenarioCondition.Leaf -> error("A leaf condition cannot contain a child")
    }
}

private fun ScenarioCondition.insertConditionAtPath(
    path: List<Int>,
    targetIndex: Int,
    childToInsert: ScenarioCondition,
): ScenarioCondition {
    if (path.isEmpty()) {
        return when (this) {
            is ScenarioCondition.Group -> withConditions(
                updatedConditions = conditions.toMutableList().apply {
                    add(targetIndex, childToInsert)
                },
            )

            is ScenarioCondition.Not -> {
                check(condition == null) { "Not condition already has a child" }
                copy(condition = childToInsert)
            }

            is ScenarioCondition.Leaf -> error("A leaf condition cannot accept children")
        }
    }

    val index = path.first()
    return when (this) {
        is ScenarioCondition.Group -> {
            check(index in conditions.indices) { "Condition path is outside the group" }
            withConditions(
                conditions.mapIndexed { childIndex, child ->
                    if (childIndex == index) {
                        child.insertConditionAtPath(
                            path.drop(1),
                            targetIndex,
                            childToInsert,
                        )
                    } else {
                        child
                    }
                },
            )
        }

        is ScenarioCondition.Not -> {
            check(index == 0) { "Not conditions have only one child" }
            val child = condition ?: error("Condition path points inside an empty Not condition")
            copy(
                condition = child.insertConditionAtPath(
                    path.drop(1),
                    targetIndex,
                    childToInsert,
                ),
            )
        }

        is ScenarioCondition.Leaf -> error("A leaf condition cannot contain children")
    }
}

private fun ScenarioCondition.Group.withConditions(
    updatedConditions: List<ScenarioCondition>,
): ScenarioCondition.Group {
    return when (this) {
        is ScenarioCondition.AllOf -> copy(conditions = updatedConditions)
        is ScenarioCondition.AnyOf -> copy(conditions = updatedConditions)
    }
}

