package app.linksheet.feature.shizuku.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import app.linksheet.compose.InfoText
import app.linksheet.compose.list.item.PreferenceDividedSwitchListItem
import app.linksheet.compose.list.item.PreferenceSwitchListItem
import app.linksheet.compose.page.SaneScaffoldSettingsPage
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.shizuku.R
import app.linksheet.feature.shizuku.navigation.ShizukuManagerRoute
import app.linksheet.feature.shizuku.service.ShizukuStatus
import app.linksheet.feature.shizuku.viewmodel.ShizukuSettingsViewModel
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.ContentType
import fe.composekit.component.PreviewThemeNew
import fe.composekit.component.card.AlertCard
import fe.composekit.component.card.AlertCardDefaults
import fe.composekit.component.list.column.group.spacerItem
import fe.composekit.component.list.item.toEnabledContentSet
import fe.composekit.layout.column.SaneLazyListScope
import fe.composekit.lifecycle.collectRefreshableAsStateWithLifecycle
import fe.composekit.preference.BooleanVmPref
import fe.composekit.preference.FakePreferences
import fe.composekit.preference.collectAsStateWithLifecycle
import fe.composekit.route.Route
import org.koin.androidx.compose.koinViewModel

@Composable
fun ShizukuSettingsRoute(
    onBackPressed: () -> Unit,
    navigate: (Route) -> Unit,
    viewModel: ShizukuSettingsViewModel = koinViewModel(),
) {
    val activity = LocalActivity.current

    val status by viewModel.statusUseCase.status.collectRefreshableAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED
    )

    ShizukuSettingsInternal(
        status = status,
        openWeb = { viewModel.statusUseCase.openShizukuWeb(activity) },
        openManager = { viewModel.statusUseCase.startManager(activity) },
        selectManager = { navigate(ShizukuManagerRoute) },
        requestPermission = viewModel.statusUseCase::requestPermission,
        enableShizukuPref = viewModel.enableShizuku,
        autoDisableLinkHandlingPref = viewModel.autoDisableLinkHandling,
        onBackPressed = onBackPressed,
    )
}

@Composable
private fun ShizukuSettingsInternal(
    status: ShizukuStatus,
    openWeb: () -> Unit,
    openManager: () -> Unit,
    selectManager: () -> Unit,
    requestPermission: () -> Unit,
    enableShizukuPref: BooleanVmPref,
    autoDisableLinkHandlingPref: BooleanVmPref,
    onBackPressed: () -> Unit,
) {
    SaneScaffoldSettingsPage(
        headline = stringResource(id = R.string.settings_shizuku__title_shizuku),
        onBackPressed = onBackPressed
    ) {
        item(key = R.string.settings_shizuku__title_enable_manager, contentType = ContentType.SingleGroupItem) {
            PreferenceDividedSwitchListItem(
                statePreference = enableShizukuPref,
                headlineContent = textContent(R.string.settings_shizuku__title_enable_manager),
                supportingContent = textContent(R.string.settings_shizuku__text_enable_manager),
                onContentClick = selectManager
            )
        }

        spacerItem()

        when {
            !status.installed -> notInstalled(openWeb = openWeb, selectManager = selectManager)
            !status.validSignature -> signatureMismatch(selectManager)
            !status.running -> notRunning(openManager = openManager, selectManager = selectManager)
            !status.permission -> noPermission(requestPermission = requestPermission)
        }

        divider(id = R.string.settings_shizuku__divider_settings)

        item(key = R.string.settings_shizuku__title_auto_disable_link_handling, contentType = ContentType.SingleGroupItem) {
            val enable by enableShizukuPref.collectAsStateWithLifecycle()
            PreferenceSwitchListItem(
                enabled = enable.toEnabledContentSet(),
                statePreference = autoDisableLinkHandlingPref,
                headlineContent = textContent(R.string.settings_shizuku__title_auto_disable_link_handling),
                supportingContent = textContent(R.string.settings_shizuku__text_auto_disable_link_handling),
            )
        }

        spacerItem(height = 24.dp)

        item(key = R.string.settings_shizuku__text_info) {
            InfoText(textContent = textContent(R.string.settings_shizuku__text_info))
        }
    }
}

private fun SaneLazyListScope.signatureMismatch(selectManager: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_signature_mismatch,
        contentType = ContentType.SingleGroupItem
    ) {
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
}

private fun SaneLazyListScope.notInstalled(openWeb: () -> Unit, selectManager: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_not_installed,
        contentType = ContentType.SingleGroupItem
    ) {
        val uriHandler = LocalUriHandler.current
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
}

private fun SaneLazyListScope.notRunning(openManager: () -> Unit, selectManager: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_not_running,
        contentType = ContentType.SingleGroupItem
    ) {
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

private fun SaneLazyListScope.noPermission(requestPermission: () -> Unit) {
    item(
        key = R.string.settings_shizuku__title_missing_permission,
        contentType = ContentType.SingleGroupItem
    ) {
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
private fun ShizukuRouteNotInstalledPreview() {
    ShizukuPreviewBase(
        status = ShizukuStatus(
            installed = false,
            validSignature = false,
            permission = false,
            running = false
        )
    )
}

@Preview
@Composable
private fun ShizukuRouteNoPermissionPreview() {
    ShizukuPreviewBase(
        status = ShizukuStatus(installed = true, validSignature = true, permission = false, running = true)
    )
}

@Preview
@Composable
private fun ShizukuRouteNotRunningPreview() {
    ShizukuPreviewBase(
        status = ShizukuStatus(installed = true, validSignature = true, permission = true, running = false)
    )
}

@Preview
@Composable
private fun ShizukuRouteContentPreview() {
    ShizukuPreviewBase(
        status = ShizukuStatus(installed = true, validSignature = true, permission = true, running = true)
    )
}

@Composable
private fun ShizukuPreviewBase(status: ShizukuStatus) {
    PreviewTheme {
        ShizukuSettingsInternal(
            status = status,
            openWeb = {},
            openManager = {},
            selectManager = {},
            requestPermission = {},
            enableShizukuPref = FakePreferences.boolean(true).vm,
            autoDisableLinkHandlingPref = FakePreferences.boolean(true).vm,
            onBackPressed = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InfoTextPreview() {

}
