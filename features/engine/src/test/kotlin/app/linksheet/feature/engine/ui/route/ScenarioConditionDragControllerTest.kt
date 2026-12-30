package app.linksheet.feature.engine.ui.route

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.LayoutDirection
import assertk.assertThat
import assertk.assertions.isEqualTo
import app.linksheet.feature.engine.scenario.ScenarioConditionId
import app.linksheet.feature.engine.scenario.ScenarioConditionMove
import app.linksheet.feature.engine.ui.route.complex.ScenarioConditionDragController
import org.junit.Test

class ScenarioConditionDragControllerTest {
    @Test
    fun `computes insertion slot between siblings in a flow row`() {
        val controller = ScenarioConditionDragController()
        val sourceId = ScenarioConditionId.generate()
        val targetGroupId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = targetGroupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 100f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerCondition(
            id = sourceId,
            parentGroupId = targetGroupId,
            siblingIndex = 0,
            bounds = Rect(10f, 20f, 50f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = targetGroupId,
            siblingIndex = 1,
            bounds = Rect(60f, 20f, 100f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = targetGroupId,
            siblingIndex = 2,
            bounds = Rect(110f, 20f, 150f, 60f),
        )

        controller.start(
            id = sourceId,
            position = Offset(20f, 30f),
        )
        controller.update(position = Offset(90f, 40f))

        assertThat(controller.targetIndex).isEqualTo(1)
        assertThat(controller.finish()).isEqualTo(
            ScenarioConditionMove(
                sourceId = sourceId,
                targetGroupId = targetGroupId,
                targetIndex = 1,
            ),
        )
    }

    @Test
    fun `computes insertion slot in a later flow row`() {
        val controller = ScenarioConditionDragController()
        val targetGroupId = ScenarioConditionId.generate()
        val sourceId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = targetGroupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 140f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerCondition(
            id = sourceId,
            parentGroupId = targetGroupId,
            siblingIndex = 0,
            bounds = Rect(10f, 20f, 50f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = targetGroupId,
            siblingIndex = 1,
            bounds = Rect(60f, 20f, 100f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = targetGroupId,
            siblingIndex = 2,
            bounds = Rect(10f, 70f, 50f, 110f),
        )

        controller.start(
            id = sourceId,
            position = Offset(20f, 30f),
        )
        controller.update(position = Offset(150f, 90f))

        assertThat(controller.targetIndex).isEqualTo(2)
    }

    @Test
    fun `uses the boundary between wrapped rows as an insertion slot`() {
        val controller = ScenarioConditionDragController()
        val targetGroupId = ScenarioConditionId.generate()
        val sourceId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = targetGroupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 140f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerCondition(
            id = sourceId,
            parentGroupId = targetGroupId,
            siblingIndex = 0,
            bounds = Rect(10f, 20f, 50f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = targetGroupId,
            siblingIndex = 1,
            bounds = Rect(60f, 20f, 100f, 60f),
        )

        controller.start(
            id = sourceId,
            position = Offset(20f, 30f),
        )
        controller.update(position = Offset(150f, 65f))

        assertThat(controller.targetIndex).isEqualTo(1)
    }

    @Test
    fun `keeps the dragged expression under the pointer when its layout slot moves`() {
        val controller = ScenarioConditionDragController()
        val parentGroupId = ScenarioConditionId.generate()
        val sourceId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = parentGroupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 100f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerCondition(
            id = sourceId,
            parentGroupId = parentGroupId,
            siblingIndex = 0,
            bounds = Rect(10f, 20f, 50f, 60f),
        )

        controller.start(
            id = sourceId,
            position = Offset(20f, 30f),
        )
        controller.update(position = Offset(80f, 50f))

        assertThat(controller.dragOffset).isEqualTo(Offset(60f, 20f))

        controller.registerCondition(
            id = sourceId,
            parentGroupId = parentGroupId,
            siblingIndex = 0,
            bounds = Rect(70f, 40f, 110f, 80f),
        )

        assertThat(controller.dragOffset).isEqualTo(Offset.Zero)
    }

    @Test
    fun `excludes the dragged condition when calculating same group insertion`() {
        val controller = ScenarioConditionDragController()
        val groupId = ScenarioConditionId.generate()
        val sourceId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = groupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 100f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = groupId,
            siblingIndex = 0,
            bounds = Rect(10f, 20f, 50f, 60f),
        )
        controller.registerCondition(
            id = sourceId,
            parentGroupId = groupId,
            siblingIndex = 1,
            bounds = Rect(60f, 20f, 100f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = groupId,
            siblingIndex = 2,
            bounds = Rect(110f, 20f, 150f, 60f),
        )

        controller.start(sourceId, Offset(70f, 30f))
        controller.update(Offset(90f, 40f))

        assertThat(controller.draggedParentGroupId).isEqualTo(groupId)
        assertThat(controller.draggedSiblingIndex).isEqualTo(1)
        assertThat(controller.targetIndex).isEqualTo(1)
    }

    @Test
    fun `targets the deepest containing group`() {
        val controller = ScenarioConditionDragController()
        val outerGroupId = ScenarioConditionId.generate()
        val nestedGroupId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = outerGroupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 160f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerGroup(
            id = nestedGroupId,
            depth = 1,
            bounds = Rect(20f, 20f, 180f, 140f),
            layoutDirection = LayoutDirection.Ltr,
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = nestedGroupId,
            siblingIndex = 0,
            bounds = Rect(40f, 40f, 80f, 80f),
        )

        controller.start(ScenarioConditionId.generate(), Offset(10f, 10f))
        controller.update(Offset(60f, 60f))

        assertThat(controller.targetGroupId).isEqualTo(nestedGroupId)
    }

    @Test
    fun `computes insertion slot in RTL flow row`() {
        val controller = ScenarioConditionDragController()
        val groupId = ScenarioConditionId.generate()
        val sourceId = ScenarioConditionId.generate()
        controller.registerGroup(
            id = groupId,
            depth = 0,
            bounds = Rect(0f, 0f, 200f, 100f),
            layoutDirection = LayoutDirection.Rtl,
        )
        controller.registerCondition(
            id = sourceId,
            parentGroupId = groupId,
            siblingIndex = 0,
            bounds = Rect(150f, 20f, 190f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = groupId,
            siblingIndex = 1,
            bounds = Rect(100f, 20f, 140f, 60f),
        )
        controller.registerCondition(
            id = ScenarioConditionId.generate(),
            parentGroupId = groupId,
            siblingIndex = 2,
            bounds = Rect(50f, 20f, 90f, 60f),
        )

        controller.start(sourceId, Offset(170f, 30f))
        controller.update(Offset(95f, 40f))

        assertThat(controller.targetIndex).isEqualTo(1)
    }
}
