package app.linksheet.feature.shizuku.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.feature.app.ui.AppInfoIcon
import app.linksheet.feature.app.ui.AppListPage
import app.linksheet.feature.shizuku.R
import app.linksheet.feature.shizuku.viewmodel.ShizukuManagerViewModel
import fe.android.compose.text.ComposableTextContent.Companion.content
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.list.item.ContentPosition
import fe.composekit.component.list.item.type.RadioButtonListItem
import org.koin.androidx.compose.koinViewModel

@Composable
fun ShizukuManagerSettingsRoute(
    onBackPressed: () -> Unit,
//    onSelected: () -> Unit = {},
    viewModel: ShizukuManagerViewModel = koinViewModel(),
) {
    val selectedManager by viewModel.managerAppInfo.collectAsStateWithLifecycle()

    AppListPage(
        titleContent = textContent(R.string.settings_shizuku__title_select_manager),
        appListModel = viewModel.appListModel,
        onBackPressed = onBackPressed
    ) { item, padding, shape ->
        RadioButtonListItem(
            selected = item.packageName == selectedManager?.packageName,
            onSelect = { viewModel.select(item) },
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
                AppInfoIcon(appInfo = item)
            }
        )
    }
}
