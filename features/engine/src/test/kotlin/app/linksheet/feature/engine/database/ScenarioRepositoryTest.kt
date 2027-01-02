package app.linksheet.feature.engine.database

import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.feature.engine.core.EngineDatabaseTestRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.repository.ScenarioRepository
import app.linksheet.feature.engine.database.repository.UpdateExpressionException
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import app.linksheet.feature.engine.usecase.SimpleDraftConverterUseCase
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import fe.std.result.ifFailure
import fe.std.result.isSuccess
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class ScenarioRepositoryTest {
    @get:Rule
    val databaseRule = EngineDatabaseTestRule(ApplicationProvider.getApplicationContext())

    @Test
    fun `updateExpression returns root failure subtype when rule does not exist`() = runTest {
        val repository = createRepository()
        val expression = sampleExpression()

        val result = repository.updateExpression(
            ruleId = 999L,
            type = ExpressionRuleType.Pre,
            expression = expression,
        )

        assertThat(result.isSuccess()).isEqualTo(false)
        val failure = result.ifFailure()?.exception ?: error("Expected failure")
        assertThat(failure).isInstanceOf(UpdateExpressionException::class)
        assertThat(failure).isInstanceOf(UpdateExpressionException.RuleNotFound::class)
    }

    @Test
    fun `updateExpression returns success when row is updated`() = runTest {
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null)
        )
        val repository = createRepository()
        val ruleId = repository.createRule(scenarioId, "Rule")

        val result = repository.updateExpression(
            ruleId = ruleId,
            type = ExpressionRuleType.Pre,
            expression = sampleExpression(),
        )

        assertThat(result.isSuccess()).isEqualTo(true)
        val saved = database.expressionRuleDao().getById(ruleId)
        assertThat(saved?.type).isEqualTo(ExpressionRuleType.Pre)
        assertThat(saved?.name).isEqualTo("Rule")
    }

    @Test
    fun `updateRulePositions persists reordered rules for scenario`() = runTest {
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null)
        )
        val repository = createRepository()
        val firstId = repository.createRule(scenarioId, "First")
        val secondId = repository.createRule(scenarioId, "Second")
        val thirdId = repository.createRule(scenarioId, "Third")

        val initial = database.scenarioExpressionRuleDao().getRules(scenarioId).first()
        repository.updateRulePositions(listOf(initial[2], initial[0], initial[1]))

        val reordered = database.scenarioExpressionRuleDao().getRules(scenarioId).first()
        assertThat(reordered.map { it.id }).isEqualTo(listOf(thirdId, firstId, secondId))

        repository.updateExpression(
            ruleId = secondId,
            type = ExpressionRuleType.Pre,
            expression = sampleExpression(),
        )
        val afterEdit = database.scenarioExpressionRuleDao().getRules(scenarioId).first()
        assertThat(afterEdit.map { it.id }).isEqualTo(listOf(secondId, thirdId, firstId))
    }

    @Test
    fun `deleteRules removes rules and scenario mappings`() = runTest {
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null)
        )
        val repository = createRepository()
        val firstId = repository.createRule(scenarioId, "First")
        val secondId = repository.createRule(scenarioId, "Second")

        repository.deleteRules(listOf(firstId))

        val remaining = database.scenarioExpressionRuleDao().getRules(scenarioId).first()
        assertThat(remaining.map { it.id }).isEqualTo(listOf(secondId))
        assertThat(database.expressionRuleDao().getById(firstId)).isEqualTo(null)
    }

    @Test
    fun `updateRulePositions assigns positions within each rule type`() = runTest {
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null)
        )
        val repository = createRepository()
        suspend fun insertRule(name: String, type: ExpressionRuleType): Long {
            val id = database.expressionRuleDao().insertReplace(
                app.linksheet.feature.engine.database.entity.ExpressionRule(
                    bytes = byteArrayOf(1),
                    type = type,
                    name = name,
                    position = 0,
                )
            )
            database.scenarioExpressionRuleDao().insertReplace(
                app.linksheet.feature.engine.database.entity.ScenarioExpressionRule(scenarioId, id)
            )
            return id
        }
        val p1 = insertRule("P1", ExpressionRuleType.Pre)
        val p2 = insertRule("P2", ExpressionRuleType.Pre)
        val post1 = insertRule("Post1", ExpressionRuleType.Post)
        val post2 = insertRule("Post2", ExpressionRuleType.Post)

        val ordered = database.scenarioExpressionRuleDao().getRules(scenarioId).first()
        assertThat(ordered.map { it.id }).isEqualTo(listOf(p1, p2, post1, post2))

        val reorderedList = listOf(ordered[1], ordered[0], ordered[3], ordered[2])
        repository.updateRulePositions(reorderedList)

        val result = database.scenarioExpressionRuleDao().getRules(scenarioId).first()
        assertThat(result.map { it.id }).isEqualTo(listOf(p2, p1, post2, post1))
        assertThat(result.map { it.position }).isEqualTo(listOf(0, 1, 0, 1))
    }

    private fun createRepository(): ScenarioRepository {
        val db = databaseRule.database
        return ScenarioRepository(
            db = db,
            scenarioDao = db.scenarioDao(),
            expressionRuleDao = db.expressionRuleDao(),
            scenarioExpressionRuleDao = db.scenarioExpressionRuleDao(),
        )
    }

    private fun sampleExpression() = SimpleDraftConverterUseCase().convertToExpression(
        SimpleRuleDraft(
            type = ExpressionRuleType.Pre,
            regex = "https://example\\.com/.*",
            action = SimpleRuleAction.ForwardOtherProfile,
        )
    ) ?: error("Expected convertible draft")
}
