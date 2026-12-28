package app.linksheet.feature.app.core

import android.content.pm.ComponentInfo
import android.graphics.drawable.Drawable
import android.os.Parcelable
import androidx.compose.runtime.Immutable
import fe.composekit.extension.componentName
import fe.kotlin.extension.iterable.mapToSet
import fe.kotlin.util.applyIf
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue

enum class LinkHandling {
    Browser,
    Allowed,
    Disallowed,
    Unsupported
}

@Parcelize
@Immutable
// TODO: Remove open once we no longer need PreferredAppCompatInfo
open class DomainVerificationAppInfo(
    open val appInfo: AppInfo,
    val linkHandling: LinkHandling,
    val stateNone: MutableList<String>,
    open val stateSelected: MutableList<String>,
    val stateVerified: MutableList<String>,
) : Parcelable, IAppInfo by appInfo {

    @IgnoredOnParcel
    val enabled by lazy {
        linkHandling == LinkHandling.Allowed && (stateVerified.isNotEmpty() || stateSelected.isNotEmpty())
    }

    @IgnoredOnParcel
    val hostSum by lazy {
        stateNone.size + stateSelected.size + stateVerified.size
    }

    @IgnoredOnParcel
    val hostSet by lazy {
        (stateNone + stateSelected + stateVerified).toSet()
    }

    @IgnoredOnParcel
    val compareHostSet by lazy {
        hostSet.mapToSet { it.lowercase() }
    }
}

data class ActivityAppInfoStatus(
    val appInfo: ActivityAppInfo,
    val enabled: Boolean,
    val isSourcePackageNameOnly: Boolean
)

@Parcelize
@Immutable
class ActivityAppInfo(
    val appInfo: AppInfo,
    val componentInfo: @RawValue ComponentInfo,
    val componentLabel: String?,
) : Parcelable, IAppInfo by appInfo {

    @IgnoredOnParcel
    val componentName by lazy { componentInfo.componentName }

    @IgnoredOnParcel
    val flatComponentName by lazy { componentName.flattenToString() }

    @IgnoredOnParcel
    val flatShortComponentName by lazy { componentName.flattenToShortString() }

    @IgnoredOnParcel
    override val uniqueKey: String by lazy { flatComponentName }
}

@Parcelize
@Immutable
class AppInfo(
    override val packageName: String,
    override val label: String,
    @IgnoredOnParcel
    override val loadIcon: (() -> Drawable)? = null,
    override val flags: Int,
    override val installTime: Long? = null,
) : Parcelable, IAppInfo {
    @IgnoredOnParcel
    override val uniqueKey: String = packageName
}

interface IAppInfo {
    val uniqueKey: String

    val packageName: String
    val label: String

    @IgnoredOnParcel
    val loadIcon: (() -> Drawable)?
    val flags: Int
    val installTime: Long?

    @IgnoredOnParcel
    val compareLabel: String
        get() = label.lowercase()

    companion object Comparator {
        val Label = ComparatorPair(comparator = compareBy { it.compareLabel })
        val InstallTime = ComparatorPair(comparator = compareBy { it.installTime })
    }
}

fun <T : IAppInfo> List<T>.labelSorted(sorted: Boolean = true): List<T> {
    return applyIf(sorted) { sortedWith(IAppInfo.Label.comparator) }
}

data class ComparatorPair(
    val comparator: Comparator<IAppInfo>,
    val reverseComparator: Comparator<IAppInfo> = comparator.reversed()
)
