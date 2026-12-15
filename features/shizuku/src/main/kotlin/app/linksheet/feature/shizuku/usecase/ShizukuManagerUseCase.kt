package app.linksheet.feature.shizuku.usecase

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import app.linksheet.feature.app.core.AppInfo
import app.linksheet.feature.app.core.AppInfoCreator
import app.linksheet.feature.shizuku.preference.ShizukuManager
import fe.composekit.flag.ApplicationInfoFlags
import fe.composekit.flag.PackageInfoFlags


class ShizukuManagerUseCase internal constructor(
    private val creator: AppInfoCreator,
    private val getInstalledPackages: (PackageInfoFlags) -> List<PackageInfo>,
    private val getApplicationInfoOrNull: (String, ApplicationInfoFlags) -> ApplicationInfo?,
) {
    companion object{
        internal const val MANAGER_PROVIDER_CLASS = "moe.shizuku.manager.ShizukuManagerProvider"
    }

    fun getInfo(manager: ShizukuManager): AppInfo? {
        val app = getApplicationInfoOrNull(manager.packageName, ApplicationInfoFlags.EMPTY) ?: return null

        val appInfo = creator.toAppInfo(app, null)
        return appInfo
    }

    fun queryManagers(): List<AppInfo> {
        return getInstalledPackages(PackageInfoFlags.GET_PROVIDERS)
            .filter { info ->
                info.providers?.any { it.name == MANAGER_PROVIDER_CLASS } == true
            }
            .mapNotNull { info ->
                val applicationInfo = info.applicationInfo ?: return@mapNotNull null
                creator.toAppInfo(applicationInfo, info.firstInstallTime)
            }
    }
}
