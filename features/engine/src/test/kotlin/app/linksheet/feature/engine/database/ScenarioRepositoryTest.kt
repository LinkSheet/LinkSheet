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

    private fun createRepository(): ScenarioRepository {
        val db = databaseRule.database
        return ScenarioRepository(
            scenarioDao = db.scenarioDao(),
            expressionRuleDao = db.expressionRuleDao(),
            scenarioExpressionDao = db.scenarioExpressionDao(),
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
