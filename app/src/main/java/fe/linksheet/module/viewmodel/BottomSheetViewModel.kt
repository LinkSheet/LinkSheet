package fe.linksheet.module.viewmodel


import android.app.Activity
import android.app.Application
import android.app.DownloadManager
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import app.linksheet.api.preference.AppPreferenceRepository
import app.linksheet.feature.app.core.ActivityAppInfo
import app.linksheet.feature.app.core.MetaDataHandler
import app.linksheet.feature.browser.core.Browser
import app.linksheet.feature.browser.usecase.PrivateBrowserUseCase
import app.linksheet.feature.downloader.core.DownloadCheckResult
import app.linksheet.feature.profile.core.ProfileSwitcher
import app.linksheet.mozilla.components.support.utils.SafeIntent
import coil3.ImageLoader
import fe.composekit.extension.getSystemServiceOrThrow
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.composekit.preference.asFunction
import fe.linksheet.R
import fe.linksheet.activity.BottomSheetActivity
import fe.linksheet.activity.bottomsheet.AppInteraction
import fe.linksheet.activity.bottomsheet.ClickModifier
import fe.linksheet.activity.bottomsheet.ClickType
import fe.linksheet.activity.bottomsheet.TapConfig
import fe.linksheet.extension.android.tryStartActivity
import fe.linksheet.module.database.entity.AppSelectionHistory
import fe.linksheet.module.database.entity.PreferredApp
import fe.linksheet.module.preference.app.AppPreferences
import fe.linksheet.module.preference.experiment.ExperimentRepository
import fe.linksheet.module.preference.experiment.Experiments
import fe.linksheet.module.repository.AppSelectionHistoryRepository
import fe.linksheet.module.repository.PreferredAppRepository
import fe.linksheet.module.resolver.IntentResolveResult
import fe.linksheet.module.resolver.IntentResolver
import fe.linksheet.module.resolver.ResolveOptions
import fe.linksheet.module.resolver.SelfIntentUseCase
import fe.linksheet.module.resolver.util.*
import fe.linksheet.module.resolver.workaround.GithubWorkaround
import fe.linksheet.module.viewmodel.base.BaseViewModel
import fe.linksheet.util.intent.StandardIntents
import fe.std.result.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import java.io.File
import java.util.*

class BottomSheetViewModel(
    val context: Application,
    val preferenceRepository: AppPreferenceRepository,
    experimentRepository: ExperimentRepository,
    private val preferredAppRepository: PreferredAppRepository,
    private val appSelectionHistoryRepository: AppSelectionHistoryRepository,
    val profileSwitcher: ProfileSwitcher,
    private val intentResolver: IntentResolver,
    val imageLoader: ImageLoader,
    private val intentLauncher: IntentLauncher,
    private val metaDataHandler: MetaDataHandler,
    private val privateBrowserUseCase: PrivateBrowserUseCase,
    val selfIntentUseCase: SelfIntentUseCase
) : BaseViewModel(preferenceRepository), KoinComponent {
    private val logger = Logger("BottomSheetViewModel")
    val clipboardManager = context.getSystemServiceOrThrow<ClipboardManager>()
    val downloadManager = context.getSystemServiceOrThrow<DownloadManager>()

    val themeAmoled = preferenceRepository.asViewModelState(AppPreferences.themeV2.amoled)
    val hideAfterCopying = preferenceRepository.asFunction(AppPreferences.bottomSheet.actionBar.hideAfterCopying)
    val urlCopiedToast = preferenceRepository.asFunction(AppPreferences.notifications.urlCopiedToast)
    val downloadStartedToast = preferenceRepository.asFunction(AppPreferences.notifications.downloadStartedToast)
    val gridLayout = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.gridLayout)
    val resolveViaToast = preferenceRepository.asViewModelState(AppPreferences.notifications.resolveViaToast)
    val resolveViaFailedToast = preferenceRepository.asViewModelState(AppPreferences.notifications.resolveViaFailedToast)
    val enableActionBar = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.actionBar.enable)
    val enableRequestPrivateBrowsingButton = preferenceRepository.asViewModelState(AppPreferences.browser.enable)
    val showAsReferrer = preferenceRepository.asViewModelState(AppPreferences.privacy.showLinkSheetAsReferrer)
    val hideBottomSheetChoiceButtons = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.hideBottomSheetChoiceButtons)
    val enableIgnoreLibRedirectButton = preferenceRepository.asViewModelState(AppPreferences.libRedirect.enableIgnoreLibRedirectButton)
    val enableOpenExternallyButton = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.actionBar.enableOpenExternallyButton)
    val bottomSheetProfileSwitcher = preferenceRepository.asViewModelState(AppPreferences.profileSwitcher.enable)
    val tapConfigSingle = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.tapConfig.single)
    val tapConfigDouble = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.tapConfig.double)
    val tapConfigLong = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.tapConfig.long)
    val expandOnAppSelect = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.expandOnAppSelect)
    val bottomSheetNativeLabel = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.bottomSheetNativeLabel)
    val expandFully = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.expandFully)
    val doubleTapUrl = preferenceRepository.asViewModelState(AppPreferences.bottomSheet.actionBar.doubleTapUrl)
    val interceptAccidentalTaps = experimentRepository.asViewModelState(Experiments.interceptAccidentalTaps)
    val downloaderEnabled = preferenceRepository.asViewModelState(AppPreferences.downloader.enable)
    val downloaderMode = preferenceRepository.asViewModelState(AppPreferences.downloader.mode)
    val followRedirectsEnabled = preferenceRepository.asViewModelState(AppPreferences.followRedirects.enable)
    val followRedirectsMode = preferenceRepository.asViewModelState(AppPreferences.followRedirects.mode)
    val noBottomSheetStateSave = experimentRepository.asViewModelState(Experiments.noBottomSheetStateSave)
    val appListSelectedIdx = mutableIntStateOf(-1)
    val events = intentResolver.events
    val interactions = intentResolver.interactions

    init {
        logger.debug { "init" }
    }

    private val _resolveResultFlow = MutableStateFlow<BottomSheetState>(BottomSheetState.Pending)
    val resolveResultFlow = _resolveResultFlow.asStateFlow()

    fun warmupAsync() = viewModelScope.launch {
        intentResolver.warmup()
    }

    private val _initialIntent = MutableStateFlow<Intent?>(null)
    val intentFlow = _initialIntent.asStateFlow()

    private val _latestNewIntent = MutableStateFlow<Intent?>(null)
    val latestNewIntentFlow = _latestNewIntent.asStateFlow()

    fun tryEmitIntent(initialIntent: Intent?, latestNewIntent: Intent?) {
        if (initialIntent != null) {
            _initialIntent.tryEmit(initialIntent)
        }

        _latestNewIntent.tryEmit(latestNewIntent)
    }

    fun resolveAsync(intent: SafeIntent, options: ResolveOptions, reset: Boolean = true): Job {
        return viewModelScope.launch(Dispatchers.IO) {
            if (reset) {
                _resolveResultFlow.emit(BottomSheetState.Pending)
            }
            val resolveResult = intentResolver.resolve(intent, options)
            val state = buildBottomSheetState(resolveResult)
            _resolveResultFlow.emit(state)
        }
    }

    private suspend fun buildBottomSheetState(resolveResult: IntentResolveResult): BottomSheetState {
        return when (resolveResult) {
            is IntentResolveResult.Default -> {
                val infoState = buildPrivateBrowsingInfoState(resolveResult)
                BottomSheetState.Default(resolveResult, infoState)
            }
            is IntentResolveResult.IntentParseFailed -> BottomSheetState.IntentParseFailed(resolveResult)
            is IntentResolveResult.IntentResult -> BottomSheetState.IntentResult(resolveResult)
            IntentResolveResult.NoScenarioFound -> BottomSheetState.NoScenarioFound
            is IntentResolveResult.OtherProfile -> BottomSheetState.OtherProfile(resolveResult)
            IntentResolveResult.Pending -> BottomSheetState.Pending
            IntentResolveResult.ResolveUrlFailed -> BottomSheetState.ResolveUrlFailed
            IntentResolveResult.UrlModificationFailed -> BottomSheetState.UrlModificationFailed
            is IntentResolveResult.WebSearch -> BottomSheetState.WebSearch(resolveResult)
        }
    }

    fun startPackageInfoActivity(context: Activity, info: ActivityAppInfo): Boolean {
        val intent = StandardIntents.createAppSettingsIntent(info.packageName)
        return context.tryStartActivity(intent).isSuccess()
    }

    private val Intent.pkgCmp: Pair<String?, ComponentName?>
        get() = component?.let { it.packageName to it } ?: (`package` to null)

    private suspend fun persistSelectedIntent(intent: Intent, always: Boolean) {
        val [packageName, component] = intent.pkgCmp

        if (packageName == null && component == null) {
            logger.error("Passed intent does neither have a package, nor a component, can't persist")
            return
        }

        val host = intent.data!!.host!!.lowercase(Locale.getDefault())
        val app = PreferredApp.new(
            host = host,
            pkg = packageName!!,
            cmp = component,
            always = always
        )

        logger.debug { "Inserting $app" }

        runCatching {
            withContext(Dispatchers.IO) {
                preferredAppRepository.insert(app)
            }
        }.onFailure {
            logger.error("Failed insert", it)
        }

        val historyEntry = AppSelectionHistory(
            host = host,
            packageName = packageName,
            lastUsed = System.currentTimeMillis()
        )

        logger.debug { "Inserting $historyEntry" }

        withContext(Dispatchers.IO) {
            appSelectionHistoryRepository.insert(historyEntry)
        }
    }

    fun startDownload(resources: Resources, uri: String, downloadable: DownloadCheckResult.Downloadable) {
        val path = "${resources.getString(R.string.app_name)}${File.separator}${downloadable.fileName}"

        val request = DownloadManager.Request(uri.toUri())
//            .setTitle(resources.getString(R.string.linksheet_download))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, path)

        downloadManager.enqueue(request)
    }

    suspend fun makeOpenAppIntent(
        info: ActivityAppInfo,
        intent: Intent,
        referrer: Uri?,
        always: Boolean,
        privateBrowsingBrowser: Browser?,
        persist: Boolean,
    ): LaunchIntent {
        // (Hopefully) temporary workaround since Github Mobile doesn't support the releases/latest route (https://github.com/orgs/community/discussions/136120)
        GithubWorkaround.tryFixUri(info.componentName, intent.data)?.let { fixedUri ->
            intent.data = fixedUri
        }

        val launchIntent = intentLauncher.launch(info, intent, referrer, privateBrowsingBrowser)
        if (launchIntent is LaunchMainIntent) {
            return launchIntent
        }

        // Check for intent.data != null to make sure we don't attempt to persist web search intents
        if (persist && privateBrowsingBrowser == null && intent.data != null) {
            persistSelectedIntent(launchIntent.intent, always)
        }

        return launchIntent
    }

    fun ClickType.pickPreference(
        modifier: ClickModifier,
    ): TapConfig {
        if (modifier is ClickModifier.Private || modifier is ClickModifier.Always) {
            return TapConfig.OpenApp
        }

        return when (this) {
            ClickType.Single -> tapConfigSingle
            ClickType.Double -> tapConfigDouble
            ClickType.Long -> tapConfigLong
        }.value
    }

    suspend fun handleClick(
        activity: Activity,
        index: Int,
        isExpanded: Boolean,
        requestExpand: () -> Unit,
        result: Intent,
        referrer: Uri?,
        info: ActivityAppInfo,
        type: ClickType,
        modifier: ClickModifier,
    ): LaunchIntent? {
        val config = type.pickPreference(modifier)
        if (config is TapConfig.OpenApp) {
            return makeOpenAppIntent(
                info = info,
                intent = result,
                referrer = referrer,
                always = modifier is ClickModifier.Always,
                privateBrowsingBrowser = (modifier as? ClickModifier.Private)?.browser,
                persist = modifier !is ClickModifier.Private
            )
        }

        if (config is TapConfig.AlwaysOpenApp) {
            return makeOpenAppIntent(
                info = info,
                intent = result,
                referrer = referrer,
                always = true,
                privateBrowsingBrowser = (modifier as? ClickModifier.Private)?.browser,
                persist = modifier !is ClickModifier.Private
            )
        }

        if (config is TapConfig.OpenSettings) {
            startPackageInfoActivity(activity, info)
            return null
        }

        if (config is TapConfig.SelectItem) {
            appListSelectedIdx.intValue = if (appListSelectedIdx.intValue != index) index else -1
            if (appListSelectedIdx.intValue != -1 && !isExpanded && expandOnAppSelect.value) {
                requestExpand()
            }

            return null
        }

        return null
    }

    suspend fun handle(
        activity: BottomSheetActivity,
        state: BottomSheetState.Default,
        interaction: AppInteraction,
        expanded: Boolean,
        requestExpand: () -> Unit
    ): LaunchIntent? {
        val info = interaction.info ?: return null
        if (interaction is AppInteraction.Click) {
            return handleClick(
                activity = activity,
                index = interaction.index,
                isExpanded = expanded,
                requestExpand = requestExpand,
                result = state.result.intent,
                referrer = state.result.referrer,
                info = info,
                type = interaction.type,
                modifier = interaction.modifier
            )
        }

        if (interaction is AppInteraction.ChoiceButton || interaction is AppInteraction.PreferredAppChoiceButton) {
            val modifier = interaction.modifier
            return makeOpenAppIntent(
                info = info,
                intent = state.result.intent,
                referrer = state.result.referrer,
                always = modifier is ClickModifier.Always,
                privateBrowsingBrowser = (modifier as? ClickModifier.Private)?.browser,
                persist = modifier !is ClickModifier.Private
            )
        }

        return null
    }

    suspend fun maybeHandleResult(state: BottomSheetState?): Launchable? {
        return when (state) {
            is BottomSheetState.Default if state.result.hasAutoLaunchApp && state.result.app != null -> {
                makeOpenAppIntent(
                    state.result.app,
                    state.result.intent,
                    state.result.referrer,
                    state.result.isRegularPreferredApp,
                    null,
                    false
                )
            }

            is BottomSheetState.IntentResult -> LaunchRawIntent(state.result.intent)
            is BottomSheetState.OtherProfile -> {
                profileSwitcher.getProfiles()?.singleOrNull()?.let {
                    LaunchOtherProfileIntent(it, state.result.url.toString())
                }
            }

            else -> null
        }
    }

    suspend fun buildPrivateBrowsingInfoState(resolveResult: IntentResolveResult.Default): PrivateBrowsingInfoState {
        val hasUri = resolveResult.uri != null
        if (!enableRequestPrivateBrowsingButton.value || !hasUri) return PrivateBrowsingInfoState(emptyMap())
        val allApps = resolveResult.resolved + resolveResult.filteredItem
        val map = mutableMapOf<ActivityAppInfo, Browser>()
        for (info in allApps) {
            if (info == null) continue
            val browser = privateBrowserUseCase.isAllowedKnownBrowser(info.componentName, true) ?: continue
            map[info] = browser
        }
        return PrivateBrowsingInfoState(map)
    }

    fun getMetaData(activity: Activity): Bundle? {
        return metaDataHandler.getMetaData(activity)
    }
}

// Need to wrap resolver results since Default needs private browsing state infos which are not a resolver concern
// TODO: Clean this up by not embedding result and instead copying props of each IntentResolveState?
sealed interface BottomSheetState {
    data object Pending : BottomSheetState
    data class WebSearch(val result: IntentResolveResult.WebSearch) : BottomSheetState
    class IntentResult(val result: IntentResolveResult.IntentResult) : BottomSheetState
    class OtherProfile(val result: IntentResolveResult.OtherProfile) : BottomSheetState
    class Default(val result: IntentResolveResult.Default, val privateBrowsingInfoState: PrivateBrowsingInfoState) : BottomSheetState
    data class IntentParseFailed(val result: IntentResolveResult.IntentParseFailed) : BottomSheetState
    data object UrlModificationFailed : BottomSheetState
    data object ResolveUrlFailed : BottomSheetState
    data object NoScenarioFound : BottomSheetState
}

@JvmInline
value class PrivateBrowsingInfoState(private val map: Map<ActivityAppInfo, Browser>) {
    fun getBrowser(activityAppInfo: ActivityAppInfo): Browser? {
        return map[activityAppInfo]
    }
}
