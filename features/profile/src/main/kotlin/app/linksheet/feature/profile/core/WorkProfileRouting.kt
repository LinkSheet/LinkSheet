package app.linksheet.feature.profile.core

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.UserManager
import android.widget.Toast
import app.linksheet.feature.profile.R

/** Handle incoming web links only. Manual profile switches target the activity directly. */
fun CrossProfileAppsCompat.routeToWork(activity: Activity, incoming: Intent, domains: String?): Boolean {
    if (Build.VERSION.SDK_INT < 35 || domains.isNullOrBlank()) return false
    if (incoming.action != Intent.ACTION_VIEW || incoming.component?.className == activity.javaClass.name) return false
    val uri = incoming.data ?: return false
    if (!WorkDomains.matches(domains, uri.toString())) return false

    val users = activity.getSystemService(UserManager::class.java) ?: return false
    if (users.isProfile) return false

    // Reuse the manual switch destination without passing through caller extras or URI grants.
    val sent = try {
        val work = if (canInteractAcrossProfiles()) {
            getTargetUserProfiles().singleOrNull(::isManagedProfile)
        } else null
        work != null && !users.isQuietModeEnabled(work) && users.isUserUnlocked(work) &&
            startActivity(
                Intent(Intent.ACTION_VIEW, uri).setComponent(ComponentName(activity, activity.javaClass)),
                work,
                activity
            )
    } catch (_: SecurityException) {
        false
    } catch (_: android.content.ActivityNotFoundException) {
        false
    } catch (_: IllegalArgumentException) {
        // The profile may have disappeared between discovery and launch.
        false
    }

    // Do not silently resolve a work-only URL in the personal profile.
    if (!sent) {
        Toast.makeText(activity, R.string.settings_profile_switcher__error_work_unavailable, Toast.LENGTH_LONG).show()
    }
    activity.finish()
    return true
}
