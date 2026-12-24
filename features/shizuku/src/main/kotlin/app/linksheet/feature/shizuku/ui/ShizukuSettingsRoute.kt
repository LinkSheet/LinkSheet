package app.linksheet.feature.shizuku.ui

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.InfoText
import app.linksheet.compose.list.item.PreferenceDividedSwitchListItem
import app.linksheet.compose.list.item.PreferenceSwitchListItem
import app.linksheet.compose.page.SaneScaffoldSettingsPage
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.compose.theme.LocalSuccessColors
import app.linksheet.feature.app.core.AppInfo
import app.linksheet.feature.shizuku.R
import app.linksheet.feature.shizuku.navigation.ShizukuManagerRoute
import app.linksheet.feature.shizuku.service.ShizukuStatus
import app.linksheet.feature.shizuku.viewmodel.ShizukuSettingsViewModel
import fe.android.compose.extension.enabled
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.CommonDefaults
import fe.composekit.component.ContentType
import fe.composekit.component.PreviewThemeNew
import fe.composekit.component.card.AlertCard
import fe.composekit.component.card.AlertCardDefaults
import fe.composekit.component.list.column.SaneLazyColumnDefaults
import fe.composekit.component.list.column.group.horizontalDividerItem
import fe.composekit.component.list.column.group.spacerItem
import fe.composekit.component.list.column.shape.ShapeListItem
import fe.composekit.component.list.item.EnabledContent
import fe.composekit.component.list.item.toEnabledContentSet
import fe.composekit.core.AndroidVersion
import fe.composekit.layout.column.SaneLazyListScope
import fe.composekit.preference.BooleanVmPref
import fe.composekit.preference.FakePreferences
import fe.composekit.preference.collectAsStateWithLifecycle
import fe.composekit.route.Route
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import app.linksheet.compose.R as CommonR

@Composable
fun ShizukuSettingsRoute(
    onBackPressed: () -> Unit,
    navigate: (Route) -> Unit,
    viewModel: ShizukuSettingsViewModel = koinViewModel(),
) {
    val activity = LocalActivity.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val status by viewModel.statusUseCase.statusFlow.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED
    )
    val selectedManagerAppInfo by viewModel.managerAppInfo.collectAsStateWithLifecycle()

    // TODO: Having status and selectedManagerAppInfo makes it possible to produce inconsistent states, should be refactored somehow
    ShizukuSettingsRouteInternal(
        onBackPressed = onBackPressed,
        status = status,
        openWeb = { viewModel.statusUseCase.openShizukuWeb(activity) },
        openManager = { viewModel.statusUseCase.startManager(activity) },
        selectManager = { navigate(ShizukuManagerRoute) },
        requestPermission = viewModel.statusUseCase::requestPermission,
        resetAppLinks = {
            viewModel.enqueueResetAppLinks {
                coroutineScope.launch {
                    Toast.makeText(
                        context,
                        R.string.settings_shizuku__toast_reset_app_link_verification,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        },
        enableShizukuPref = viewModel.enableShizuku,
        autoDisableLinkHandlingPref = viewModel.autoDisableLinkHandling,
        selectedManagerAppInfo = selectedManagerAppInfo
    )
}

@Composable
private fun ShizukuSettingsRouteInternal(
    onBackPressed: () -> Unit,
    status: ShizukuStatus,
    openWeb: () -> Unit,
    openManager: () -> Unit,
    selectManager: () -> Unit,
    requestPermission: () -> Unit,
    resetAppLinks: () -> Unit,
    enableShizukuPref: BooleanVmPref,
    autoDisableLinkHandlingPref: BooleanVmPref,
    selectedManagerAppInfo: AppInfo?,
) {
    val shizukuEnabled by enableShizukuPref.collectAsStateWithLifecycle()
    val canUseSettings = remember(shizukuEnabled) {
        status is ShizukuStatus.RuntimeStatus && status.running && status.permission == true
    }

    SaneScaffoldSettingsPage(
        headline = stringResource(id = R.string.settings_shizuku__title_shizuku),
        onBackPressed = onBackPressed
    ) {
        item(key = R.string.settings_shizuku__title_enable_manager, contentType = ContentType.SingleGroupItem) {
            PreferenceDividedSwitchListItem(
                enabled = if (selectedManagerAppInfo == null) EnabledContent.Main.set else EnabledContent.all,
                statePreference = enableShizukuPref,
                headlineContent = textContent(R.string.settings_shizuku__title_enable_manager),
                supportingContent = when (selectedManagerAppInfo) {
                    null -> textContent(R.string.settings_shizuku__text_enable_manager)
                    else -> textContent(
                        R.string.settings_shizuku__text_enable_manager_selected,
                        selectedManagerAppInfo.label
                    )
                },
                onContentClick = selectManager
            )
        }

        item {
            AnimatedVisibility(
                visible = shizukuEnabled && status !is ShizukuStatus.NoManagerSelected,
                enter = expandVertically(
                    animationSpec = tween(180),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(180), shrinkTowards = Alignment.Top) + fadeOut(
                    animationSpec = tween(180)
                ),
            ) {
                Box(modifier = Modifier.padding(top = SaneLazyColumnDefaults.DividerHeight)) {
                    when (status) {
                        is ShizukuStatus.SelectedManagerNotInstalled -> NotInstalled(openWeb = openWeb)
                        is ShizukuStatus.SelectedHasIncorrectSignature -> SignatureMismatch(selectManager = selectManager)
                        is ShizukuStatus.RuntimeStatus if !status.running -> NotRunning(openManager = openManager)
                        is ShizukuStatus.RuntimeStatus if status.permission == false -> NoPermission(requestPermission = requestPermission)
                        else -> Running(openManager = openManager)
                    }
                }
            }
        }

//        spacerItem()
//
//        when {
//            !status.installed -> notInstalledItem(openWeb = openWeb)
//            !status.validSignature -> signatureMismatchItem(selectManager)
//            !status.running -> notRunningItem(openManager = openManager)
//            !status.permission -> noPermissionItem(requestPermission = requestPermission)
//            else -> runningItem(openManager = openManager)
//        }

        divider(id = R.string.settings_shizuku__divider_settings)

        if (AndroidVersion.isAtLeastApi31S()) {
            item(
                key = R.string.settings_shizuku__title_auto_disable_link_handling,
                contentType = ContentType.SingleGroupItem
            ) {
                PreferenceSwitchListItem(
                    enabled = canUseSettings.toEnabledContentSet(),
                    statePreference = autoDisableLinkHandlingPref,
                    headlineContent = textContent(R.string.settings_shizuku__title_auto_disable_link_handling),
                    supportingContent = textContent(R.string.settings_shizuku__text_auto_disable_link_handling),
                )
            }

            horizontalDividerItem()

            item(
                key = R.string.settings_shizuku__title_reset_app_link_verification,
                contentType = ContentType.SingleGroupItem
            ) {
//            DefaultTwoLineIconClickableShapeListItem(
//                enabled = status.allOk,
//                headlineContent = textContent(R.string.reset_app_link_verification_status),
//                supportingContent = textContent(R.string.reset_app_link_verification_status_subtitle),
//                icon = Icons.Outlined.RestartAlt.iconPainter,
//                onClick = resetAppLinks
//            )

                ShapeListItem(
                    modifier = Modifier.enabled(enabled = canUseSettings),
                    baseModifier = CommonDefaults.BaseModifier,
                    headlineContent = textContent(R.string.settings_shizuku__title_reset_app_link_verification),
                    supportingContent = textContent(R.string.settings_shizuku__text_reset_app_link_verification),
                    trailingContent = {
                        Box(
                            modifier = CommonDefaults.BaseContentModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                enabled = canUseSettings,
                                onClick = resetAppLinks,
                                contentPadding = ButtonDefaults.contentPaddingFor(
                                    ButtonDefaults.MinHeight,
                                    hasStartIcon = true
                                ),
                            ) {
                                Icon(
                                    Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(id = CommonR.string.generic__button_text_reset),
                                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MinHeight)),
                                )
                                Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(ButtonDefaults.MinHeight)))
                                Text(text = stringResource(id = CommonR.string.generic__button_text_reset))
                            }
                        }
                    },
                )
            }

            spacerItem(height = 24.dp)

            item(key = R.string.settings_shizuku__text_info) {
                InfoText(textContent = textContent(R.string.settings_shizuku__text_info))
            }
        }
    }
}

private fun SaneLazyListScope.signatureMismatchItem(selectManager: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_signature_mismatch,
        contentType = ContentType.SingleGroupItem
    ) {
        SignatureMismatch(selectManager)
    }
}

@Composable
private fun SignatureMismatch(selectManager: () -> Unit) {
    AlertCard(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        icon = Icons.Rounded.WarningAmber.iconPainter,
        iconOffset = AlertCardDefaults.IconOffset,
        iconContentDescription = stringResource(id = R.string.settings_shizuku__title_signature_mismatch),
        headline = textContent(R.string.settings_shizuku__title_signature_mismatch),
        subtitle = textContent(R.string.settings_shizuku__text_signature_mismatch),
        onClick = selectManager
    )
}

private fun SaneLazyListScope.notInstalledItem(openWeb: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_not_installed,
        contentType = ContentType.SingleGroupItem
    ) {
        NotInstalled(openWeb)
    }
}

@Composable
private fun NotInstalled(openWeb: () -> Unit) {
    AlertCard(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        icon = Icons.Rounded.InstallMobile.iconPainter,
        iconOffset = AlertCardDefaults.IconOffset,
        iconContentDescription = stringResource(id = R.string.settings_shizuku__title_not_installed),
        headline = textContent(R.string.settings_shizuku__title_not_installed),
        subtitle = textContent(R.string.settings_shizuku__text_not_installed),
        onClick = openWeb
    )
}

private fun SaneLazyListScope.notRunningItem(openManager: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_not_running,
        contentType = ContentType.SingleGroupItem
    ) {
        NotRunning(openManager)
    }
}

@Composable
private fun NotRunning(openManager: () -> Unit) {
    AlertCard(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        icon = Icons.Rounded.PowerSettingsNew.iconPainter,
        iconOffset = AlertCardDefaults.IconOffset,
        iconContentDescription = stringResource(id = R.string.settings_shizuku__title_not_running),
        headline = textContent(R.string.settings_shizuku__title_not_running),
        subtitle = textContent(R.string.settings_shizuku__text_not_running),
        onClick = openManager
    )
}


private fun SaneLazyListScope.runningItem(openManager: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_running,
        contentType = ContentType.SingleGroupItem
    ) {
        Running(openManager)
    }
}

@Composable
private fun Running(openManager: () -> Unit) {
    val successColors = LocalSuccessColors.current
    AlertCard(
        colors = CardDefaults.cardColors(
            containerColor = successColors.successContainer,
            contentColor = successColors.onSuccessContainer,
        ),
        icon = Icons.Rounded.Check.iconPainter,
        iconOffset = AlertCardDefaults.IconOffset,
        iconContentDescription = stringResource(id = R.string.settings_shizuku__title_running),
        headline = textContent(R.string.settings_shizuku__title_running),
        subtitle = textContent(R.string.settings_shizuku__text_running),
        onClick = openManager
    )
}

//private fun SaneLazyListScope.selectManagerItem(onClick: () -> Unit) {
//    item(contentType = ContentType.Spacer) {
//        Spacer(modifier = Modifier.height(12.dp))
//    }
//
//    item(
//        key = R.string.settings_shizuku__title_select_manager,
//        contentType = ContentType.SingleGroupItem
//    ) {
//        SelectableShapeListItem(
//            headlineContent = textContent(R.string.settings_shizuku__title_select_manager),
//            supportingContent = textContent(R.string.settings_shizuku__text_select_manager),
//            position = ContentPosition.Trailing,
//            onClick = onClick
//        )
//    }
//}

private fun SaneLazyListScope.noPermissionItem(requestPermission: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_missing_permission,
        contentType = ContentType.SingleGroupItem
    ) {
        NoPermission(requestPermission)
    }
}

@Composable
private fun NoPermission(requestPermission: () -> Unit) {
    AlertCard(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        icon = Icons.Rounded.WarningAmber.iconPainter,
        iconOffset = AlertCardDefaults.IconOffset,
        iconContentDescription = stringResource(id = R.string.settings_shizuku__title_missing_permission),
        headline = textContent(R.string.settings_shizuku__title_missing_permission),
        subtitle = textContent(R.string.settings_shizuku__text_missing_permission),
        onClick = requestPermission
    )
}

@Preview
@Composable
private fun ShizukuRouteInternalPreview() {
    PreviewThemeNew {
//        ShizukuRouteInternal(onBackPressed = {})
    }
}

@Preview
@Composable
private fun ShizukuRouteNoManagerSelectedPreview() {
    ShizukuPreviewBase(status = ShizukuStatus.NoManagerSelected)
}

@Preview
@Composable
private fun ShizukuRouteNotInstalledPreview() {
    ShizukuPreviewBase(status = ShizukuStatus.SelectedManagerNotInstalled)
}

@Preview
@Composable
private fun ShizukuRouteNoPermissionPreview() {
    ShizukuPreviewBase(status = ShizukuStatus.RuntimeStatus(running = true, permission = false))
}

@Preview
@Composable
private fun ShizukuRouteNotRunningPreview() {
    ShizukuPreviewBase(status = ShizukuStatus.RuntimeStatus(running = false, permission = false))
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ShizukuRouteContentPreview() {
    ShizukuPreviewBase(status = ShizukuStatus.RuntimeStatus(running = true, permission = true))
}

@Composable
private fun ShizukuPreviewBase(status: ShizukuStatus) {
    PreviewTheme {
        ShizukuSettingsRouteInternal(
            onBackPressed = {},
            status = status,
            openWeb = {},
            openManager = {},
            selectManager = {},
            requestPermission = {},
            resetAppLinks = {},
            enableShizukuPref = FakePreferences.boolean(true).vm,
            autoDisableLinkHandlingPref = FakePreferences.boolean(true).vm,
            selectedManagerAppInfo = null
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InfoTextPreview() {

}
