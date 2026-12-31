package fe.linksheet.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.linksheet.compose.debug.LocalUiDebug
import app.linksheet.compose.debugBorder
import app.linksheet.compose.extension.collectOnIO
import app.linksheet.feature.downloader.core.DownloaderMode
import app.linksheet.feature.libredirect.database.entity.LibRedirectDefault
import app.linksheet.feature.profile.core.CrossProfileAppsCompat
import app.linksheet.feature.profile.core.routeToWork
import app.linksheet.feature.profile.core.switchTo
import app.linksheet.m3sheet.androidx.compose.material3_1_5_0_rc01.ComposeMaterial3Flags
import app.linksheet.mozilla.components.support.utils.toSafeIntent
import fe.android.compose.extension.thenIf
import fe.composekit.extension.setText
import fe.composekit.intent.toDebugString
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.composekit.preference.collectAsStateWithLifecycle
import fe.linksheet.R
import fe.linksheet.Validator
import fe.linksheet.activity.bottomsheet.*
import fe.linksheet.activity.bottomsheet.compat.m3fix.M3FixModalBottomSheet
import fe.linksheet.activity.bottomsheet.compat.m3fix.rememberM3FixModalBottomSheetState
import fe.linksheet.activity.bottomsheet.content.failure.FailureSheetContentWrapper
import fe.linksheet.activity.bottomsheet.content.pending.LoadingIndicatorWrapper
import fe.linksheet.composable.ui.AppTheme
import fe.linksheet.extension.android.showToast
import fe.linksheet.extension.android.showToastSuspending
import fe.linksheet.module.preference.app.AppPreferences
import fe.linksheet.module.resolver.*
import fe.linksheet.module.resolver.util.LaunchIntent
import fe.linksheet.module.resolver.util.LaunchOtherProfileIntent
import fe.linksheet.module.resolver.util.Launchable
import fe.linksheet.module.viewmodel.BottomSheetState
import fe.linksheet.module.viewmodel.BottomSheetViewModel
import fe.linksheet.util.intent.Intents
import fe.linksheet.util.intent.StandardIntents
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import app.linksheet.compose.R as CommonR

//import relocated.androidx.compose.material3.SheetValue
//import relocated.androidx.compose.material3.rememberModalBottomSheetState

// Must not be moved or renamed since LinkSheetCompat hardcodes the package/name
class BottomSheetActivity : BaseComponentActivity(), KoinComponent {
    private val logger = Logger("BottomSheetActivity")
    private val viewModel by viewModel<BottomSheetViewModel>()

    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        logger.debug { "Received result code ${result.resultCode}; data=${result.data?.toDebugString()}" }
        // Apps may "refuse" to handle an intent and return back to LinkSheet instantly, show a toast in that case
        // TODO: Fix
//        if (result.resultCode == RESULT_OK) {
//            finish()
//        } else {
//            showToast(
//                textId = R.string.bottom_sheet__event_app_refusal,
//                duration = Toast.LENGTH_LONG,
//            )
//        }
    }
    private val launchHandler = LaunchHandler(launcher)

    private val editorLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK || result.data == null) return@registerForActivityResult

        val intent = result.data
            ?.getStringExtra(TextEditorActivity.EXTRA_TEXT)
            ?.toUri()
            ?.let { StandardIntents.createSelfIntent(it) }

        onNewIntent(intent!!)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (routeToWork(intent)) return
        // Set to true to so we always have a partial expanded state, otherwise bottom sheet cuts off always/once buttons for small app lists (e.g. one app)
        ComposeMaterial3Flags.isBottomSheetPartiallyExpandedDeterministicEnabled = false
        // Set to true so .show() is always called, otherwise sheet will not properly show up in cases where first
        // frame already shows the app list (due to the processing being either very fast or a proving a cached? result),
        // since the app list is not intrinsically measurable
        ComposeMaterial3Flags.isModalBottomSheetStateRestorationFixEnabled = false

        window.decorView.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            logger.debug { "Activity window size: ${view.width}x${view.height}" }
        }

        lifecycleScope.launch {
            viewModel.resolveResultFlow
                .flowWithLifecycle(lifecycle, Lifecycle.State.STARTED)
                .mapNotNull(viewModel::maybeHandleResult)
                .collectLatest(::handleLaunch)
        }

        lifecycleScope.launch {
            viewModel.warmupAsync()
        }

        setInitialIntent(intent)
        setContent(edgeToEdge = true) {
            AppTheme {
                Wrapper()
            }
        }
    }

    @Composable
    private fun Wrapper() {
        val event by viewModel.events.collectOnIO()
        val interaction by viewModel.interactions.collectOnIO()

        val resolveResult by viewModel.resolveResultFlow.collectAsStateWithLifecycle()
        val currentIntent by viewModel.intentFlow.collectAsStateWithLifecycle()

        val coroutineScope = rememberCoroutineScope()
        val sheetState = rememberM3FixModalBottomSheetState()
//        val sheetState = rememberModalBottomSheetState(
////            confirmValueChange = {
////                if(it == SheetValue.Hidden) true else true
////            }
//        )

        LaunchedEffect(key1 = resolveResult) {
            val expand = resolveResult != BottomSheetState.Pending
            logger.debug { "Resolve result: $resolveResult, will expand=$expand" }
            if (expand) {
                // Need to do this in a separate effect as otherwise the preview image seems to mess up the layout-ing
                if (viewModel.expandFully.value) {
                    sheetState.expand()
                } else {
                    sheetState.partialExpand()
                }
            }
        }

        LaunchedEffect(key1 = interaction) {
            logger.debug {
                "Interaction=$interaction, isClear=${interaction == ResolverInteraction.Clear}, " +
                    "isInitialized=${interaction == ResolverInteraction.Initialized}"
            }
            if (resolveResult == BottomSheetState.Pending && interaction != ResolverInteraction.Initialized) {
                // Request resize on interaction change to accommodate interaction UI
                sheetState.expand()
            }
        }

        LaunchedEffect(key1 = event) {
            logger.debug { "Latest event: $event" }
        }

        val controller = remember {
            DefaultBottomSheetStateController(
                dispatch = { interaction ->
                    logger.debug { "Received interaction $interaction" }
                    handleInteraction(
                        interaction = interaction,
                        resolveResult = resolveResult,
                        isExpanded = sheetState.isExpanded(),
                        expandSheet = {
                            coroutineScope.launch { sheetState.expand() }
                        },
                        hideSheet = {
                            coroutineScope.launch { sheetState.hide() }
                        }
                    )
                },
            )
        }

        val themeAmoled by viewModel.themeAmoled.collectAsStateWithLifecycle()
        val interceptAccidentalTaps by viewModel.interceptAccidentalTaps.collectAsStateWithLifecycle()
        val bottomSheetLog by LocalUiDebug.current.bottomSheetLog.collectAsStateWithLifecycle()
        val debug by LocalUiDebug.current.drawBorders.collectAsStateWithLifecycle()
        M3FixModalBottomSheet(
            contentModifier = Modifier
                .interceptTaps(sheetState, interceptAccidentalTaps)
                .debugBorder(debug, 1.dp, Color.Red)
                .thenIf(bottomSheetLog) { modifier ->
                    modifier.onPlaced {
                        logger.debug { "Bottom sheet placed; size=${it.size}, parent coords=${it.parentCoordinates?.size}" }
                    }
                },
            debug = debug,
            // TODO: Replace with pref
            isBlackTheme = themeAmoled,
            sheetState = sheetState,
            shape = RoundedCornerShape(
                topStart = 22.0.dp,
                topEnd = 22.0.dp,
                bottomEnd = 0.0.dp,
                bottomStart = 0.0.dp
            ),
            hide = {
                finish()
            },
            sheetContent = { modifier ->
                if (bottomSheetLog) {
                    SideEffect {
                        logger.debug { "Sheet content for result=$resolveResult, event=$event, interaction=$interaction" }
                    }
                }
                SheetContent(
                    state = resolveResult,
                    modifier = modifier,
                    event = event,
                    interaction = interaction,
                    controller = controller
                )
            }
        )
    }

    @Composable
    private fun SheetContent(
        state: BottomSheetState,
        modifier: Modifier,
        event: ResolveEvent,
        interaction: ResolverInteraction,
        controller: BottomSheetStateController,
    ) {
        when (state) {
            is BottomSheetState.Pending -> {
                LoadingIndicatorWrapper(
                    modifier = modifier,
                    event = event,
                    interaction = interaction,
                )
            }

            is BottomSheetState.Default -> {
                val enableIgnoreLibRedirectButton by viewModel.enableIgnoreLibRedirectButton.collectAsStateWithLifecycle()
                val bottomSheetProfileSwitcher by viewModel.bottomSheetProfileSwitcher.collectAsStateWithLifecycle()
                val bottomSheetNativeLabel by viewModel.bottomSheetNativeLabel.collectAsStateWithLifecycle()
                val gridLayout by viewModel.gridLayout.collectAsStateWithLifecycle()
                val enableActionBar by viewModel.enableActionBar.collectAsStateWithLifecycle()
                val hideBottomSheetChoiceButtons by viewModel.hideBottomSheetChoiceButtons.collectAsStateWithLifecycle()
                val alwaysShowPackageName by viewModel.alwaysShowPackageName.collectAsStateWithLifecycle()
                val followRedirectsEnabled by viewModel.followRedirectsEnabled.collectAsStateWithLifecycle()
                val followRedirectsMode by viewModel.followRedirectsMode.collectAsStateWithLifecycle()
                val downloaderEnable by viewModel.downloaderEnabled.collectAsStateWithLifecycle()
                val downloaderMode by viewModel.downloaderMode.collectAsStateWithLifecycle()
                val doubleTapUrl by viewModel.doubleTapUrl.collectAsStateWithLifecycle()
                val enableOpenExternallyButton by viewModel.enableOpenExternallyButton.collectAsStateWithLifecycle()

                BottomSheetApps(
                    modifier = modifier,
                    state = state,
                    imageLoader = viewModel.imageLoader,
                    enableDownloader = downloaderEnable,
                    enableIgnoreLibRedirectButton = enableIgnoreLibRedirectButton,
                    enableOpenExternallyButton = enableOpenExternallyButton,
                    profiles = if (bottomSheetProfileSwitcher) viewModel.profileSwitcher.getProfiles() else null,
                    enableManualRedirect = followRedirectsEnabled && followRedirectsMode == FollowRedirectsMode.Manual,
                    enableManualDownload = downloaderEnable && downloaderMode == DownloaderMode.Manual,
                    bottomSheetNativeLabel = bottomSheetNativeLabel,
                    gridLayout = gridLayout,
                    appListSelectedIdx = viewModel.appListSelectedIdx.intValue,
                    controller = controller,
                    showPackage = alwaysShowPackageName,
                    enableActionBar = enableActionBar,
                    hideBottomSheetChoiceButtons = hideBottomSheetChoiceButtons,
                    urlCardDoubleTap = doubleTapUrl
                )
            }

            is BottomSheetState.IntentParseFailed -> {
                FailureSheetContentWrapper(
                    modifier = modifier,
                    exception = state.result.exception,
                    onShareClick = {},
                    onCopyClick = {},
                    onSearchClick = {

                    }
                )
            }


            is BottomSheetState.ResolveUrlFailed, is BottomSheetState.UrlModificationFailed -> {}
            is BottomSheetState.WebSearch -> {}
            BottomSheetState.NoScenarioFound -> {}
            else -> {}
        }
    }

    private fun handleInteraction(
        interaction: BottomSheetInteraction,
        resolveResult: BottomSheetState,
        isExpanded: Boolean,
        expandSheet: () -> Unit,
        hideSheet: () -> Job
    ) {
        when (interaction) {
            is AppInteraction -> {
                lifecycleScope.launch {
                    if (interaction.info == null) {
                        showToast(R.string.something_went_wrong, Toast.LENGTH_SHORT)
                    } else {
                        (resolveResult as? BottomSheetState.Default)
                            ?.let { viewModel.handle(this@BottomSheetActivity, it, interaction, isExpanded, expandSheet) }
                            ?.let { handleLaunch(it) }
                    }
                }
            }

            is BottomSheetInteraction.SwitchProfile -> {
                hideAndFinish(hideSheet)
                viewModel.profileSwitcher.switchTo<BottomSheetActivity>(interaction.crossProfile, interaction.uri, this)
            }

            is BottomSheetInteraction.ManualRedirect -> {
                val intent = StandardIntents.createSelfIntent(
                    uri = interaction.uri.toUri(),
                    extras = Bundle().apply {
                        putBoolean(ImprovedIntentResolver.IntentKeyResolveRedirects, true)
                    }
                )
                onNewIntent(intent)
            }

            is BottomSheetInteraction.ManualDownload -> {
                val intent = StandardIntents.createSelfIntent(
                    uri = interaction.uri.toUri(),
                    extras = Bundle().apply {
                        putBoolean(ImprovedIntentResolver.IntentKeyDownloader, true)
                    }
                )
                onNewIntent(intent)
            }

            is BottomSheetInteraction.IgnoreLibRedirect -> {
                val intent = StandardIntents.createSelfIntent(
                    uri = interaction.result.originalUri,
                    extras = Bundle().apply {
                        putBoolean(LibRedirectDefault.IgnoreIntentKey, true)
                    }
                )
                onNewIntent(intent)
            }

            is BottomSheetInteraction.OpenExternally -> {
                val selfIntent = viewModel.selfIntentUseCase.buildOpenExternallyIntent(interaction.intent)
                onNewIntent(selfIntent)
            }

            is BottomSheetInteraction.CopyUrl -> {
                val clipboardLabel = resources.getString(CommonR.string.generic__text_url)
                viewModel.clipboardManager.setText(clipboardLabel, interaction.uri)
                if (viewModel.urlCopiedToast()) {
                    showToast(R.string.url_copied, Toast.LENGTH_SHORT)
                }

                if (viewModel.hideAfterCopying()) {
                    hideAndFinish(hideSheet)
                }
            }

            is BottomSheetInteraction.StartDownload -> {
                viewModel.startDownload(resources, interaction.uri, interaction.downloadable)
                if (viewModel.downloadStartedToast()) {
                    showToast(R.string.download_started, Toast.LENGTH_SHORT)
                }

                if (viewModel.hideAfterCopying()) {
                    hideAndFinish(hideSheet)
                }
            }

            is BottomSheetInteraction.ShareUrl -> {
                hideAndFinish(hideSheet)
                startActivity(Intent.createChooser(Intents.createShareUriIntent(interaction.uri), null))
            }

            is BottomSheetInteraction.Edit -> {
                val intent = TextEditorActivity.buildIntent(
                    interaction.uri,
                    TextEditorActivity.ExtraSource.BottomSheet,
                    Validator.WebUriTextValidator
                )
                editorLauncher.launch(intent)
            }
        }
    }

    private suspend fun handleLaunch(intent: Launchable) {
        when (intent) {
            is LaunchOtherProfileIntent -> {
                finish()
                viewModel.profileSwitcher.switchTo<BottomSheetActivity>(intent.profile, intent.url, this)
            }
            is LaunchIntent -> {
                logger.debug { "Trying to launch ${intent.intent.toDebugString()}" }
                val result = launchHandler.start(intent.intent)
                if (result !is LaunchFailure) {
                    finish()
                    return
                }

                logger.error("Launch failed: $result", result.ex)
                val textId = when (result) {
                    is LaunchResult.Illegal -> R.string.bottom_sheet__text_launch_illegal
                    is LaunchResult.NotAllowed -> R.string.bottom_sheet__text_launch_not_allowed
                    is LaunchResult.Other -> R.string.bottom_sheet__text_launch_failure_other
                    is LaunchResult.Unknown -> R.string.bottom_sheet__text_launch_failure_unknown
                    is LaunchResult.NotFound -> R.string.resolve_activity_failure
                }

                showToastSuspending(textId)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        logger.debug { "onStop" }
    }

    override fun onResume() {
        super.onResume()
        logger.debug { "onResume" }
    }

    override fun onPause() {
        super.onPause()
        logger.debug { "onPause" }
    }

    private fun routeToWork(intent: Intent): Boolean {
        val domains = viewModel.preferenceRepository.get(AppPreferences.profileSwitcher.workDomains)
        return !domains.isNullOrBlank() && get<CrossProfileAppsCompat>().routeToWork(this, intent, domains)
    }

    fun setInitialIntent(intent: Intent) {
        logger.debug { "setInitialIntent: ${intent.toDebugString()}" }
        viewModel.tryEmitIntent(intent, null)

        val options = ResolveOptions(referrer, viewModel.getMetaData(this))
        viewModel.resolveAsync(intent.toSafeIntent(), options)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (routeToWork(intent)) return
        logger.debug { "onNewIntent: ${intent.toDebugString()}" }

        viewModel.tryEmitIntent(null, intent)

        val options = ResolveOptions(referrer, viewModel.getMetaData(this))
        viewModel.resolveAsync(intent.toSafeIntent(), options)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (!viewModel.noBottomSheetStateSave.value) {
            super.onSaveInstanceState(outState)
        }
    }
}
