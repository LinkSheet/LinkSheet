package app.linksheet.feature.shizuku.usecase

import android.app.Activity
import android.content.Intent
import androidx.core.net.toUri
import app.linksheet.api.preference.RemoteConfigRepository
import app.linksheet.feature.shizuku.service.ShizukuStatus
import fe.android.preference.helper.Preference
import fe.composekit.preference.asFlow
import fe.linksheet.extension.android.tryStartActivity
import kotlinx.coroutines.flow.StateFlow

class ShizukuStatusUseCase internal constructor(
    remoteConfigRepository: RemoteConfigRepository,
    linkAssetsPreference: Preference.Mapped<Map<String, String>, String>,
    _statusFlow: StateFlow<ShizukuStatus>,
    private val _requestPermission: () -> Unit,
    private val buildManagerIntent: () -> Intent?
) {
    companion object {
        private const val LINK_KEY = "web.shizuku.download"
        private val LinkFallback = "https://shizuku.rikka.app/download".toUri()
    }

    private val linkAssets = remoteConfigRepository.asFlow(linkAssetsPreference)

    val statusFlow = _statusFlow

    fun requestPermission() {
        _requestPermission()
    }

    fun openShizukuWeb(activity: Activity?) {
        val uri = linkAssets.value[LINK_KEY]?.toUri() ?: LinkFallback
        activity?.tryStartActivity(Intent(Intent.ACTION_VIEW, uri))
    }

    fun startManager(activity: Activity?) {
        val intent = buildManagerIntent() ?: return
        val success = activity?.tryStartActivity(intent)

//        if (!success) {
//            Toast.makeText(activity, R.string.shizuku_manager_start_failed, Toast.LENGTH_LONG).show()
//        }
    }
}
