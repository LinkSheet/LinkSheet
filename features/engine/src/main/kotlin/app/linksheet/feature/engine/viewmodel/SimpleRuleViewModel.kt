package app.linksheet.feature.engine.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.linksheet.feature.app.applist.AppListModel
import app.linksheet.feature.app.usecase.AllAppsUseCase
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.repository.ScenarioRepository
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import app.linksheet.feature.engine.usecase.SimpleDraftConverterUseCase
import com.chrisjenx.yakcov.RegularValidationResult
import com.chrisjenx.yakcov.ValidationResult
import com.chrisjenx.yakcov.ValueValidatorRule
import com.chrisjenx.yakcov.textChanges
import fe.std.result.getOrNull
import fe.std.result.isSuccess
import fe.std.result.tryCatch
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SimpleRuleViewModel(
    private val scenarioRepository: ScenarioRepository,
    private val scenarioId: Long,
    private val ruleId: Long?,
    private val allAppsUseCase: AllAppsUseCase,
    private val draftConverter: SimpleDraftConverterUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    val appListModel by lazy {
        AppListModel(
            queryApps = allAppsUseCase::queryAllApps,
            scope = viewModelScope,
            dispatcher = dispatcher,
        )
    }

    val rule: StateFlow<ExpressionRule?> = (ruleId?.let { scenarioRepository.getRule(scenarioId, it) } ?: flowOf(null))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    private val _canEditSimpleRule = MutableStateFlow<Boolean?>(null)
    val canEditSimpleRule = _canEditSimpleRule.asStateFlow()

    val nameText = TextFieldState()

    val nameValidation = nameText.toValidationStateFlow(
        scope = viewModelScope,
        validator = SimpleRuleNameValidator,
        started = SharingStarted.Eagerly
    )

    private val _type = MutableStateFlow(ExpressionRuleType.Post)
    val type = _type.asStateFlow()

    val regexText = TextFieldState()
    private val regexTextFlow = regexText.toStateFlow(scope = viewModelScope, started = SharingStarted.Eagerly)

    val regexValidation = regexText.toValidationStateFlow(
        scope = viewModelScope,
        validator = SimpleRuleRegexValidator,
        started = SharingStarted.Eagerly
    )

    private val _sourceApps = MutableStateFlow<Set<String>>(emptySet())
    val sourceApps = _sourceApps.asStateFlow()

    private val _action = MutableStateFlow<SimpleRuleAction?>(null)
    val action = _action.asStateFlow()

    val actionValidation = action.toValidationStateFlow(
        scope = viewModelScope,
        validator = SimpleRuleActionValidator,
        started = SharingStarted.Eagerly
    )
    val conditionValidation = toValidationStateFlow(
        scope = viewModelScope,
        flow = regexTextFlow,
        flow2 = sourceApps,
        validator = SimpleRuleConditionValidator,
        started = SharingStarted.Eagerly,
        transform = ::ConditionInput
    )

    val canSave = combine(nameValidation, regexValidation, conditionValidation, actionValidation) { flows ->
        flows.all { !it.isError }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    private val initialSnapshot = MutableStateFlow<RuleFormSnapshot?>(null)

    val hasUnsavedChanges: StateFlow<Boolean> = combine(
        nameText.textChanges(),
        type,
        regexTextFlow,
        sourceApps,
        action,
    ) { _, _, _, _, _ ->
        captureCurrentSnapshot()
    }.combine(initialSnapshot) { current, initial ->
        if (initial == null) false else current != initial
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    private var loadStarted = false

    fun init() {
        if (loadStarted) return
        loadStarted = true
        viewModelScope.launch {
            initInternal()
            initialSnapshot.value = captureCurrentSnapshot()
        }
    }

    private suspend fun initInternal() {
        if (ruleId == null) {
            _canEditSimpleRule.value = true
            return
        }
        val rule = rule.filterNotNull().first()
        nameText.setTextAndPlaceCursorAtEnd(rule.name)
        if (rule.bytes.isEmpty()) {
            _type.value = rule.type
            _canEditSimpleRule.value = true
            return
        }
        val initialDraft = scenarioRepository.toBundle(rule).getOrNull()?.let {
            draftConverter.convertToDraft(rule.type, it.expression)
        }

        if (initialDraft == null) {
            _canEditSimpleRule.value = false
            return
        }
        _type.value = initialDraft.type
        if (!initialDraft.regex.isNullOrEmpty()) {
            regexText.setTextAndPlaceCursorAtEnd(initialDraft.regex)
        }
        _sourceApps.value = initialDraft.sourceApps
        _action.value = initialDraft.action
        _canEditSimpleRule.value = true
    }

    private fun captureCurrentSnapshot(): RuleFormSnapshot {
        return RuleFormSnapshot(
            name = nameText.text.toString(),
            type = _type.value,
            regex = regexText.text.toString(),
            sourceApps = _sourceApps.value,
            action = _action.value,
        )
    }

    fun setRegex(regex: String) {
        regexText.setTextAndPlaceCursorAtEnd(regex)
    }

    fun setType(type: ExpressionRuleType) {
        _type.value = type
    }

    fun setAction(action: SimpleRuleAction) {
        _action.value = action
    }

    fun setSourceApps(sourceApps: Set<String>) {
        _sourceApps.value = sourceApps
    }

    fun setTargetApp(targetApp: String) {
        _action.value = SimpleRuleAction.Intent(targetApp = targetApp)
    }

    suspend fun save(): SimpleRuleSaveResult {
        if (!canSave.value) return SimpleRuleSaveResult.ValidationFailed

        val name = nameText.text.toString()
        val regex = regexText.text.toString()
        val currentAction = _action.value ?: return SimpleRuleSaveResult.ValidationFailed
        val current = SimpleRuleDraft(
            type = _type.value,
            regex = regex,
            sourceApps = _sourceApps.value,
            action = currentAction,
        )
        val expression = draftConverter.convertToExpression(current)
            ?: return SimpleRuleSaveResult.ValidationFailed

        val currentRuleId = ruleId
        val writeDeferred = viewModelScope.async {
            if (currentRuleId == null) {
                scenarioRepository.createRule(scenarioId, name, current.type, expression)
            } else {
                scenarioRepository.updateExpression(currentRuleId, current.type, expression, name)
            }
        }
        val result = withContext(NonCancellable) { writeDeferred.await() }
        currentCoroutineContext().ensureActive()

        return if (result.isSuccess()) SimpleRuleSaveResult.Success else SimpleRuleSaveResult.SaveFailed
    }

    private data class RuleFormSnapshot(
        val name: String,
        val type: ExpressionRuleType,
        val regex: String,
        val sourceApps: Set<String>,
        val action: SimpleRuleAction?,
    )
}

sealed interface SimpleRuleSaveResult {
    data object Success : SimpleRuleSaveResult

    data object ValidationFailed : SimpleRuleSaveResult

    data object SaveFailed : SimpleRuleSaveResult
}

object SimpleRuleRegexValidator : ValueValidatorRule<String> {
    override fun validate(value: String): ValidationResult {
        val parseRegexResult = tryCatch { Regex(value).pattern == value }
        if (parseRegexResult.getOrNull() == true) {
            return RegularValidationResult.success()
        }
        return SimpleRuleRegexErrorResult
    }
}

data class ConditionInput(val regex: String?, val sourceApps: Set<String>)

object SimpleRuleNameValidator : ValueValidatorRule<String> {
    override fun validate(value: String): ValidationResult {
        if (value.isNotBlank()) return RegularValidationResult.success()
        return SimpleRuleNameErrorResult
    }
}

object SimpleRuleActionValidator : ValueValidatorRule<SimpleRuleAction?> {
    override fun validate(value: SimpleRuleAction?): ValidationResult {
        val valid = when (value) {
            null -> false
            is SimpleRuleAction.Intent -> value.targetApp.isNotEmpty()
            SimpleRuleAction.ForwardOtherProfile -> true
        }
        if (valid) return RegularValidationResult.success()
        return SimpleRuleActionErrorResult
    }
}

object SimpleRuleConditionValidator : ValueValidatorRule<ConditionInput> {
    override fun validate(value: ConditionInput): ValidationResult {
        if (!value.regex.isNullOrEmpty() || value.sourceApps.isNotEmpty()) {
            return RegularValidationResult.success()
        }
        return SimpleRuleConditionErrorResult
    }
}

private data object SimpleRuleNameErrorResult : ValidationResult {
    @Composable
    override fun format(): String = stringResource(R.string.settings_scenario__error_require_rule_name)
}

private data object SimpleRuleRegexErrorResult : ValidationResult {
    @Composable
    override fun format(): String = stringResource(R.string.settings_scenario__error_invalid_regex)
}

private data object SimpleRuleActionErrorResult : ValidationResult {
    @Composable
    override fun format(): String = stringResource(R.string.settings_scenario__error_require_action)
}

private data object SimpleRuleConditionErrorResult : ValidationResult {
    @Composable
    override fun format(): String = stringResource(R.string.settings_scenario__error_require_condition)
}
