package fe.linksheet.module.preference.experiment

import fe.android.preference.helper.Preference
import fe.android.preference.helper.PreferenceDefinition
import fe.composekit.preference.ViewModelStatePreference

object Experiments : PreferenceDefinition(
    "experiment_drop_categories",
    "experiment_share_allow_custom_share_extras",
    "experiment_share_check_all_extras",
    "experiment_new_query_manager",
    "experiment_url_bar",
    "experiment_url_bar_switch_profile",
    "experiment_ui_overhaul",
    "experiment_edit_clipboard",
    "experiment_url_bar_preview",
    "experiment_url_bar_preview_skip_browser",
    "experiment_hide_referrer_from_sheet",
    "experiment_expressive_loading_sheet",
    "experiment_impr_btm_sheet_url_double_tap",
    "experiment_impr_btm_sheet_expand_fully",
    "experiment_improved_bottom_sheet_auto_launch_single_browser",
    "experiment_manual_follow_redirects",
    "experiment_aggressive_follow_redirects",
    "experiment_disable_log_persistence",
    "experiment_bottom_sheet_expand_fix"
) {
    val interceptAccidentalTaps = boolean(key = "experiment_intercept_accidental_taps", default = true)
    val libRedirectJsEngine = boolean(key = "experiment_enable_libredirect_js_engine")
    val enableAnalytics = boolean(key = "experiment_enable_analytics", default = false)
    val noBottomSheetStateSave = boolean(key = "experiment_no_bottom_sheet_state_save")
    val linkEngine = boolean(key = "experiment_link_engine")
    val newVlh = boolean(key = "experiment_new_vlh", default = true)
    val mergeWithPreferred = boolean(key = "experiment_vlh_merge_with_preferred", default = false)
    val newShizuku = boolean(key = "experiment_new_shizuku", default = true)
    val scenario = boolean(key = "experiment_scenario")
    val libRedirectCustomInstances = boolean(key = "libredirect_custom_instances", default = true)
    val parseTextUrlsToHttps = boolean(key = "experiment_intent_parse_urls_https_default", default = true)
    val extractUrlFromClipboard = boolean(key = "experiment_extract_url_from_clipboard", default = false)
    val clearUrlsSkipUnchanged = boolean(key = "experiment_clear_urls_skip_unchanged", default = true)

    val experiments = listOf(
        group(
            name = "improved_bottom_sheet",
            displayName = "Bottom sheet",
            experiment("Ignore accidental taps while sheet is animating", interceptAccidentalTaps),
            experiment("Disable bottom sheet state save", noBottomSheetStateSave),
        ),
        group(
            name = "link_engine",
            displayName = "Link engine",
            experiment("Use LinkEngine", linkEngine)
        ),
        group(
            name = "new_vlh",
            displayName = "New verified link handlers page",
            experiment("Enable new VLH page", newVlh),
            experiment("Display preferred apps without declared hosts", mergeWithPreferred)
        ),
        group(
            name = "libredirect",
            displayName = "LibRedirect",
            experiment("QuickJS engine", libRedirectJsEngine),
            experiment("Custom instances", libRedirectCustomInstances)
        ),
        group(
            name = "shizuku",
            displayName = "Shizuku",
            experiment("Enable Shizuku", newShizuku)
        ),
        group(
            name = "other",
            displayName = "Other",
            experiment(
                "Parse URLs in text to https by default instead of http",
                parseTextUrlsToHttps
            ),
            experiment(
                "Extract URL from clipboard content instead of requiring clipboard content to be an URL",
                extractUrlFromClipboard
            )
        ),
        group(
            name = "clearurls",
            displayName = "ClearURLs",
            experiment(
                "Don't rebuild URLs if no modifications have been made",
                clearUrlsSkipUnchanged
            )
        )
    )

    // TODO: Enforce type
    init {
        enableAnalytics.migrate { repository, _ -> repository.put(enableAnalytics, false) }
        finalize()
    }

    fun getActive(repository: ExperimentRepository): List<String> {
        val active = mutableListOf<String>()

        for ((key, pref) in all) {
            if (pref is Preference.Boolean && repository.get(pref)) active.add(key)
        }

        return active
    }
}

private fun group(
    name: String,
    displayName: String,
    vararg experiments: ExperimentPreference
): ExperimentGroup {
    val group = ExperimentGroup(name, displayName)
    for (preference in experiments) {
        group.addPreference(preference)
    }

    return group
}

private fun experiment(displayName: String, experiment: Preference.Boolean): ExperimentPreference {
    return ExperimentPreference(displayName, experiment)
}


class ExperimentGroup(val name: String, val displayName: String = "Experiment $name") {
    private val _preferences = mutableListOf<ExperimentPreference>()
    val preferences: List<ExperimentPreference> = _preferences

    fun addPreference(preference: ExperimentPreference) {
        _preferences.add(preference)
    }

    val defaultValues: Map<String, Boolean> by lazy { _preferences.associate { it.preference.key to it.preference.default } }

    fun asState(repository: ExperimentRepository): Map<String, ViewModelStatePreference<Boolean, Boolean, Preference.Default<Boolean>>> {
        return _preferences.associate { preference ->
            preference.preference.key to repository.asViewModelState(
                preference.preference
            )
        }
    }

    val hidden: Boolean = false
    fun isVisible(repository: ExperimentRepository): Boolean {
        return !hidden || repository.hasExperiment(defaultValues.keys)
    }
}

data class ExperimentPreference(val displayName: String, val preference: Preference.Boolean)
