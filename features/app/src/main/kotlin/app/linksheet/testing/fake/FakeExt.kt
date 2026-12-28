package app.linksheet.testing.fake

import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import app.linksheet.feature.app.core.*
import app.linksheet.feature.app.extension.activityDescriptor
import app.linksheet.testing.util.PackageInfoFake
import app.linksheet.testing.util.firstActivityResolveInfo

fun PackageInfoFake.toAppInfo(
    label: String = packageInfo.applicationInfo?.name!!,
    loadIcon: () -> Drawable = { ImageFakes.EmptyDrawable },
): AppInfo {
    val appInfo = AppInfo(
        packageName = packageInfo.packageName,
        label = label,
        loadIcon = loadIcon,
        flags = 0,
    )

    return appInfo
}

fun PackageInfoFake.toActivityAppInfo(
    label: String = packageInfo.applicationInfo?.name!!,
    loadIcon: () -> Drawable = { ImageFakes.EmptyDrawable },
): ActivityAppInfo {
    val appInfo = toAppInfo(label, loadIcon)
    val componentInfo = firstActivityResolveInfo?.activityInfo!!
    return ActivityAppInfo(appInfo, componentInfo, componentInfo.nonLocalizedLabel?.toString())
}

fun ResolveInfo.toActivityAppInfo(
    loadIcon: () -> Drawable = { ImageFakes.EmptyDrawable },
): ActivityAppInfo {
    val appInfo = AppInfo(
        packageName = activityInfo.packageName,
        label = activityInfo.name,
        loadIcon = loadIcon,
        flags = 0,
    )
    return ActivityAppInfo(appInfo, activityInfo, null)
}

//fun PackageInfoFake.toDomainVerificationAppInfo(
//    linkHandling: LinkHandling,
//    stateNone: MutableList<String>,
//    stateSelected: MutableList<String>,
//    stateVerified: MutableList<String>,
//    loadIcon: () -> Drawable = { ImageFakes.EmptyDrawable },
//): DomainVerificationAppInfo {
//    val appInfo = AppInfo(
//        packageName = packageInfo.applicationInfo!!.packageName,
//        label = packageInfo.applicationInfo!!.name,
//        icon = loadIcon,
//        flags = 0,
//    )
//    return DomainVerificationAppInfo(
//        appInfo,
//        linkHandling,
//        stateNone,
//        stateSelected,
//        stateVerified
//    )
//}

fun PackageInfoFake.toDomainVerificationAppInfo(
    linkHandling: LinkHandling,
    stateNone: MutableList<String>,
    stateSelected: MutableList<String>,
    stateVerified: MutableList<String>,
    loadIcon: () -> Drawable = { ImageFakes.EmptyDrawable },
): DomainVerificationAppInfo {
    val appInfo = AppInfo(
        packageName = packageInfo.applicationInfo!!.packageName,
        label = packageInfo.applicationInfo!!.name,
        loadIcon = loadIcon,
        flags = 0,
    )
    return DomainVerificationAppInfo(
        appInfo,
        linkHandling,
        stateNone,
        stateSelected,
        stateVerified,
    )
}

fun Iterable<ResolveInfo>.asDescriptors(): List<String> {
    return map { it.activityInfo.activityDescriptor }.distinct()
}

fun ActivityAppInfo.asDescriptor(): String {
    return PackageIdHelper.getDescriptor(this)
}
