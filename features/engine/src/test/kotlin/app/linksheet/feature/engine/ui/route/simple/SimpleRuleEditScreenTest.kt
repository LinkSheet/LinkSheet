package app.linksheet.feature.engine.ui.route.simple

import android.content.Context
import android.os.Build
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.compose.theme.LightColors
import app.linksheet.compose.theme.LocalSuccessColors
import app.linksheet.compose.theme.NewTypography
import app.linksheet.compose.theme.rememberSuccessColors
import app.linksheet.feature.app.core.*
import app.linksheet.feature.app.core.domain.VerificationBrowserState
import app.linksheet.feature.app.fake.PackageInfoFakes
import app.linksheet.feature.app.usecase.AllAppsUseCase
import app.linksheet.feature.app.util.PackageInfoFake
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.core.EngineDatabaseTestRule
import app.linksheet.feature.engine.database.dao.ExpressionRuleDao
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpressionRule
import app.linksheet.feature.engine.database.repository.ScenarioRepository
import app.linksheet.feature.engine.eval.BundleSerializer
import app.linksheet.feature.engine.eval.KnownTokens
import app.linksheet.feature.engine.eval.expression.ForwardOtherProfileResultExpression
import app.linksheet.feature.engine.navigation.ScenarioNavSubGraph
import app.linksheet.feature.engine.navigation.SimpleRuleEditRoute
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import app.linksheet.feature.engine.usecase.SimpleDraftConverterUseCase
import app.linksheet.feature.engine.viewmodel.SimpleRuleViewModel
import assertk.assertThat
import assertk.assertions.isEqualTo
import coil3.ImageLoader
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.feedback.PreviewHapticFeedbackInteraction
import fe.std.result.unwrap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast
import app.linksheet.compose.R as CommonR

@Serializable
internal data object TestRootRoute

private const val TEST_ROOT_TAG = "simple_rule_test_root"

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
internal class SimpleRuleEditScreenTest : KoinTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private var backPressedDispatcher: OnBackPressedDispatcher? = null

    @get:Rule(order = 0)
    val databaseRule = EngineDatabaseTestRule(context)

    @get:Rule(order = 1)
    val koinTestRule = KoinTestRule.create {
        modules(
            module {
                single<ImageLoader> { ImageLoader.Builder(context).build() }
                factory {
                    ScenarioRepository(
                        db = databaseRule.database,
                        scenarioDao = databaseRule.database.scenarioDao(),
                        expressionRuleDao = databaseRule.database.expressionRuleDao(),
                        scenarioExpressionRuleDao = databaseRule.database.scenarioExpressionRuleDao(),
                    )
                }
                factory { SimpleDraftConverterUseCase() }
                factory { createAllAppsUseCase(emptyList()) }
                viewModel { [scenarioId: Long, ruleId: Long?] ->
                    SimpleRuleViewModel(
                        scenarioRepository = get(),
                        scenarioId = scenarioId,
                        ruleId = ruleId,
                        allAppsUseCase = get(),
                        draftConverter = get(),
                    )
                }
            }
        )
    }

    @get:Rule(order = 2)
    val rule = createComposeRule()

    private val converterUseCase by inject<SimpleDraftConverterUseCase>()

    @Test
    fun `creating rule persists edits made through both pickers`() = runTest {
        val scenarioId = createScenario()
        setupContent(
            scenarioId = scenarioId,
            apps = listOf(
                PackageInfoFakes.Youtube,
                PackageInfoFakes.NewPipe,
                PackageInfoFakes.ChromeBrowser,
            ),
        )

        rule.waitForText(getString(R.string.settings_scenario__title_new_rule))
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SAVE).assertDoesNotExist()
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.NAME_INPUT).performTextInput("  Example rule  ")
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.REGEX_INPUT).performTextInput("https://example\\.com/.*")
        rule.scrollToTag(SimpleRuleEditScreenTestTags.RULE_PRE)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.RULE_PRE).performClick()
        rule.waitForText(getString(R.string.settings_scenario__text_rule_pre_description))

        rule.scrollToTag(SimpleRuleEditScreenTestTags.SOURCE_APPS)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SOURCE_APPS).performClick()
        rule.waitForText(PackageInfoFakes.Youtube.label)
        rule.scrollToText(PackageInfoFakes.Youtube.label)
        rule.onNodeWithText(PackageInfoFakes.Youtube.label).performClick()
        rule.scrollToText(PackageInfoFakes.NewPipe.label)
        rule.onNodeWithText(PackageInfoFakes.NewPipe.label).performClick()
        rule.pressSystemBack()
        rule.waitForTag(SimpleRuleEditScreenTestTags.SOURCE_APPS)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SOURCE_APPS)
            .assertTextContains(
                getQuantityString(R.plurals.settings_scenario__text_selected_apps, 2),
                substring = true,
            )
            .assertTextContains(PackageInfoFakes.Youtube.label, substring = true)
            .assertTextContains(PackageInfoFakes.NewPipe.label, substring = true)

        rule.scrollToTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.INTENT_ACTION).performClick()
        rule.waitForText(PackageInfoFakes.ChromeBrowser.label)
        rule.onNodeWithText(PackageInfoFakes.ChromeBrowser.label).performClick()
        rule.pressSystemBack()
        rule.waitForTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
            .assertIsSelected()
            .assertTextContains(PackageInfoFakes.ChromeBrowser.label, substring = true)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SAVE).assertIsDisplayed().performClick()

        rule.waitForTag(TEST_ROOT_TAG)
        rule.onNodeWithTag(TEST_ROOT_TAG).assertIsDisplayed()
        val saved = databaseRule.database.scenarioExpressionRuleDao().getRules(scenarioId).first().single()
        assertThat(saved.name).isEqualTo("Example rule")
        assertThat(saved.type).isEqualTo(ExpressionRuleType.Pre)
        assertThat(decodeDraft(saved)).isEqualTo(
            SimpleRuleDraft(
                type = ExpressionRuleType.Pre,
                regex = "https://example\\.com/.*",
                sourceApps = setOf(
                    PackageInfoFakes.Youtube.packageName,
                    PackageInfoFakes.NewPipe.packageName,
                ),
                action = SimpleRuleAction.Intent(PackageInfoFakes.ChromeBrowser.packageName),
            ),
        )
    }

    @Test
    fun `editing existing rule renders loaded fields and saves changes`() = runTest {
        val scenarioId = createScenario()
        val originalDraft = SimpleRuleDraft(
            type = ExpressionRuleType.Pre,
            regex = "https://old\\.example/.*",
            sourceApps = setOf(
                PackageInfoFakes.Youtube.packageName,
                "com.unknown",
            ),
            action = SimpleRuleAction.Intent(PackageInfoFakes.ChromeBrowser.packageName),
        )
        val ruleId = createRuleFromDraft(scenarioId, "Existing rule", originalDraft)
        setupContent(
            scenarioId = scenarioId,
            ruleId = ruleId,
            apps = listOf(PackageInfoFakes.Youtube, PackageInfoFakes.ChromeBrowser),
        )

        rule.waitForText(getString(R.string.settings_scenario__title_edit_rule))
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.NAME_INPUT).assertTextEquals(
            getString(R.string.settings_scenario__label_rule_name),
            "Existing rule",
        )
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.REGEX_INPUT).assertTextEquals(
            getString(R.string.settings_scenario__label_rule_regex),
            "https://old\\.example/.*",
        )
        rule.scrollToTag(SimpleRuleEditScreenTestTags.SOURCE_APPS)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SOURCE_APPS)
            .assertTextContains(PackageInfoFakes.Youtube.label, substring = true)
            .assertTextContains("com.unknown", substring = true)
        rule.scrollToTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
            .assertTextContains(PackageInfoFakes.ChromeBrowser.label, substring = true)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SAVE).assertDoesNotExist()

        rule.scrollToTag(SimpleRuleEditScreenTestTags.FORWARD_ACTION)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.FORWARD_ACTION).performClick()
        rule.waitForTag(SimpleRuleEditScreenTestTags.SAVE)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SAVE).performClick()

        rule.waitForTag(TEST_ROOT_TAG)
        val saved = checkNotNull(databaseRule.database.expressionRuleDao().getById(ruleId))
        assertThat(saved.name).isEqualTo("Existing rule")
        assertThat(saved.type).isEqualTo(ExpressionRuleType.Pre)
        assertThat(decodeDraft(saved)).isEqualTo(originalDraft.copy(action = SimpleRuleAction.ForwardOtherProfile))
    }

    @Test
    fun `unsupported expression shows fallback screen and can navigate back`() = runTest {
        val scenarioId = createScenario()
        val bytes = BundleSerializer.encodeToByteArray(
            ForwardOtherProfileResultExpression(KnownTokens.ResultUrl),
        ).unwrap()
        val ruleId = createRule(scenarioId, bytes, name = "Unsupported rule")
        setupContent(scenarioId, ruleId)

        rule.waitForText("Unsupported rule")
        rule.waitForText(getString(R.string.settings_scenario__text_rule_cannot_be_edited))
        rule.clickBackButton()
        rule.waitForTag(TEST_ROOT_TAG)
    }

    @Test
    fun `back without changes returns immediately`() = runTest {
        val scenarioId = createScenario()
        setupContent(scenarioId)
        rule.waitForTag(SimpleRuleEditScreenTestTags.NAME_INPUT)

        rule.clickBackButton()

        rule.waitForTag(TEST_ROOT_TAG)
        rule.onNodeWithTag(TEST_ROOT_TAG).assertIsDisplayed()
        rule.onNodeWithText(getString(R.string.settings_scenario__title_discard_changes)).assertDoesNotExist()
    }

    @Test
    fun `dirty back can cancel or discard without persistence`() = runTest {
        val scenarioId = createScenario()
        val ruleId = createRule(scenarioId, byteArrayOf(), type = ExpressionRuleType.Post, name = "Original")
        setupContent(scenarioId, ruleId)
        rule.waitForText(getString(R.string.settings_scenario__title_edit_rule))
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.NAME_INPUT).performTextReplacement("Changed")
        rule.pressSystemBack()
        rule.waitForText(getString(R.string.settings_scenario__title_discard_changes))

        rule.onNodeWithText(getString(CommonR.string.generic__button_text_cancel)).performClick()
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.NAME_INPUT).assertTextEquals(
            getString(R.string.settings_scenario__label_rule_name),
            "Changed",
        )
        rule.clickBackButton()
        rule.onNodeWithText(getString(R.string.settings_scenario__button_text_discard)).performClick()

        rule.waitForTag(TEST_ROOT_TAG)
        val saved = checkNotNull(databaseRule.database.expressionRuleDao().getById(ruleId))
        assertThat(saved.name).isEqualTo("Original")
    }

    @Test
    fun `save failure leaves editor open and database unchanged`() = runTest {
        val scenarioId = createScenario()
        val originalDraft = SimpleRuleDraft(
            type = ExpressionRuleType.Post,
            regex = "https://example\\.com/.*",
            action = SimpleRuleAction.ForwardOtherProfile,
        )
        val ruleId = createRuleFromDraft(scenarioId, "Original", originalDraft)
        val updateAttempted = CompletableDeferred<Unit>()
        val realDao = databaseRule.database.expressionRuleDao()
        val spyDao = object : ExpressionRuleDao by realDao {
            override suspend fun update(rule: ExpressionRule) {
                try {
                    throw IllegalStateException("forced write failure")
                } finally {
                    updateAttempted.complete(Unit)
                }
            }
        }
        val repository = ScenarioRepository(
            db = databaseRule.database,
            scenarioDao = databaseRule.database.scenarioDao(),
            expressionRuleDao = spyDao,
            scenarioExpressionRuleDao = databaseRule.database.scenarioExpressionRuleDao(),
            serializer = BundleSerializer.Default,
        )
        setupContent(scenarioId, ruleId, repository = repository)
        rule.waitForText(getString(R.string.settings_scenario__title_edit_rule))
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.NAME_INPUT).performTextReplacement("Changed")
        rule.waitForTag(SimpleRuleEditScreenTestTags.SAVE)

        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SAVE).performClick()
        rule.waitUntil(timeoutMillis = 5_000) { updateAttempted.isCompleted }
        rule.waitForIdle()
        assertThat(ShadowToast.getTextOfLatestToast())
            .isEqualTo(getString(R.string.settings_scenario__toast_save_failed))
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.SAVE).assertIsDisplayed()
        assertThat(databaseRule.database.expressionRuleDao().getById(ruleId)?.name)
            .isEqualTo("Original")
    }

    @Test
    fun `intent picker opens from unselected row but settings after selection`() = runTest {
        val scenarioId = createScenario()
        setupContent(scenarioId, apps = listOf(PackageInfoFakes.ChromeBrowser))
        rule.scrollToTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
        rule.waitForTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)

        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.INTENT_ACTION).performClick()
        rule.waitForText(getString(R.string.settings_scenario__title_target_app))
        rule.onNodeWithText(PackageInfoFakes.ChromeBrowser.label).performClick()
        rule.pressSystemBack()
        rule.waitForTag(SimpleRuleEditScreenTestTags.INTENT_ACTION)
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.INTENT_ACTION).assertIsSelected()
        rule.onNodeWithTag(SimpleRuleEditScreenTestTags.INTENT_ACTION).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(getString(R.string.settings_scenario__title_target_app)).assertDoesNotExist()

        rule.onNodeWithContentDescription(getString(R.string.settings_scenario__text_select_target)).performClick()
        rule.waitForText(getString(R.string.settings_scenario__title_target_app))
    }

    private suspend fun createRuleFromDraft(
        scenarioId: Long,
        name: String,
        draft: SimpleRuleDraft,
    ): Long {
        val expression = converterUseCase.convertToExpression(draft)
            ?: error("Draft did not convert to an expression")
        val bytes = BundleSerializer.encodeToByteArray(expression).unwrap()
        return createRule(scenarioId, bytes, type = draft.type, name = name)
    }

    private fun decodeDraft(rule: ExpressionRule): SimpleRuleDraft {
        val bundle = BundleSerializer.decodeFromByteArray(rule.bytes).unwrap()
        return converterUseCase.convertToDraft(rule.type, bundle.expression)
            ?: error("Expression did not convert to a simple rule draft")
    }

    private fun setupContent(
        scenarioId: Long,
        ruleId: Long? = null,
        apps: List<PackageInfoFake> = emptyList(),
        repository: ScenarioRepository? = null,
    ) {
        if (apps.isNotEmpty()) {
            getKoin().declare(createAllAppsUseCase(apps))
        }
        if (repository != null) {
            getKoin().declare(repository)
        }

        rule.setContent {
            val colorScheme = LightColors
            backPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            CompositionLocalProvider(
                LocalHapticFeedbackInteraction provides PreviewHapticFeedbackInteraction,
                LocalSuccessColors provides rememberSuccessColors(colorScheme.primary, false),
            ) {
                MaterialTheme(colorScheme = colorScheme, typography = NewTypography) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = TestRootRoute,
                    ) {
                        composable<TestRootRoute> {
                            Box(Modifier.fillMaxSize().testTag(TEST_ROOT_TAG))
                        }
                        ScenarioNavSubGraph.graph(this, navController)
                    }
                    LaunchedEffect(Unit) {
                        navController.navigate(SimpleRuleEditRoute(scenarioId, ruleId))
                    }
                }
            }
        }
    }

    private suspend fun createScenario(): Long {
        val scenario = Scenario(name = "Scenario", position = 1, referrerApp = null)
        return databaseRule.database.scenarioDao().insertReplace(scenario)
    }

    private suspend fun createRule(
        scenarioId: Long,
        bytes: ByteArray,
        type: ExpressionRuleType = ExpressionRuleType.Post,
        name: String = "Rule",
    ): Long {
        val expressionRule = ExpressionRule(bytes = bytes, type = type, name = name)
        val ruleId = databaseRule.database.expressionRuleDao().insertReplace(expressionRule)

        val scenarioExpressionRule = ScenarioExpressionRule(scenarioId = scenarioId, expressionRuleId = ruleId)
        databaseRule.database.scenarioExpressionRuleDao().insertReplace(scenarioExpressionRule)
        return ruleId
    }

    private fun getString(@StringRes id: Int): String = context.getString(id)

    private fun getQuantityString(@PluralsRes id: Int, quantity: Int): String {
        return context.resources.getQuantityString(id, quantity, quantity)
    }

    private fun ComposeContentTestRule.waitForTag(tag: String) {
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun ComposeContentTestRule.waitForText(text: String) {
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun ComposeContentTestRule.scrollToTag(tag: String) {
        onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag(tag))
    }

    private fun ComposeContentTestRule.scrollToText(text: String) {
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    }

    private fun ComposeContentTestRule.clickBackButton() {
        waitForIdle()
        onNodeWithContentDescription(getString(CommonR.string.generic__button_text_back)).performClick()
    }

    private fun ComposeContentTestRule.pressSystemBack() {
        waitForIdle()
        runOnUiThread {
            checkNotNull(backPressedDispatcher).onBackPressed()
        }
    }
}

private fun createAllAppsUseCase(apps: List<PackageInfoFake>): AllAppsUseCase {
    val packages = apps.map { it.packageInfo }
    val labels = apps.associate { it.packageName to it.label }
    return AllAppsUseCase(
        creator = AppInfoCreator(
            packageLabelService = DefaultPackageLabelService(
                loadComponentInfoLabelInternal = { labels[it.packageName] ?: it.packageName },
                getApplicationLabel = { labels[it.packageName] ?: it.packageName },
            ),
            packageLauncherService = DefaultPackageLauncherService { _, _ -> emptyList() },
            packageIconLoader = EmptyPackageIconLoader,
        ),
        manifestParser = DefaultManifestParser(),
        domainVerificationManager = { VerificationBrowserState },
        getApplicationInfoOrNull = { _, _ -> null },
        getInstalledPackages = { packages },
    )
}

private val PackageInfoFake.packageName: String
    get() = packageInfo.packageName

private val PackageInfoFake.label: String
    get() = packageInfo.applicationInfo?.name?.takeIf { it.isNotEmpty() } ?: packageInfo.packageName

