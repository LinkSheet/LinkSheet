package app.linksheet.feature.engine.viewmodel

import android.os.Build
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.feature.app.core.*
import app.linksheet.feature.app.core.domain.VerificationBrowserState
import app.linksheet.feature.app.usecase.AllAppsUseCase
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
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import app.linksheet.feature.engine.usecase.SimpleDraftConverterUseCase
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import fe.std.result.unwrap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class SimpleRuleViewModelTest {
    @get:Rule
    val databaseRule = EngineDatabaseTestRule(ApplicationProvider.getApplicationContext())

    private val testDispatcher = UnconfinedTestDispatcher()
    private val converter = SimpleDraftConverterUseCase()

    private lateinit var repository: ScenarioRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = createRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `creating regex only rule persists without source apps`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val viewModel = createViewModel(scenarioId)
        viewModel.init()

        viewModel.setName("Regex only")
        viewModel.setRegexAndFlush("https://only\\.example/.*")
        viewModel.setAction(SimpleRuleAction.ForwardOtherProfile)

        viewModel.awaitCanSave(true)
        assertThat(viewModel.save()).isEqualTo(SimpleRuleSaveResult.Success)

        val saved = repository.getRules(scenarioId).first().single()
        assertThat(saved.name).isEqualTo("Regex only")
        assertThat(decodeDraft(saved)).isEqualTo(
            SimpleRuleDraft(
                type = ExpressionRuleType.Post,
                regex = "https://only\\.example/.*",
                sourceApps = emptySet(),
                action = SimpleRuleAction.ForwardOtherProfile,
            ),
        )
    }

    @Test
    fun `creating source apps only rule persists without regex`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val viewModel = createViewModel(scenarioId)
        viewModel.init()

        viewModel.setName("App only")
        viewModel.setSourceApps(setOf("com.google.android.youtube"))
        viewModel.setAction(SimpleRuleAction.ForwardOtherProfile)

        viewModel.awaitCanSave(true)
        assertThat(viewModel.save()).isEqualTo(SimpleRuleSaveResult.Success)

        val saved = repository.getRules(scenarioId).first().single()
        assertThat(saved.name).isEqualTo("App only")
        assertThat(decodeDraft(saved)).isEqualTo(
            SimpleRuleDraft(
                type = ExpressionRuleType.Post,
                regex = null,
                sourceApps = setOf("com.google.android.youtube"),
                action = SimpleRuleAction.ForwardOtherProfile,
            ),
        )
    }

    @Test
    fun `editing existing rule tracks dirty state across all fields and preserves unknown package`() =
        runTest(testDispatcher) {
            val scenarioId = createScenario()
            val originalApps = setOf("com.google.android.youtube", "com.unknown")
            val originalAction = SimpleRuleAction.Intent("com.android.chrome")
            val originalDraft = SimpleRuleDraft(
                type = ExpressionRuleType.Pre,
                regex = "https://old\\.example/.*",
                sourceApps = originalApps,
                action = originalAction,
            )
            val ruleId = createRuleFromDraft(scenarioId, "Existing rule", originalDraft)
            val viewModel = createViewModel(scenarioId, ruleId)
            viewModel.init()

            viewModel.awaitLoaded()
            assertThat(viewModel.canEditSimpleRule.value).isEqualTo(true)
            assertThat(viewModel.nameText.text.toString()).isEqualTo("Existing rule")
            assertThat(viewModel.regexText.text.toString()).isEqualTo("https://old\\.example/.*")
            assertThat(viewModel.type.value).isEqualTo(ExpressionRuleType.Pre)
            assertThat(viewModel.sourceApps.value).isEqualTo(originalApps)
            assertThat(viewModel.action.value).isEqualTo(originalAction)
            viewModel.awaitUnsavedChanges(false)

            // Name
            viewModel.setName("Changed rule")
            viewModel.awaitUnsavedChanges(true)
            viewModel.setName("Existing rule")
            viewModel.awaitUnsavedChanges(false)

            // Regex
            viewModel.setRegexAndFlush("https://new\\.example/.*")
            viewModel.awaitUnsavedChanges(true)
            viewModel.setRegexAndFlush("https://old\\.example/.*")
            viewModel.awaitUnsavedChanges(false)

            // Type
            viewModel.setType(ExpressionRuleType.Post)
            viewModel.awaitUnsavedChanges(true)
            viewModel.setType(ExpressionRuleType.Pre)
            viewModel.awaitUnsavedChanges(false)

            // Source apps
            viewModel.setSourceApps(setOf("org.schabi.newpipe", "com.unknown"))
            viewModel.awaitUnsavedChanges(true)
            viewModel.setSourceApps(originalApps)
            viewModel.awaitUnsavedChanges(false)

            // Action
            viewModel.setAction(SimpleRuleAction.ForwardOtherProfile)
            viewModel.awaitUnsavedChanges(true)
            viewModel.setTargetApp("com.android.chrome")
            viewModel.awaitUnsavedChanges(false)

            // Save change
            viewModel.setAction(SimpleRuleAction.ForwardOtherProfile)
            assertThat(viewModel.save()).isEqualTo(SimpleRuleSaveResult.Success)

            val saved = databaseRule.database.expressionRuleDao().getById(ruleId)
            assertThat(saved).isNotNull()
            assertThat(saved!!.name).isEqualTo("Existing rule")
            assertThat(saved.type).isEqualTo(ExpressionRuleType.Pre)
            assertThat(decodeDraft(saved)).isEqualTo(
                originalDraft.copy(action = SimpleRuleAction.ForwardOtherProfile),
            )
        }

    @Test
    fun `unsupported expression sets canEditSimpleRule to false`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val bytes = BundleSerializer.encodeToByteArray(
            ForwardOtherProfileResultExpression(KnownTokens.ResultUrl),
        ).unwrap()
        val ruleId = createRule(scenarioId, bytes, name = "Unsupported rule")

        val viewModel = createViewModel(scenarioId, ruleId)
        viewModel.init()

        viewModel.awaitLoaded()
        assertThat(viewModel.canEditSimpleRule.value).isEqualTo(false)
        assertThat(viewModel.nameText.text.toString()).isEqualTo("Unsupported rule")
    }

    @Test
    fun `corrupt expression sets canEditSimpleRule to false`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val ruleId = createRule(scenarioId, byteArrayOf(1, 2, 3), name = "Corrupt rule")

        val viewModel = createViewModel(scenarioId, ruleId)
        viewModel.init()

        viewModel.awaitLoaded()
        assertThat(viewModel.canEditSimpleRule.value).isEqualTo(false)
        assertThat(viewModel.nameText.text.toString()).isEqualTo("Corrupt rule")
    }

    @Test
    fun `empty bytes rule loads with its stored type and no unsaved changes`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val ruleId = createRule(scenarioId, byteArrayOf(), type = ExpressionRuleType.Pre, name = "Empty rule")

        val viewModel = createViewModel(scenarioId, ruleId)
        viewModel.init()

        viewModel.awaitLoaded()
        assertThat(viewModel.canEditSimpleRule.value).isEqualTo(true)
        assertThat(viewModel.nameText.text.toString()).isEqualTo("Empty rule")
        assertThat(viewModel.regexText.text.toString()).isEqualTo("")
        assertThat(viewModel.type.value).isEqualTo(ExpressionRuleType.Pre)
        assertThat(viewModel.hasUnsavedChanges.value).isFalse()
    }

    @Test
    fun `validation errors keep canSave false until all fields are valid`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val viewModel = createViewModel(scenarioId)
        viewModel.init()

        viewModel.nameValidation.awaitError(true)
        viewModel.conditionValidation.awaitError(true)
        viewModel.actionValidation.awaitError(true)
        viewModel.awaitCanSave(false)
        assertThat(viewModel.save()).isEqualTo(SimpleRuleSaveResult.ValidationFailed)

        viewModel.setRegexAndFlush("[")
        viewModel.regexValidation.awaitError(true)
        viewModel.awaitCanSave(false)

        viewModel.setRegexAndFlush("https://example\\.com/.*")
        viewModel.setAction(SimpleRuleAction.ForwardOtherProfile)
        viewModel.setName("Valid rule")

        viewModel.awaitCanSave(true)
        assertThat(viewModel.nameValidation.value.isError).isFalse()
        assertThat(viewModel.regexValidation.value.isError).isFalse()
        assertThat(viewModel.conditionValidation.value.isError).isFalse()
        assertThat(viewModel.actionValidation.value.isError).isFalse()
    }

    @Test
    fun `save returns SaveFailed when update throws and leaves stored rule unchanged`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val originalDraft = SimpleRuleDraft(
            type = ExpressionRuleType.Post,
            regex = "https://example\\.com/.*",
            action = SimpleRuleAction.ForwardOtherProfile,
        )
        val ruleId = createRuleFromDraft(scenarioId, "Original", originalDraft)
        val realDao = databaseRule.database.expressionRuleDao()
        val spyDao = object : ExpressionRuleDao by realDao {
            override suspend fun update(rule: ExpressionRule) {
                throw IllegalStateException("forced write failure")
            }
        }

        val viewModel = createViewModel(scenarioId, ruleId, createRepository(spyDao))
        viewModel.init()
        viewModel.awaitLoaded()
        viewModel.setName("Changed")
        viewModel.awaitCanSave(true)

        assertThat(viewModel.save()).isEqualTo(SimpleRuleSaveResult.SaveFailed)
        assertThat(realDao.getById(ruleId)?.name).isEqualTo("Original")
    }

    @Test
    fun `save returns SaveFailed when create throws and leaves database empty`() = runTest(testDispatcher) {
        val scenarioId = createScenario()
        val realDao = databaseRule.database.expressionRuleDao()
        val spyDao = object : ExpressionRuleDao by realDao {
            override suspend fun insertReplace(item: ExpressionRule): Long {
                throw IllegalStateException("forced insert failure")
            }
        }

        val viewModel = createViewModel(scenarioId, repository = createRepository(spyDao))
        viewModel.init()
        viewModel.setName("New rule")
        viewModel.setRegexAndFlush("https://example\\.com/.*")
        viewModel.setAction(SimpleRuleAction.ForwardOtherProfile)
        viewModel.awaitCanSave(true)

        assertThat(viewModel.save()).isEqualTo(SimpleRuleSaveResult.SaveFailed)
        assertThat(repository.getRules(scenarioId).first()).isEmpty()
    }

    context(scope: TestScope)
    private suspend fun SimpleRuleViewModel.awaitLoaded() {
        canEditSimpleRule.first { it != null }
        scope.advanceUntilIdle()
    }

    context(scope: TestScope)
    private suspend fun SimpleRuleViewModel.awaitCanSave(expected: Boolean) {
        scope.advanceUntilIdle()
        canSave.first { it == expected }
        scope.advanceUntilIdle()
    }

    context(scope: TestScope)
    private suspend fun SimpleRuleViewModel.awaitUnsavedChanges(expected: Boolean) {
        scope.advanceUntilIdle()
        hasUnsavedChanges.first { it == expected }
        scope.advanceUntilIdle()
    }

    private suspend fun Flow<com.chrisjenx.yakcov.FieldValidationState>.awaitError(expected: Boolean) {
        first { it.isError == expected }
    }

    private fun createRepository(
        expressionRuleDao: ExpressionRuleDao = databaseRule.database.expressionRuleDao(),
    ): ScenarioRepository {
        val db = databaseRule.database
        return ScenarioRepository(
            db = db,
            scenarioDao = db.scenarioDao(),
            expressionRuleDao = expressionRuleDao,
            scenarioExpressionRuleDao = db.scenarioExpressionRuleDao(),
            serializer = BundleSerializer.Default,
        )
    }

    private fun createViewModel(
        scenarioId: Long,
        ruleId: Long? = null,
        repository: ScenarioRepository = this.repository,
    ): SimpleRuleViewModel {
        return SimpleRuleViewModel(
            scenarioRepository = repository,
            scenarioId = scenarioId,
            ruleId = ruleId,
            allAppsUseCase = AllAppsUseCase(
                creator = AppInfoCreator(
                    packageLabelService = DefaultPackageLabelService(
                        loadComponentInfoLabelInternal = { it.packageName },
                        getApplicationLabel = { it.packageName },
                    ),
                    packageLauncherService = DefaultPackageLauncherService { _, _ -> emptyList() },
                    packageIconLoader = EmptyPackageIconLoader,
                ),
                manifestParser = DefaultManifestParser(),
                domainVerificationManager = { VerificationBrowserState },
                getApplicationInfoOrNull = { _, _ -> null },
                getInstalledPackages = { emptyList() },
            ),
            draftConverter = converter,
            dispatcher = testDispatcher,
        )
    }

    private fun SimpleRuleViewModel.setName(value: String) {
        nameText.setTextAndPlaceCursorAtEnd(value)
        Snapshot.sendApplyNotifications()
    }

    private fun SimpleRuleViewModel.setRegexAndFlush(value: String) {
        setRegex(value)
        Snapshot.sendApplyNotifications()
    }

    private suspend fun createScenario(): Long {
        return databaseRule.database.scenarioDao().insertReplace(
            Scenario(name = "Scenario", position = 1, referrerApp = null),
        )
    }

    private suspend fun createRuleFromDraft(
        scenarioId: Long,
        name: String,
        draft: SimpleRuleDraft,
    ): Long {
        val expression = converter.convertToExpression(draft)
            ?: error("Draft did not convert to an expression")
        val bytes = BundleSerializer.encodeToByteArray(expression).unwrap()
        return createRule(scenarioId, bytes, type = draft.type, name = name)
    }

    private suspend fun createRule(
        scenarioId: Long,
        bytes: ByteArray,
        type: ExpressionRuleType = ExpressionRuleType.Post,
        name: String = "Rule",
    ): Long {
        val db = databaseRule.database
        val ruleId = db.expressionRuleDao().insertReplace(ExpressionRule(bytes = bytes, type = type, name = name))
        db.scenarioExpressionRuleDao().insertReplace(ScenarioExpressionRule(scenarioId = scenarioId, expressionRuleId = ruleId))
        return ruleId
    }

    private fun decodeDraft(rule: ExpressionRule): SimpleRuleDraft {
        val bundle = BundleSerializer.decodeFromByteArray(rule.bytes).unwrap()
        return converter.convertToDraft(rule.type, bundle.expression)
            ?: error("Expression did not convert to a simple rule draft")
    }
}

