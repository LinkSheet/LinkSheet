package fe.linksheet.debug.module.debug

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.lifecycle.LifecycleCoroutineScope
import app.linksheet.compose.debug.DebugPreferenceProvider
import app.linksheet.m3sheet.androidx.compose.material3_1_5_0_rc01.ComposeMaterial3Flags
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.composekit.preference.asFlow
import fe.linksheet.debug.module.preference.DebugPreferenceRepository
import fe.linksheet.debug.module.preference.DebugPreferences
import fe.linksheet.material3.M3Log
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.reflect.KMutableProperty0

@OptIn(ExperimentalMaterial3Api::class)
class RealDebugPreferenceProvider(
    repository: DebugPreferenceRepository,
    lifecycleScope: LifecycleCoroutineScope
) : DebugPreferenceProvider {

    private val logger = Logger("RealDebugPreferenceProvider")

    override val drawBorders = repository.asFlow(DebugPreferences.drawBorders)
    override val bottomSheetLog = repository.asFlow(DebugPreferences.bottomSheetLog)
    override val m3Log = repository.asFlow(DebugPreferences.m3Log)
    override val m3FlagsAnchoredDraggableComponentsStrictOffsetCheck = repository.asFlow(DebugPreferences.m3FlagsAnchoredDraggableComponentsStrictOffsetCheck)
    override val m3FlagsAnchoredDraggableComponentsInvalidationFix = repository.asFlow(DebugPreferences.m3FlagsAnchoredDraggableComponentsInvalidationFix)
    override val m3FlagsBottomSheetPartiallyExpandedDeterministic = repository.asFlow(DebugPreferences.m3FlagsBottomSheetPartiallyExpandedDeterministic)
    override val m3FlagsModalBottomSheetStateRestorationFix = repository.asFlow(DebugPreferences.m3FlagsModalBottomSheetStateRestorationFix)

    init {
        M3Log.setEnabled(m3Log.value)
        app.linksheet.M3Log.setEnabled(m3Log.value)

        lifecycleScope.launch {
            m3Log.collect {
                M3Log.setEnabled(it)
                app.linksheet.M3Log.setEnabled(it)
            }
        }

        bind(lifecycleScope, m3FlagsAnchoredDraggableComponentsStrictOffsetCheck, ComposeMaterial3Flags::isAnchoredDraggableComponentsStrictOffsetCheckEnabled)
        bind(lifecycleScope, m3FlagsAnchoredDraggableComponentsInvalidationFix, ComposeMaterial3Flags::isAnchoredDraggableComponentsInvalidationFixEnabled)
        bind(lifecycleScope, m3FlagsBottomSheetPartiallyExpandedDeterministic, ComposeMaterial3Flags::isBottomSheetPartiallyExpandedDeterministicEnabled)
        bind(lifecycleScope, m3FlagsModalBottomSheetStateRestorationFix, ComposeMaterial3Flags::isModalBottomSheetStateRestorationFixEnabled)
    }

    private fun bind(
        lifecycleScope: LifecycleCoroutineScope,
        flow: StateFlow<Boolean>,
        flagProperty: KMutableProperty0<Boolean>
    ) {
        var flag by flagProperty
        logger.debug { "Setting initial value of ${flagProperty.name} to ${flow.value}" }
        flag = flow.value

        lifecycleScope.launch {
            flow.collect { enabled ->
                logger.debug { "Setting value of ${flagProperty.name} to $enabled" }
                flag = enabled
            }
        }
    }
}
