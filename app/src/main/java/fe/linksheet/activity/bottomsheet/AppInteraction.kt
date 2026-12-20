package fe.linksheet.activity.bottomsheet

import android.content.Intent
import app.linksheet.feature.app.core.ActivityAppInfo
import app.linksheet.feature.downloader.core.DownloadCheckResult
import app.linksheet.feature.libredirect.LibRedirectResult
import app.linksheet.feature.profile.core.CrossProfile

sealed interface BottomSheetInteraction {
    data class Edit(val uri: String) : BottomSheetInteraction
    data class ManualRedirect(val uri: String) : BottomSheetInteraction
    data class ManualDownload(val uri: String) : BottomSheetInteraction
    data class IgnoreLibRedirect(val result: LibRedirectResult.Redirected) : BottomSheetInteraction
    data class OpenExternally(val intent: Intent) : BottomSheetInteraction
    data class StartDownload(val uri: String, val downloadable: DownloadCheckResult.Downloadable) : BottomSheetInteraction
    data class CopyUrl(val uri: String) : BottomSheetInteraction
    data class ShareUrl(val uri: String) : BottomSheetInteraction
    data class SwitchProfile(val uri: String, val crossProfile: CrossProfile) : BottomSheetInteraction
}

sealed interface AppInteraction : BottomSheetInteraction {
    val info: ActivityAppInfo?
    val modifier: ClickModifier

    class Click(
        override val info: ActivityAppInfo?,
        override val modifier: ClickModifier,
        val index: Int,
        val type: ClickType,
    ) : AppInteraction

    class ChoiceButton(override val info: ActivityAppInfo?, override val modifier: ClickModifier) : AppInteraction

    class PreferredAppChoiceButton(
        override val info: ActivityAppInfo?,
        override val modifier: ClickModifier,
        val intent: Intent
    ) : AppInteraction
}
