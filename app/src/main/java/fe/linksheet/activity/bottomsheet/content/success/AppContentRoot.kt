package fe.linksheet.activity.bottomsheet.content.success

import androidx.compose.runtime.Composable
import app.linksheet.feature.app.core.ActivityAppInfo
import fe.linksheet.activity.bottomsheet.AppInteraction
import fe.linksheet.activity.bottomsheet.content.success.appcontent.AppContentGrid
import fe.linksheet.activity.bottomsheet.content.success.appcontent.AppContentList
import fe.linksheet.module.viewmodel.PrivateBrowsingInfoState

@Composable
fun AppContentRoot(
    gridLayout: Boolean,
    apps: List<ActivityAppInfo>,
    appListSelectedIdx: Int,
    hasPreferredApp: Boolean,
    hideChoiceButtons: Boolean,
    showNativeLabel: Boolean,
    showPackage: Boolean,
    dispatch: (AppInteraction) -> Unit,
    privateBrowsingInfoState: PrivateBrowsingInfoState,
) {
    if (gridLayout) {
        AppContentGrid(
            apps = apps,
            appListSelectedIdx = appListSelectedIdx,
            hasPreferredApp = hasPreferredApp,
            hideChoiceButtons = hideChoiceButtons,
            showPackage = showPackage,
            privateBrowsingInfoState = privateBrowsingInfoState,
            dispatch = dispatch,
        )
    } else {
        AppContentList(
            apps = apps,
            appListSelectedIdx = appListSelectedIdx,
            hasPreferredApp = hasPreferredApp,
            hideChoiceButtons = hideChoiceButtons,
            showPackage = showPackage,
            showNativeLabel = showNativeLabel,
            privateBrowsingInfoState = privateBrowsingInfoState,
            dispatch = dispatch,
        )
    }
}
