package app.linksheet.feature.engine.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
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
