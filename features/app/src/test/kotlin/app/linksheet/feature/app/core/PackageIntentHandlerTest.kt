package app.linksheet.feature.app.core

import android.net.Uri
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.feature.app.fake.MangaExtensionsPackageInfoFake
import app.linksheet.feature.app.fake.PackageInfoFakes
import app.linksheet.feature.app.fake.TurritPackageInfoFake
import app.linksheet.feature.app.fake.YatsePackageInfoFake
import app.linksheet.feature.app.util.asDescriptors
import app.linksheet.feature.app.util.flatResolveInfos
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isNotNull
import fe.linksheet.testlib.core.BaseUnitTest
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
internal class PackageIntentHandlerTest : BaseUnitTest {

    @org.junit.Test
    fun `test trampoline activity correctly handled`() {
        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
            queryIntentActivities = { _, _ -> YatsePackageInfoFake.resolveInfos },
            resolveActivity = { _, _ -> null },
            isLinkSheetCompat = { false },
            isSelf = { false },
        )

        val handlers = handler.findHandlers(Uri.parse("https://www.youtube.com/watch?v=evIpx9Onc2c"), null)

        assertThat(handlers.asDescriptors()).containsExactly(
            "org.leetzone.android.yatsewidgetfree/org.leetzone.android.yatsewidget.ui.activity.SendToActivity:",
            "org.leetzone.android.yatsewidgetfree/.QueueToActivity:org.leetzone.android.yatsewidget.ui.activity.SendToActivity"
        )
    }

    @org.junit.Test
    fun `test non-exported activities are ignored`() {
        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
            queryIntentActivities = { _, _ -> TurritPackageInfoFake.PackageInfo.resolveInfos },
            resolveActivity = { _, _ -> null },
            isLinkSheetCompat = { false },
            isSelf = { false },
        )

        val handlers = handler.findHandlers(Uri.parse("https://t.me/magiskalpha"), null)
        assertThat(handlers.asDescriptors()).containsExactly(
            "org.telegram.group/org.telegram.ui.LaunchActivity:"
        )
    }

    @org.junit.Test
    fun `test find all http browsable`() {
        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
            queryIntentActivities = { _, _ -> PackageInfoFakes.allBrowsers.flatResolveInfos() },
            resolveActivity = { _, _ -> null },
            isLinkSheetCompat = { false },
            isSelf = { false },
        )

        assertThat(handler.findHttpBrowsable(null))
            .isNotNull()
            .transform { it.asDescriptors() }
            .containsExactly(
                "com.mi.globalbrowser/com.sec.android.app.sbrowser.SBrowserLauncherActivity:",
                "com.duckduckgo.mobile.android/com.duckduckgo.app.dispatchers.IntentDispatcherActivity:",
                "com.android.chrome/com.google.android.apps.chrome.Main:"
            )
    }
//    @org.junit.Test
//    fun `test http browsable with asterisk host is correctly handled`() {
//        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
//            queryIntentActivities = { _, _ -> MpvExPackageInfoFake.PackageInfo.resolveInfos },
//            resolveActivity = { _, _ -> null },
//            isLinkSheetCompat = { false },
//            isSelf = { false },
//        )
//        val handlers = handler.findHttpBrowsable(null)
//    }

    @org.junit.Test
    fun `test relative activities are correctly handled`() {
        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
            queryIntentActivities = { _, _ -> MangaExtensionsPackageInfoFake.resolveInfos },
            resolveActivity = { _, _ -> null },
            isLinkSheetCompat = { false },
            isSelf = { false },
        )

        val handlers = handler.findHttpBrowsable(null)
        assertThat(handlers.asDescriptors()).containsExactly(
            "eu.kanade.tachiyomi.extension/.all.anyweb.AnyWebUrlActivity:",
            "eu.kanade.tachiyomi.extension/.all.anyweb.AnyWebIndexUrlActivity:"
        )
    }

    @org.junit.Test
    fun `test activities are correctly deduplicated`() {
        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
            queryIntentActivities = { _, _ -> PackageInfoFakes.DuckDuckGoBrowser.resolveInfos },
            resolveActivity = { _, _ -> null },
            isLinkSheetCompat = { false },
            isSelf = { false },
        )

        val handlers = handler.findHttpBrowsable(null)
        assertThat(handlers.asDescriptors()).containsExactly("com.duckduckgo.mobile.android/com.duckduckgo.app.dispatchers.IntentDispatcherActivity:")
    }

//    @org.junit.Test
//    fun `test find supported hosts`() {
//        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
//            queryIntentActivities = { _, _ -> PackageInfoFakes.Pepper.resolveInfos },
//            resolveActivity = { _, _ -> null },
//            isLinkSheetCompat = { false },
//            isSelf = { false },
//        )
//
//        assertThat(handler.findSupportedHosts(PackageInfoFakes.Pepper.packageInfo.packageName)).containsExactlyInAnyOrder(
//            "www.pepper.pl",
//            "pl.dea.ls"
//        )
//    }
//
//    @org.junit.Test
//    fun `test find supported hosts 2`() {
//        val handler: PackageIntentHandler = DefaultPackageIntentHandler(
//            queryIntentActivities = { _, _ -> PackageInfoFakes.Youtube.resolveInfos },
//            resolveActivity = { _, _ -> null },
//            isLinkSheetCompat = { false },
//            isSelf = { false },
//        )
//        assertThat(handler.findSupportedHosts(PackageInfoFakes.Youtube.packageInfo.packageName)).containsExactlyInAnyOrder(
//            "youtube.com",
//            "www.youtube.com",
//            "youtu.be",
//            "studio.youtube.com",
//            "m.youtube.com"
//        )
//    }
}
