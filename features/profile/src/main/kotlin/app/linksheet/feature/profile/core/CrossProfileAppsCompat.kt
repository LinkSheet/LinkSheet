package app.linksheet.feature.profile.core

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.CrossProfileApps
import android.graphics.drawable.Drawable
import android.os.UserHandle
import androidx.annotation.RequiresApi
import fe.composekit.core.AndroidVersion
import fe.composekit.extension.getSystemServiceOrThrow

interface CrossProfileAppsCompat {
    fun getProfileInfo(userHandle: UserHandle): ProfileInfoCompat = UnsupportedProfileInfoCompat
    fun getTargetUserProfiles(): List<UserHandle> = emptyList()
    fun isManagedProfile(user: UserHandle): Boolean = false
    fun canInteractAcrossProfiles(): Boolean = false
    fun canRequestInteractAcrossProfiles(): Boolean = false
    fun createRequestInteractAcrossProfilesIntent(): Intent? = null
    fun startMainActivity(component: ComponentName, targetUser: UserHandle): Boolean = false
    fun startActivity(switchIntent: Intent, userHandle: UserHandle, activity: Activity): Boolean = false
}

internal fun CrossProfileAppsCompat(context: Context) = when {
    AndroidVersion.isAtLeastApi30R() -> CrossProfileAppsCompatImpl.Api30(context.getSystemServiceOrThrow<CrossProfileApps>())
    AndroidVersion.isAtLeastApi28P() -> CrossProfileAppsCompatImpl.Api28(context.getSystemServiceOrThrow<CrossProfileApps>())
    else -> CrossProfileAppsCompatImpl.PreApi28
}

private object CrossProfileAppsCompatImpl {
    object PreApi28 : CrossProfileAppsCompat

    @RequiresApi(28)
    open class Api28(val crossProfileApps: CrossProfileApps) : CrossProfileAppsCompat {

        override fun getProfileInfo(userHandle: UserHandle): ProfileInfoCompat {
            return RealProfileInfoCompat(
                crossProfileApps.getProfileSwitchingLabel(userHandle).toString(),
                crossProfileApps.getProfileSwitchingIconDrawable(userHandle)
            )
        }

        override fun getTargetUserProfiles(): List<UserHandle> {
            return crossProfileApps.targetUserProfiles
        }

        override fun startMainActivity(
            component: ComponentName,
            targetUser: UserHandle
        ): Boolean {
            crossProfileApps.startMainActivity(component, targetUser)
            return true
        }
    }

    @RequiresApi(30)
    class Api30(crossProfileApps: CrossProfileApps) : Api28(crossProfileApps) {
        override fun isManagedProfile(user: UserHandle): Boolean {
            return android.os.Build.VERSION.SDK_INT >= 35 && crossProfileApps.isManagedProfile(user)
        }

        override fun canInteractAcrossProfiles(): Boolean {
            return crossProfileApps.canInteractAcrossProfiles()
        }

        override fun canRequestInteractAcrossProfiles(): Boolean {
            return crossProfileApps.canRequestInteractAcrossProfiles()
        }

        override fun createRequestInteractAcrossProfilesIntent(): Intent? {
            return crossProfileApps.createRequestInteractAcrossProfilesIntent()
        }

        override fun startActivity(switchIntent: Intent, userHandle: UserHandle, activity: Activity): Boolean {
            crossProfileApps.startActivity(switchIntent, userHandle, activity)
            return true
        }
    }
}

sealed interface ProfileInfoCompat
data class RealProfileInfoCompat(val label: String, val drawable: Drawable) : ProfileInfoCompat
data object UnsupportedProfileInfoCompat : ProfileInfoCompat
