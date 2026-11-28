package app.linksheet.compose.debug

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface DebugPreferenceProvider {
    val drawBorders: StateFlow<Boolean>
    val bottomSheetLog: StateFlow<Boolean>
    val m3Log: StateFlow<Boolean>
    val m3FlagsAnchoredDraggableComponentsStrictOffsetCheck: StateFlow<Boolean>
    val m3FlagsAnchoredDraggableComponentsInvalidationFix: StateFlow<Boolean>
    val m3FlagsBottomSheetPartiallyExpandedDeterministic: StateFlow<Boolean>
    val m3FlagsModalBottomSheetStateRestorationFix: StateFlow<Boolean>
}

object NoOpDebugPreferenceProvider : DebugPreferenceProvider {
    override val drawBorders = MutableStateFlow(false)
    override val bottomSheetLog = MutableStateFlow(false)
    override val m3Log = MutableStateFlow(false)
    override val m3FlagsAnchoredDraggableComponentsStrictOffsetCheck = MutableStateFlow(true)
    override val m3FlagsAnchoredDraggableComponentsInvalidationFix = MutableStateFlow(true)
    override val m3FlagsBottomSheetPartiallyExpandedDeterministic = MutableStateFlow(false)
    override val m3FlagsModalBottomSheetStateRestorationFix = MutableStateFlow(false)
}

val LocalUiDebug: ProvidableCompositionLocal<DebugPreferenceProvider> = staticCompositionLocalOf {
    NoOpDebugPreferenceProvider
}
