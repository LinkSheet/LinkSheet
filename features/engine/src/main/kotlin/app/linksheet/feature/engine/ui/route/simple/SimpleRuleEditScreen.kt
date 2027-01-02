package app.linksheet.feature.engine.ui.route.simple

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.ConnectedToggleButtonWithDescription
import app.linksheet.compose.page.SaneScaffoldSettingsPage
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.ui.composable.validatorErrorTextItem
import app.linksheet.feature.engine.viewmodel.SimpleRuleSaveResult
import app.linksheet.feature.engine.viewmodel.SimpleRuleViewModel
import com.chrisjenx.yakcov.FieldValidationState
import com.chrisjenx.yakcov.RegularValidationResult
import com.chrisjenx.yakcov.ValidationResult
import com.chrisjenx.yakcov.supportingText
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.DefaultContent.Companion.text
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.android.compose.text.TextContent
import fe.composekit.component.ContentType
import fe.composekit.component.list.column.group.spacerItem
import fe.composekit.component.list.column.shape.ClickableShapeListItem
import fe.composekit.component.list.item.ContentPosition
import fe.composekit.component.list.item.ListItemFilledIconButton
import fe.composekit.component.list.item.type.RadioButtonListItem
import fe.linksheet.extension.android.showToast
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import app.linksheet.compose.R as CommonR

@Composable
fun SimpleRuleEditScreen(
    scenarioId: Long,
    ruleId: Long?,
    onBackPressed: () -> Unit,
    openSourceAppsPicker: () -> Unit,
    openTargetAppPicker: () -> Unit,
    viewModel: SimpleRuleViewModel = koinViewModel(parameters = { parametersOf(scenarioId, ruleId) }),
) {
    val rule by viewModel.rule.collectAsStateWithLifecycle()
    val canEditSimpleRule by viewModel.canEditSimpleRule.collectAsStateWithLifecycle()
    val type by viewModel.type.collectAsStateWithLifecycle()
    val sourceApps by viewModel.sourceApps.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val nameValidationState by viewModel.nameValidation.collectAsStateWithLifecycle()
    val conditionValidationState by viewModel.conditionValidation.collectAsStateWithLifecycle()
    val actionValidationState by viewModel.actionValidation.collectAsStateWithLifecycle()
    val regexValidationState by viewModel.regexValidation.collectAsStateWithLifecycle()
    val canSave by viewModel.canSave.collectAsStateWithLifecycle()
    val hasUnsavedChanges by viewModel.hasUnsavedChanges.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.init()
    }

    val appListState by viewModel.appListModel.appsFiltered.collectAsStateWithLifecycle()
    val appLabels = remember(appListState) {
        appListState?.apps.orEmpty().associate { it.packageName to it.label }
    }
    val currentRule = rule
    if (ruleId != null && currentRule == null) return
    val supported = canEditSimpleRule ?: return
    if (!supported) {
        SimpleRuleUnsupportedRoute(
            name = currentRule?.name.orEmpty(),
            onBackPressed = onBackPressed,
        )
        return
    }

    val discardChangesDialog = rememberDiscardChangesDialog(onDiscard = onBackPressed)
    val onRequestBack: () -> Unit = {
        if (hasUnsavedChanges) {
            discardChangesDialog.open()
        } else {
            onBackPressed()
        }
    }
    BackHandler(onBack = onRequestBack)

    SimpleRuleEditScreenInternal(
        isEditing = ruleId != null,
        type = type,
        sourceApps = sourceApps,
        action = action,
        appLabels = appLabels,
        onBackPressed = onRequestBack,
        nameText = viewModel.nameText,
        nameValidationState = nameValidationState,
        openSourceAppsPicker = openSourceAppsPicker,
        openTargetAppPicker = openTargetAppPicker,
        regexText = viewModel.regexText,
        showSaveButton = canSave && hasUnsavedChanges,
        regexValidationState = regexValidationState,
        conditionValidationState = conditionValidationState,
        actionValidationState = actionValidationState,
        onTypeChange = viewModel::setType,
        onActionChange = viewModel::setAction,
        onSave = {
            scope.launch {
                val result = viewModel.save()
                if (result is SimpleRuleSaveResult.Success) {
                    onBackPressed()
                    return@launch
                }

                val messageRes = when (result) {
                    SimpleRuleSaveResult.ValidationFailed -> R.string.settings_scenario__toast_save_invalid
                    SimpleRuleSaveResult.SaveFailed -> R.string.settings_scenario__toast_save_failed
                }
                activity?.showToast(messageRes, Toast.LENGTH_SHORT)
            }
        },
    )
}

@Composable
private fun SimpleRuleUnsupportedRoute(
    name: String,
    onBackPressed: () -> Unit,
) {
    SaneScaffoldSettingsPage(
        headline = name,
        onBackPressed = onBackPressed,
        largeTopAppBar = false,
    ) {
        item(key = R.string.settings_scenario__text_rule_cannot_be_edited) {
            Text(
                modifier = Modifier.padding(vertical = 8.dp),
                text = stringResource(R.string.settings_scenario__text_rule_cannot_be_edited),
            )
        }
    }
}

@Composable
private fun buildSourceAppsText(
    sourceApps: Set<String>,
    appLabels: Map<String, String>,
): String {
    if (sourceApps.isEmpty()) {
        return stringResource(R.string.settings_scenario__text_source_apps)
    }
    val countText = pluralStringResource(
        R.plurals.settings_scenario__text_selected_apps,
        sourceApps.size,
        sourceApps.size,
    )
    val labels = sourceApps.joinToString(", ") { appLabels[it] ?: it }
    return "$countText: $labels"
}

private fun buildTargetAppText(
    targetApp: String,
    appLabels: Map<String, String>,
): TextContent {
    if (targetApp.isEmpty()) {
        return textContent(R.string.settings_scenario__text_select_target)
    }
    return text(appLabels[targetApp] ?: targetApp)
}

object SimpleRuleEditScreenTestTags {
    const val SAVE = "simple_rule_save_test_tag"
    const val NAME_INPUT = "simple_rule_name_input_test_tag"
    const val REGEX_INPUT = "simple_rule_regex_input_test_tag"
    const val SOURCE_APPS = "simple_rule_source_apps_test_tag"
    const val INTENT_ACTION = "simple_rule_intent_action_test_tag"
    const val FORWARD_ACTION = "simple_rule_forward_action_test_tag"
    const val CONDITION_ERROR = "simple_rule_condition_error_test_tag"
    const val ACTION_ERROR = "simple_rule_action_error_test_tag"
    const val RULE_PRE = "simple_rule_type_pre_test_tag"
    const val RULE_POST = "simple_rule_type_post_test_tag"
}

@Composable
internal fun SimpleRuleEditScreenInternal(
    isEditing: Boolean,
    type: ExpressionRuleType,
    sourceApps: Set<String>,
    action: SimpleRuleAction?,
    appLabels: Map<String, String>,
    onBackPressed: () -> Unit,
    openSourceAppsPicker: () -> Unit,
    openTargetAppPicker: () -> Unit,
    nameText: TextFieldState,
    nameValidationState: FieldValidationState,
    regexText: TextFieldState,
    showSaveButton: Boolean,
    regexValidationState: FieldValidationState,
    conditionValidationState: FieldValidationState,
    actionValidationState: FieldValidationState,
    onTypeChange: (ExpressionRuleType) -> Unit,
    onActionChange: (SimpleRuleAction) -> Unit,
    onSave: () -> Unit,
) {
    SaneScaffoldSettingsPage(
        headline = stringResource(
            if (isEditing) R.string.settings_scenario__title_edit_rule else R.string.settings_scenario__title_new_rule,
        ),
        onBackPressed = onBackPressed,
        largeTopAppBar = false,
        floatingActionButton = {
            if (showSaveButton) {
                ExtendedFloatingActionButton(
                    modifier = Modifier
                        .testTag(SimpleRuleEditScreenTestTags.SAVE)
                        .padding(WindowInsets.safeDrawing.asPaddingValues()),
                    text = {
                        Text(text = stringResource(CommonR.string.generic__button_text_save))
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = stringResource(CommonR.string.generic__button_text_save)
                        )
                    },
                    onClick = onSave,
                )
            }
        },
    ) {
        item(key = R.string.settings_scenario__label_rule_name, contentType = ContentType.SingleGroupItem) {
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SimpleRuleEditScreenTestTags.NAME_INPUT),
                state = nameText,
                label = { Text(text = stringResource(R.string.settings_scenario__label_rule_name)) },
                supportingText = nameValidationState.supportingText(),
                isError = nameValidationState.isError,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        }

        divider(id = R.string.settings_scenario__divider_rule_type)

        item(key = -R.string.settings_scenario__divider_rule_type, contentType = ContentType.SingleGroupItem) {
            ConnectedToggleButtonWithDescription(
                current = type,
                items = ExpressionRuleType.entries,
                description = stringResource(
                    when (type) {
                        ExpressionRuleType.Pre -> R.string.settings_scenario__text_rule_pre_description
                        ExpressionRuleType.Post -> R.string.settings_scenario__text_rule_post_description
                    },
                ),
                onChange = onTypeChange,
                itemModifier = { entry ->
                    Modifier.testTag(
                        when (entry) {
                            ExpressionRuleType.Pre -> SimpleRuleEditScreenTestTags.RULE_PRE
                            ExpressionRuleType.Post -> SimpleRuleEditScreenTestTags.RULE_POST
                        }
                    )
                },
                itemContent = { entry ->
                    Text(
                        text = stringResource(entry.stringRes),
                    )
                },
            )
        }

        divider(id = R.string.settings_scenario__divider_condition)

        item(key = R.string.settings_scenario__label_rule_regex) {
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SimpleRuleEditScreenTestTags.REGEX_INPUT),
                state = regexText,
                label = { Text(text = stringResource(R.string.settings_scenario__label_rule_regex)) },
                supportingText = regexValidationState.supportingText(
//                    default = stringResource(R.string.settings_scenario__text_rule_regex_help),
                ),
                isError = regexValidationState.isError,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        }

        spacerItem(height = 24.dp)

        item(
            key = R.string.settings_scenario__title_source_apps,
            contentType = ContentType.SingleGroupItem,
        ) {
            val supporting = buildSourceAppsText(sourceApps, appLabels)
            ClickableShapeListItem(
                modifier = Modifier.testTag(SimpleRuleEditScreenTestTags.SOURCE_APPS),
                position = ContentPosition.Leading,
                headlineContent = textContent(R.string.settings_scenario__title_source_apps),
                supportingContent = text(supporting),
                role = Role.Button,
                onClick = openSourceAppsPicker,
            )
        }

        validatorErrorTextItem(
            key = R.string.settings_scenario__error_require_condition,
            validationState = conditionValidationState,
            modifier = Modifier.testTag(SimpleRuleEditScreenTestTags.CONDITION_ERROR),
        )

        divider(id = R.string.settings_scenario__divider_action)

        group(size = 2) {
            item(key = R.string.settings_scenario__title_rule_intent) { padding, shape ->
                val intentAction = action as? SimpleRuleAction.Intent
                val targetApp = intentAction?.targetApp.orEmpty()
                val supporting = buildTargetAppText(targetApp, appLabels)
                RadioButtonListItem(
                    modifier = Modifier.testTag(SimpleRuleEditScreenTestTags.INTENT_ACTION),
                    selected = intentAction != null,
                    onSelect = {
                        if (intentAction == null) {
                            openTargetAppPicker()
                        }
                    },
                    padding = padding,
                    shape = shape,
                    position = ContentPosition.Leading,
                    headlineContent = textContent(R.string.settings_scenario__title_rule_intent),
                    supportingContent = supporting,
                    otherContent = {
                        ListItemFilledIconButton(
                            iconPainter = Icons.Outlined.Settings.iconPainter,
                            contentDescription = stringResource(id = R.string.settings_scenario__text_select_target),
                            onClick = openTargetAppPicker,
                        )
                    },
                )
            }

            item(key = R.string.settings_scenario__title_rule_forward) { padding, shape ->
                RadioButtonListItem(
                    modifier = Modifier.testTag(SimpleRuleEditScreenTestTags.FORWARD_ACTION),
                    selected = action == SimpleRuleAction.ForwardOtherProfile,
                    onSelect = { onActionChange(SimpleRuleAction.ForwardOtherProfile) },
                    padding = padding,
                    shape = shape,
                    position = ContentPosition.Leading,
                    headlineContent = textContent(R.string.settings_scenario__title_rule_forward),
                    otherContent = null,
                )
            }
        }

        validatorErrorTextItem(
            key = R.string.settings_scenario__error_require_action,
            validationState = actionValidationState,
            modifier = Modifier.testTag(SimpleRuleEditScreenTestTags.ACTION_ERROR),
        )
    }
}

@get:StringRes
private val ExpressionRuleType.stringRes: Int
    get() = when (this) {
        ExpressionRuleType.Pre -> R.string.settings_scenario__title_rule_pre
        ExpressionRuleType.Post -> R.string.settings_scenario__title_rule_post
    }

private val previewAppLabels = mapOf(
    "com.example.browser" to "Browser",
    "com.example.chat" to "Chat",
    "com.example.reader" to "Reader",
)

@Preview(name = "Intent rule", showBackground = true)
@Composable
private fun SimpleIntentRulePreview() {
    PreviewTheme {
        SimpleRuleEditScreenInternal(
            isEditing = false,
            type = ExpressionRuleType.Pre,
            sourceApps = setOf("com.example.chat", "com.example.reader"),
            action = SimpleRuleAction.Intent(targetApp = "com.example.browser"),
            appLabels = previewAppLabels,
            onBackPressed = {},
            openSourceAppsPicker = {},
            openTargetAppPicker = {},
            nameText = remember { TextFieldState("Example rule") },
            nameValidationState = FieldValidationState(),
            regexText = remember { TextFieldState("https://example\\.com/.*") },
            regexValidationState = FieldValidationState(),
            conditionValidationState = FieldValidationState(),
            actionValidationState = FieldValidationState(),
            showSaveButton = false,
            onTypeChange = {},
            onActionChange = {},
            onSave = {},
        )
    }
}

@Preview(name = "Forward rule with invalid regex", showBackground = true)
@Composable
private fun SimpleForwardRulePreview() {
    PreviewTheme {
        SimpleRuleEditScreenInternal(
            isEditing = true,
            type = ExpressionRuleType.Post,
            sourceApps = emptySet(),
            action = SimpleRuleAction.ForwardOtherProfile,
            appLabels = previewAppLabels,
            nameText = remember { TextFieldState("Example rule") },
            nameValidationState = FieldValidationState(),
            regexText = remember { TextFieldState("[") },
            regexValidationState = FieldValidationState(
                severity = ValidationResult.Outcome.ERROR,
                showError = true,
                result = RegularValidationResult.error("Invalid regular expression"),
            ),
            conditionValidationState = FieldValidationState(
                severity = ValidationResult.Outcome.ERROR,
                showError = true,
            ),
            actionValidationState = FieldValidationState(),
            showSaveButton = false,
            onBackPressed = {},
            openSourceAppsPicker = {},
            openTargetAppPicker = {},
            onTypeChange = {},
            onActionChange = {},
            onSave = {},
        )
    }
}

@Preview(name = "Unsupported block rule", showBackground = true)
@Composable
private fun SimpleUnsupportedRulePreview() {
    PreviewTheme {
        SimpleRuleUnsupportedRoute(
            name = "Edit rule",
            onBackPressed = {},
        )
    }
}
