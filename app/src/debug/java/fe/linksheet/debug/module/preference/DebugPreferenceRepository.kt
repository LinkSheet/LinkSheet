package fe.linksheet.debug.module.preference

import android.content.Context
import fe.android.preference.helper.PreferenceDefinition
import fe.composekit.preference.FlowPreferenceRepository

class DebugPreferenceRepository(val context: Context) : FlowPreferenceRepository(context, "debug") {
}

object DebugPreferences : PreferenceDefinition() {
    val drawBorders = boolean("draw_borders", default = false)
    val bottomSheetLog = boolean("bottom_sheet_log", default = false)
    val m3Log = boolean("m3_log", default = false)
    val m3FlagsAnchoredDraggableComponentsStrictOffsetCheck = boolean("m3_flags_anchored_draggable_components_strict_offset_check", default = true)
    val m3FlagsAnchoredDraggableComponentsInvalidationFix = boolean("m3_flags_anchored_draggable_components_invalidation_fix", default = true)
    // Set to true to so we always have a partial expanded state, otherwise bottom sheet cuts off always/once buttons for small app lists (e.g. one app)
    val m3FlagsBottomSheetPartiallyExpandedDeterministic = boolean("m3_flags_bottom_sheet_partially_expanded_deterministic", default = false)
    // Set to true so .show() is always called, otherwise sheet will not properly show up in cases where first
    // frame already shows the app list (due to the processing being either very fast or a proving a cached? result),
    // since the app list is not intrinsically measurable
    val m3FlagsModalBottomSheetStateRestorationFix = boolean("m3_flags_modal_bottom_sheet_state_restoration_fix", default = false)

    init {
        finalize()
    }
}
