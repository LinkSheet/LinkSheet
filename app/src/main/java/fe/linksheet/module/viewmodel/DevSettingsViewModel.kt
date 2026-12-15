package fe.linksheet.module.viewmodel


import android.app.Application
import app.linksheet.api.SystemInfoService
import app.linksheet.api.preference.AppPreferenceRepository
import app.linksheet.feature.devicecompat.miui.MiuiAuditor
import app.linksheet.feature.devicecompat.miui.MiuiCompatProvider
import com.google.gson.Gson
import fe.linksheet.module.log.file.LogPersistService
import fe.linksheet.module.preference.app.AppPreferences
import fe.linksheet.module.viewmodel.base.BaseViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class DevSettingsViewModel(
    private val context: Application,
    preferenceRepository: AppPreferenceRepository,
    miuiCompatProvider: MiuiCompatProvider,
    private val gson: Gson,
    systemInfoService: SystemInfoService,
    private val logPersistService: LogPersistService,
    private val ioDispatcher: CoroutineDispatcher,
) : BaseViewModel(preferenceRepository) {
    val disableLogging = preferenceRepository.asViewModelState(AppPreferences.privacy.incognito.disableLogsPersistence)
    private val auditor = MiuiAuditor(systemInfoService)
    val miuiCompatRequired by miuiCompatProvider.isRequired

    fun auditMiuiEnvironment(): String {
        val audit = auditor.audit(context)
        return gson.toJson(audit)
    }

    suspend fun deleteAllLogs() = withContext(ioDispatcher) {
        logPersistService.getLogSessions().count { logPersistService.delete(it.id) }
    }
}
