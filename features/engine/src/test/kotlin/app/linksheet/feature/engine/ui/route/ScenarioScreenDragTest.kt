package app.linksheet.feature.engine.ui.route

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.compose.appbar.SelectionTopAppBarTestTags
import app.linksheet.compose.theme.LightColors
import app.linksheet.compose.theme.LocalSuccessColors
import app.linksheet.compose.theme.NewTypography
import app.linksheet.compose.theme.rememberSuccessColors
import app.linksheet.feature.engine.core.EngineDatabaseTestRule
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpressionRule
import app.linksheet.feature.engine.database.repository.ScenarioRepository
import app.linksheet.feature.engine.viewmodel.ScenarioViewModel
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.feedback.PreviewHapticFeedbackInteraction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScenarioScreenDragTest {
    @get:Rule
    val databaseRule = EngineDatabaseTestRule(ApplicationProvider.getApplicationContext())

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `dragging first rule handle down moves rule after second rule`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null)
        )
        listOf("Rule 0", "Rule 1", "Rule 2").forEachIndexed { index, name ->
            val id = database.expressionRuleDao().insertReplace(
                ExpressionRule(bytes = byteArrayOf(1), type = ExpressionRuleType.Post, name = name, position = index)
            )
            database.scenarioExpressionRuleDao().insertReplace(ScenarioExpressionRule(scenarioId, id))
        }

        val repository = ScenarioRepository(
            db = database,
            scenarioDao = database.scenarioDao(),
            expressionRuleDao = database.expressionRuleDao(),
            scenarioExpressionRuleDao = database.scenarioExpressionRuleDao(),
        )
        val viewModel = ScenarioViewModel(context, repository, scenarioId)

        rule.setContent {
            CompositionLocalProvider(
                LocalHapticFeedbackInteraction provides PreviewHapticFeedbackInteraction,
                LocalSuccessColors provides rememberSuccessColors(LightColors.primary, false),
            ) {
                MaterialTheme(colorScheme = LightColors, typography = NewTypography) {
                    ScenarioScreen(
                        id = scenarioId,
                        onBackPressed = {},
                        navigate = {},
                        viewModel = viewModel,
                    )
                }
            }
        }

        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Rule 0").fetchSemanticsNodes().isNotEmpty()
        }
        val handles = rule.onAllNodesWithTag(ScenarioScreenTestTags.RULE_DRAG_HANDLE).fetchSemanticsNodes()
        assertEquals(3, handles.size)

        rule.onAllNodesWithTag(ScenarioScreenTestTags.RULE_DRAG_HANDLE)[0].performTouchInput {
            down(center)
            moveTo(Offset(center.x, center.y + 40f))
            moveTo(Offset(center.x, center.y + 90f))
            moveTo(Offset(center.x, center.y + 140f))
            up()
        }
        rule.waitForIdle()

        val initial = database.scenarioExpressionRuleDao().getRules(scenarioId).first().map { it.name }

        val persisted = withTimeout(5_000) {
            var names = initial
            while (names.first() == "Rule 0") {
                delay(100)
                names = database.scenarioExpressionRuleDao().getRules(scenarioId).first().map { it.name }
            }
            names
        }
        assertEquals(listOf("Rule 1", "Rule 0", "Rule 2"), persisted)
    }

    @Test
    fun `deleting selected rule removes it from scenario`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null)
        )
        listOf("Rule A", "Rule B").forEachIndexed { index, name ->
            val id = database.expressionRuleDao().insertReplace(
                ExpressionRule(bytes = byteArrayOf(1), type = ExpressionRuleType.Post, name = name, position = index)
            )
            database.scenarioExpressionRuleDao().insertReplace(ScenarioExpressionRule(scenarioId, id))
        }

        val repository = ScenarioRepository(
            db = database,
            scenarioDao = database.scenarioDao(),
            expressionRuleDao = database.expressionRuleDao(),
            scenarioExpressionRuleDao = database.scenarioExpressionRuleDao(),
        )
        val viewModel = ScenarioViewModel(context, repository, scenarioId)

        rule.setContent {
            CompositionLocalProvider(
                LocalHapticFeedbackInteraction provides PreviewHapticFeedbackInteraction,
                LocalSuccessColors provides rememberSuccessColors(LightColors.primary, false),
            ) {
                MaterialTheme(colorScheme = LightColors, typography = NewTypography) {
                    ScenarioScreen(
                        id = scenarioId,
                        onBackPressed = {},
                        navigate = {},
                        viewModel = viewModel,
                    )
                }
            }
        }

        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Rule A").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText("Rule A")).performSemanticsAction(SemanticsActions.OnLongClick)
        rule.waitForIdle()
        rule.onNodeWithTag(SelectionTopAppBarTestTags.DELETE).assertIsDisplayed()
        rule.onNodeWithTag(SelectionTopAppBarTestTags.DELETE).performClick()

        val remaining = withTimeout(5_000) {
            var names = database.scenarioExpressionRuleDao().getRules(scenarioId).first().map { it.name }
            while ("Rule A" in names) {
                delay(100)
                names = database.scenarioExpressionRuleDao().getRules(scenarioId).first().map { it.name }
            }
            names
        }
        assertEquals(listOf("Rule B"), remaining)
    }
}
