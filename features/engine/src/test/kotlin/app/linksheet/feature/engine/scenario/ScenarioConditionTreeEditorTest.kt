package app.linksheet.feature.engine.scenario

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.Test

class ScenarioConditionTreeEditorTest {
    @Test
    fun `moves a condition into a sibling group`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val existing = ScenarioCondition.UrlPathMatchesPattern(pattern = "watch")
        val target = ScenarioCondition.AnyOf(conditions = listOf(existing))
        val root = ScenarioCondition.AllOf(
            conditions = listOf(source, target),
        )

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = source.id,
                targetGroupId = target.id,
                targetIndex = 1,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(
                conditions = listOf(
                    target.copy(conditions = listOf(existing, source)),
                ),
            ),
        )
    }

    @Test
    fun `finds the target by id after removing a preceding sibling`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val existing = ScenarioCondition.UrlPathMatchesPattern(pattern = "watch")
        val nested = ScenarioCondition.AnyOf(
            conditions = listOf(
                ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts"),
                existing,
            ),
        )
        val root = ScenarioCondition.AllOf(
            conditions = listOf(source, nested),
        )

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = source.id,
                targetGroupId = nested.id,
                targetIndex = 2,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(
                conditions = listOf(
                    nested.copy(
                        conditions = listOf(
                            nested.conditions[0],
                            existing,
                            source,
                        ),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `rejects moving the only condition out of a logical group`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val root = ScenarioCondition.AllOf(
            conditions = listOf(
                ScenarioCondition.AnyOf(
                    conditions = listOf(source),
                ),
                ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
            ),
        )

        assertThat(canMoveScenarioCondition(root, listOf(0, 0))).isFalse()
        assertThat(
            moveScenarioCondition(
                root = root,
                move = ScenarioConditionMove(
                    sourceId = source.id,
                    targetGroupId = root.id,
                    targetIndex = 0,
                ),
            ),
        ).isNull()
    }

    @Test
    fun `moves a condition into an empty Not group`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val target = ScenarioCondition.Not(condition = null)
        val root = ScenarioCondition.AllOf(
            conditions = listOf(
                source,
                ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
                target,
            ),
        )

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = source.id,
                targetGroupId = target.id,
                targetIndex = 0,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(
                conditions = listOf(
                    root.conditions[1],
                    target.copy(condition = source),
                ),
            ),
        )
        assertThat(canAcceptScenarioCondition(ScenarioCondition.Not(condition = null))).isTrue()
    }

    @Test
    fun `moving a condition out of Not leaves it empty`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val sourceGroup = ScenarioCondition.Not(condition = source)
        val existing = ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts")
        val target = ScenarioCondition.AnyOf(conditions = listOf(existing))
        val root = ScenarioCondition.AllOf(
            conditions = listOf(
                sourceGroup,
                ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
                target,
            ),
        )

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = source.id,
                targetGroupId = target.id,
                targetIndex = 1,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(
                conditions = listOf(
                    sourceGroup.copy(condition = null),
                    root.conditions[1],
                    target.copy(conditions = listOf(existing, source)),
                ),
            ),
        )
    }

    @Test
    fun `reorders a condition to the end of its group`() {
        val first = ScenarioCondition.UrlHostEquals(host = "first.example")
        val second = ScenarioCondition.UrlHostEquals(host = "second.example")
        val moved = ScenarioCondition.UrlHostEquals(host = "moved.example")
        val root = ScenarioCondition.AllOf(
            conditions = listOf(moved, first, second),
        )

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = moved.id,
                targetGroupId = root.id,
                targetIndex = 2,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(conditions = listOf(first, second, moved)),
        )
    }

    @Test
    fun `inserts a moved condition in the middle of another group`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val first = ScenarioCondition.UrlPathMatchesPattern(pattern = "first")
        val last = ScenarioCondition.UrlPathMatchesPattern(pattern = "last")
        val target = ScenarioCondition.AnyOf(conditions = listOf(first, last))
        val root = ScenarioCondition.AllOf(
            conditions = listOf(
                source,
                target,
            ),
        )

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = source.id,
                targetGroupId = target.id,
                targetIndex = 1,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(
                conditions = listOf(
                    target.copy(conditions = listOf(first, source, last)),
                ),
            ),
        )
    }

    @Test
    fun `rejects an insertion index outside the target group`() {
        val source = ScenarioCondition.UrlHostEquals(host = "example.com")
        val target = ScenarioCondition.AnyOf(
            conditions = listOf(ScenarioCondition.UrlPathMatchesPattern(pattern = "watch")),
        )
        val root = ScenarioCondition.AllOf(conditions = listOf(source, target))

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = source.id,
                targetGroupId = target.id,
                targetIndex = 2,
            ),
        )

        assertThat(updated).isNull()
    }

    @Test
    fun `generates distinct ids for new conditions and preserves ids when copied`() {
        val condition = ScenarioCondition.UrlHostEquals(host = "example.com")
        val anotherCondition = ScenarioCondition.UrlHostEquals(host = "example.com")

        assertThat(condition.id == anotherCondition.id).isFalse()
        assertThat(condition.copy(host = "other.example").id).isEqualTo(condition.id)
    }

    @Test
    fun `moves the selected duplicate condition by its id`() {
        val first = ScenarioCondition.UrlHostEquals(host = "example.com")
        val moved = ScenarioCondition.UrlHostEquals(host = "example.com")
        val existing = ScenarioCondition.UrlPathMatchesPattern(pattern = "watch")
        val target = ScenarioCondition.AnyOf(conditions = listOf(existing))
        val root = ScenarioCondition.AllOf(conditions = listOf(first, moved, target))

        val updated = moveScenarioCondition(
            root = root,
            move = ScenarioConditionMove(
                sourceId = moved.id,
                targetGroupId = target.id,
                targetIndex = 1,
            ),
        )

        assertThat(updated).isEqualTo(
            root.copy(
                conditions = listOf(
                    first,
                    target.copy(conditions = listOf(existing, moved)),
                ),
            ),
        )
    }
}
