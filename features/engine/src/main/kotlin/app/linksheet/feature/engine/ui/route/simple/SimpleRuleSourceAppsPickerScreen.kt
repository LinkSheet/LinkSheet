package app.linksheet.feature.engine.ui.route.simple

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.app.applist.AppListModel
import app.linksheet.feature.app.core.AppInfo
import app.linksheet.feature.app.fake.PackageInfoFakes
import app.linksheet.feature.app.util.packageName
import app.linksheet.feature.app.util.toAppInfo
import app.linksheet.feature.app.ui.AppInfoIcon
import app.linksheet.feature.app.ui.AppListPage
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.viewmodel.SimpleRuleViewModel
import coil3.ImageLoader
import fe.android.compose.text.ComposableTextContent.Companion.content
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.list.item.ContentPosition
import fe.composekit.component.list.item.type.CheckboxListItem
import org.koin.compose.koinInject

@Composable
fun SimpleRuleSourceAppsPickerScreen(
    onBackPressed: () -> Unit,
    viewModel: SimpleRuleViewModel,
    imageLoader: ImageLoader = koinInject(),
) {
    val selectedApps by viewModel.sourceApps.collectAsStateWithLifecycle()

    SimpleRuleSourceAppsPickerScreenInternal(
        appListModel = viewModel.appListModel,
        selectedApps = selectedApps,
        onToggleSourceApp = { packageName, checked ->
            val updated = if (checked) {
                selectedApps + packageName
            } else {
                selectedApps - packageName
            }
            viewModel.setSourceApps(updated)
        },
        onBackPressed = onBackPressed,
        imageLoader = imageLoader,
    )
}

@Composable
private fun SimpleRuleSourceAppsPickerScreenInternal(
    appListModel: AppListModel<AppInfo>,
    selectedApps: Set<String>,
    onToggleSourceApp: (String, Boolean) -> Unit,
    onBackPressed: () -> Unit,
    imageLoader: ImageLoader,
) {
    AppListPage(
        titleContent = textContent(R.string.settings_scenario__title_source_apps),
        appListModel = appListModel,
        onBackPressed = onBackPressed,
    ) { item, padding, shape ->
        val isSelected = remember(selectedApps, item.packageName) {
            item.packageName in selectedApps
        }
        CheckboxListItem(
            checked = isSelected,
            onCheckedChange = { checked -> onToggleSourceApp(item.packageName, checked) },
            padding = padding,
            shape = shape,
            position = ContentPosition.Trailing,
            headlineContent = content {
                Text(text = item.label, overflow = TextOverflow.Ellipsis, maxLines = 1)
            },
            supportingContent = content {
                Text(text = item.packageName, overflow = TextOverflow.Ellipsis, maxLines = 1)
            },
            otherContent = {
                AppInfoIcon(appInfo = item, imageLoader = imageLoader)
            },
        )
    }
}

@Preview(name = "Source apps picker", showBackground = true)
@Composable
private fun SimpleRuleSourceAppsPickerScreenPreview() {
    val apps = remember {
        PackageInfoFakes.allResolved.map { it.toAppInfo() }
    }
    val scope = rememberCoroutineScope()
    val appListModel = remember {
        AppListModel(queryApps = { apps }, scope = scope)
    }
    val imageLoader = ImageLoader.Builder(LocalContext.current).build()

    PreviewTheme {
        SimpleRuleSourceAppsPickerScreenInternal(
            appListModel = appListModel,
            selectedApps = setOf(PackageInfoFakes.Youtube.packageName),
            onToggleSourceApp = { _, _ -> },
            onBackPressed = {},
            imageLoader = imageLoader,
        )
    }
}
