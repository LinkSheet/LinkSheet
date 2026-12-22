package fe.linksheet.composable.page.home

import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import app.linksheet.compose.theme.HeadlineAlmostLargeStyle
import app.linksheet.feature.wiki.navigation.MarkdownViewerRoute
import app.linksheet.util.buildconfig.BuildType
import app.linksheet.util.buildconfig.StaticBuildInfo
import fe.composekit.component.ContentType
import fe.composekit.component.list.column.SaneLazyColumnLayout
import fe.composekit.lifecycle.collectRefreshableAsStateWithLifecycle
import fe.composekit.preference.collectAsStateWithLifecycle
import fe.linksheet.R
import fe.linksheet.composable.page.home.card.HomeCardSpacing
import fe.linksheet.composable.page.home.card.NightlyExperimentsCard
import fe.linksheet.composable.page.home.card.OpenCopiedLink
import fe.linksheet.composable.page.home.card.SettingsCard
import fe.linksheet.composable.page.home.card.cardItem
import fe.linksheet.composable.page.home.card.compat.MiuiCompatCardWrapper
import fe.linksheet.composable.page.home.card.news.ChangelogCard
import fe.linksheet.composable.page.home.card.news.ExperimentUpdatedCard
import fe.linksheet.composable.page.home.card.status.StatusCardWrapper
import fe.linksheet.composable.page.settings.SettingsRouteData
import fe.linksheet.composable.page.settings.settingsItems
import fe.linksheet.extension.android.showToast
import fe.linksheet.module.viewmodel.MainViewModel
import fe.linksheet.module.viewmodel.SettingsViewModel
import fe.linksheet.usecase.ClipboardState
import fe.linksheet.util.LinkSheet
import fe.linksheet.util.buildconfig.LinkSheetAppConfig
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainRoute(
    navController: NavHostController,
    viewModel: MainViewModel = koinActivityViewModel(),
    settingsViewModel: SettingsViewModel = koinViewModel(),
) {
    val clipboardContent by viewModel.clipboardUseCase.contentFlow.collectAsStateWithLifecycle()
//    val newShizuku by viewModel.shizukuEnabled.collectAsStateWithLifecycle()
    val newDefaultsDismissed by viewModel.newDefaultsDismissed.collectAsStateWithLifecycle()
    val changelogDismissed by viewModel.changelogUseCase.showChangelog.collectAsStateWithLifecycle(
        initialValue = true
    )

    val showMiuiAlert by viewModel.showMiuiAlert.collectRefreshableAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
        initialValue = false
    )

    val defaultBrowser by viewModel.defaultBrowser.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
        initialValue = true
    )

    val devMode by settingsViewModel.devModeEnabled.collectAsStateWithLifecycle()
    val newShizuku by settingsViewModel.newShizuku.collectAsStateWithLifecycle()
    val scenario by settingsViewModel.scenario.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val settingsSection1 = remember(newShizuku, scenario) {
        SettingsRouteData.section1(newShizuku, scenario)
    }
    var settingsExpanded by rememberSaveable { mutableStateOf(false) }

    val activity = LocalActivity.current
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = {})
        }
    ) { padding ->
        SaneLazyColumnLayout(padding = padding) {
            item(key = R.string.app_name, contentType = ContentType.TextItem) {
                Text(
                    modifier = Modifier,
                    text = stringResource(id = R.string.app_name),
                    style = HeadlineAlmostLargeStyle
                )
//                Text(
//                    modifier = Modifier,
//                    text = stringResource(R.string.app_name),
//                    fontFamily = HkGroteskFontFamily,
//                    fontWeight = FontWeight.SemiBold,
//                    fontSize = 30.sp,
//                )
            }

            item(key = R.string.thanks_for_donating, contentType = ContentType.TextItem) {
                if (!LinkSheetAppConfig.showDonationBanner()) {
                    Text(text = stringResource(id = R.string.thanks_for_donating))
                } else if (!StaticBuildInfo.IsDebug) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (viewModel.debugMenu.enabled) {
                cardItem(key = "debug_menu") {
                    viewModel.debugMenu.SlotContent(navigate = navController::navigate)
                }
            }

            cardItem(key = R.string.settings_main_setup_success__title_linksheet_setup_success) {
                StatusCardWrapper(
                    isDefaultBrowser = defaultBrowser,
                    launchIntent = { viewModel.launchIntent(activity, it) },
                    updateDefaultBrowser = {}
                )
            }

            if (showMiuiAlert) {
                MiuiCompatCardWrapper(
                    navigate = navController::navigate,
                    onClick = {
                        coroutineScope.launch {
                            if (!viewModel.updateMiuiAutoStartAppOp(activity)) {
                                activity?.showToast(
                                    textId = R.string.settings_main_miui_compat__text_request_failed,
                                    duration = Toast.LENGTH_LONG
                                )
                            }
                        }
                    }
                )
            }

            cardItem(key = R.string.settings) {
                SettingsCard(expanded = settingsExpanded, onExpandedChange = { settingsExpanded = it })
            }

            if (settingsExpanded) {
                item(key = "settings_spacer", contentType = ContentType.Spacer) {
                    Spacer(modifier = Modifier.height(HomeCardSpacing))
                }

                settingsItems(
                    section1 = settingsSection1,
                    devMode = devMode,
                    currentLocale = settingsViewModel.currentLocale,
                    navigate = navController::navigate,
                    navigateNew = navController::navigate
                )
            }

            if (StaticBuildInfo.isType(BuildType.Debug, BuildType.Nightly)) {
                cardItem(key = R.string.nightly_experiments_card) {
                    NightlyExperimentsCard(navigate = { navController.navigate(it) })
                }
            }

//            if (newShizuku) {
//                item {
//                    ShizukuCard(
//                        activity = activity!!,
//                        useCase = viewModel.shizukuStatusUseCase,
//                        selectManager = { navController.navigate(ShizukuManagerRoute) },
//                    )
//                }
//            }

            if (!newDefaultsDismissed) {
                cardItem(key = R.string.settings_main_experiment_news__title_experiment_state_updated) {
                    ExperimentUpdatedCard(
                        onClick = {
                            navController.navigate(MarkdownViewerRoute(LinkSheet.WikiExperiments))
                        },
                        onDismiss = {
                            viewModel.newDefaultsDismissed(true)
                        }
                    )
                }
            }

            if (!changelogDismissed && StaticBuildInfo.CurrentType == BuildType.Debug) {
                cardItem(key = R.string.settings_main_changelog__title_changelog) {
                    ChangelogCard(
                        version = viewModel.changelogUseCase.version,
                        onClick = {
//                            navController.navigate(MarkdownViewerRoute(LinkSheet.WikiExperiments))
                        },
                        onDismiss = {
                            viewModel.changelogUseCase.dismiss()
                        }
                    )
                }
            }

            if (clipboardContent is ClipboardState.Content) {
                cardItem(key = R.string.open_copied_link) {
                    OpenCopiedLink(
                        uri = (clipboardContent as? ClipboardState.Content)!!.content,
                        navigate = { navController.navigate(it) }
                    )
                }
            }
        }
    }
}
