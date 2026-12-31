package app.linksheet.feature.profile

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.UserHandle
import android.os.UserManager
import app.linksheet.feature.profile.core.CrossProfileAppsCompat
import app.linksheet.feature.profile.core.WorkDomains
import app.linksheet.feature.profile.core.routeToWork
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowUserManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35, 37])
class WorkProfileRoutingTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val rules = "docs.example.org\n.corp.example.org"
    private val url = "https://a.Corp.Example.org:8443/a%2Fb?x=1&x=2+y#part"
    private val incoming = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .setComponent(ComponentName(activity, "example.ViewAlias"))
        .putExtra("extra", "do not forward")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    private val work = UserHandle.getUserHandleForUid(1000000)
    private val compat = object : CrossProfileAppsCompat {
        var allowed = true
        var sent: Intent? = null
        override fun canInteractAcrossProfiles() = allowed
        override fun getTargetUserProfiles() = listOf(work)
        override fun isManagedProfile(user: UserHandle) = user == work
        override fun startActivity(switchIntent: Intent, userHandle: UserHandle, activity: Activity): Boolean {
            assertEquals(work, userHandle)
            sent = switchIntent
            return true
        }
    }

    @Test fun matchesOnlyHostnames() {
        assertTrue(WorkDomains.matches(rules, "http://docs.example.org./"))
        assertTrue(WorkDomains.matches(rules, url))
        for (other in listOf(
            "https://a.docs.example.org", "https://corp.example.org", "https://notcorp.example.org",
            "https://docs.example.org.evil.com", "https://docs.example.org@evil.com",
            "https://evil.com/docs.example.org?q=a.corp.example.org#docs.example.org",
            "custom://docs.example.org", "https://docs.example.org:99999", "bad url"
        )) assertFalse(other, WorkDomains.matches(rules, other))
        assertTrue(WorkDomains.isValid(rules))
        assertTrue(WorkDomains.isValid(""))
        for (bad in listOf(".", "..org", "https://example.org", "a:80", "host/path", "*.org")) {
            assertFalse(bad, WorkDomains.isValid(bad))
        }
    }

    @Test fun leavesNormalResolutionAlone() {
        assertFalse(compat.routeToWork(activity, incoming, null))
        assertFalse(compat.routeToWork(activity, incoming, ""))
        assertFalse(compat.routeToWork(activity, incoming, "example.org"))
        assertFalse(compat.routeToWork(activity, Intent(incoming).setAction(Intent.ACTION_SEND), rules))
        assertFalse(activity.isFinishing)
        assertNull(compat.sent)
    }

    @Test fun forwardsOnlyTheOriginalUriOnce() {
        val users = shadowOf(requireNotNull(activity.getSystemService(UserManager::class.java)))
        users.addProfile(0, 10, "Work", ShadowUserManager.FLAG_MANAGED_PROFILE)
        users.setUserState(work, ShadowUserManager.UserState.STATE_RUNNING_UNLOCKED)
        assertTrue(compat.routeToWork(activity, incoming, rules))
        val sent = requireNotNull(compat.sent)
        assertEquals(ComponentName(activity, activity.javaClass), sent.component)
        assertEquals(Intent.ACTION_VIEW, sent.action)
        assertEquals(url, sent.dataString)
        assertNull(sent.extras)
        assertEquals(0, sent.flags)
        assertFalse(compat.routeToWork(activity, sent, rules))
        assertTrue(activity.isFinishing)
    }

    @Test fun unavailableWorkDoesNotOpenLocally() {
        compat.allowed = false
        assertTrue(compat.routeToWork(activity, incoming, rules))
        assertTrue(activity.isFinishing)
        assertNull(compat.sent)
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test fun lockedWorkDoesNotOpenLocally() {
        val users = shadowOf(requireNotNull(activity.getSystemService(UserManager::class.java)))
        users.addProfile(0, 10, "Work", ShadowUserManager.FLAG_MANAGED_PROFILE)
        users.setUserState(work, ShadowUserManager.UserState.STATE_RUNNING_LOCKED)
        assertTrue(compat.routeToWork(activity, incoming, rules))
        assertTrue(activity.isFinishing)
        assertNull(compat.sent)
        assertNull(shadowOf(activity).nextStartedActivity)
    }
}
