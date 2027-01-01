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
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.viewmodel.SimpleRuleViewModel
import coil3.ImageLoader
import fe.android.compose.text.ComposableTextContent.Companion.content
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.list.item.ContentPosition
import fe.composekit.component.list.item.type.RadioButtonListItem
import org.koin.compose.koinInject

@Composable
fun SimpleRuleTargetAppPickerScreen(
    onBackPressed: () -> Unit,
    viewModel: SimpleRuleViewModel,
    imageLoader: ImageLoader = koinInject(),
) {
    val action by viewModel.action.collectAsStateWithLifecycle()
    val targetApp = (action as? SimpleRuleAction.Intent)?.targetApp

    SimpleRuleTargetAppPickerScreenInternal(
        appListModel = viewModel.appListModel,
        targetApp = targetApp,
        onSelectTargetApp = viewModel::setTargetApp,
        onBackPressed = onBackPressed,
        imageLoader = imageLoader,
    )
}

@Composable
private fun SimpleRuleTargetAppPickerScreenInternal(
    appListModel: AppListModel<AppInfo>,
    targetApp: String?,
    onSelectTargetApp: (String) -> Unit,
    onBackPressed: () -> Unit,
    imageLoader: ImageLoader,
) {
    AppListPage(
        titleContent = textContent(R.string.settings_scenario__title_target_app),
        appListModel = appListModel,
        onBackPressed = onBackPressed,
    ) { item, padding, shape ->
        RadioButtonListItem(
            selected = targetApp == item.packageName,
            onSelect = { onSelectTargetApp(item.packageName) },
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

@Preview(name = "Target app picker", showBackground = true)
@Composable
private fun SimpleRuleTargetAppPickerScreenPreview() {
    val apps = remember {
        PackageInfoFakes.allResolved.map { it.toAppInfo() }
    }
    val scope = rememberCoroutineScope()
    val appListModel = remember {
        AppListModel(queryApps = { apps }, scope = scope)
    }
    val imageLoader = ImageLoader.Builder(LocalContext.current).build()

    PreviewTheme {
        SimpleRuleTargetAppPickerScreenInternal(
            appListModel = appListModel,
            targetApp = PackageInfoFakes.ChromeBrowser.packageName,
            onSelectTargetApp = {},
            onBackPressed = {},
            imageLoader = imageLoader,
        )
    }
}
