package app.linksheet.feature.app.core

import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import fe.android.compose.icon.BitmapIconPainter
import fe.composekit.extension.info

class AppInfoCreator(
    private val packageLabelService: PackageLabelService,
    private val packageLauncherService: PackageLauncherService,
    private val packageIconLoader: PackageIconLoader,
) {
    fun toActivityAppInfo(resolveInfo: ResolveInfo, installTime: Long?): ActivityAppInfo {
        val info = resolveInfo.info
        val appInfo = toAppInfo(info.applicationInfo, installTime)
        val componentLabel = packageLabelService.loadComponentInfoLabel(info)

        return ActivityAppInfo(
            appInfo = appInfo,
            componentInfo = info,
            componentLabel = when {
                appInfo.label == componentLabel -> null
                else -> componentLabel
            }
        )
    }
    fun toAppInfo(applicationInfo: ApplicationInfo, installTime: Long?): AppInfo {
        val launcher = packageLauncherService.getLauncherOrNull(applicationInfo.packageName)
        val appLabel = packageLabelService.findBestLabel(applicationInfo, launcher)
        val icon = packageIconLoader.loadApplicationIcon(applicationInfo)

        return AppInfo(
            packageName = applicationInfo.packageName,
            label = appLabel,
            icon = BitmapIconPainter.drawable(icon),
            flags = applicationInfo.flags,
            installTime = installTime
        )
    }
}
