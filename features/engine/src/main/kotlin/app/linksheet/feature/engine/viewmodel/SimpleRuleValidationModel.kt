package app.linksheet.feature.engine.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import com.chrisjenx.yakcov.FieldValidationState
import com.chrisjenx.yakcov.ValueValidatorRule
import com.chrisjenx.yakcov.toFieldState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*

fun TextFieldState.toStateFlow(
    scope: CoroutineScope,
    started: SharingStarted,
): StateFlow<String> {
    return snapshotFlow { text.toString() }.stateIn(
        scope = scope,
        started = started,
        initialValue = text.toString(),
    )
}

fun TextFieldState.toValidationStateFlow(
    scope: CoroutineScope,
    validator: ValueValidatorRule<String>,
    started: SharingStarted
): StateFlow<FieldValidationState> {
    val func: (String) -> FieldValidationState = { validator.toFieldState(it, showError = true) }
    return snapshotFlow { text.toString() }.map(func).stateIn(
        scope = scope,
        started = started,
        initialValue = func(text.toString()),
    )
}

fun <T1, T2, R> toValidationStateFlow(
    scope: CoroutineScope,
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    validator: ValueValidatorRule<R>,
    started: SharingStarted,
    transform: (a: T1, b: T2) -> R
): StateFlow<FieldValidationState> {
    val func: (R) -> FieldValidationState = { validator.toFieldState(it, showError = true) }
    return combine(flow, flow2, transform).map(func).stateIn(
        scope = scope,
        started = started,
        initialValue = func(transform(flow.value, flow2.value)),
    )
}

fun <T> StateFlow<T>.toValidationStateFlow(
    scope: CoroutineScope,
    validator: ValueValidatorRule<T>,
    started: SharingStarted
): StateFlow<FieldValidationState> {
    val func: (T) -> FieldValidationState = { validator.toFieldState(it, showError = true) }
    return map(func).stateIn(
        scope = scope,
        started = started,
        initialValue = func(value),
    )
}


//val conditionValidation: StateFlow<FieldValidationState> = combine(
//    flow = regexText.textChanges(),
//    flow2 = sourceApps,
//    transform = ::ConditionInput
//).map { current ->
//    conditionRule.toFieldState(current, showError = true)
//}.stateIn(
//    scope = viewModelScope,
//    started = SharingStarted.Eagerly,
//    initialValue = conditionRule.toFieldState(
//        ConditionInput(regexText.text.toString(), sourceApps.value),
//        showError = true,
//    ),
//)
//
//val actionValidation: StateFlow<FieldValidationState> = action.map { current ->
//    actionRule.toFieldState(current, showError = true)
//}.stateIn(
//    scope = viewModelScope,
//    started = SharingStarted.Eagerly,
//    initialValue = actionRule.toFieldState(action.value, showError = true),
//)
//

//val nameValidation: StateFlow<FieldValidationState> = nameText.textChanges().map { current ->
//    nameRule.toFieldState(current, showError = true)
//}.stateIn(
//    scope = viewModelScope,
//    started = SharingStarted.Eagerly,
//    initialValue = nameRule.toFieldState(nameText.text.toString(), showError = true),
//)
