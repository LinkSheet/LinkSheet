package app.linksheet.feature.shizuku

import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import app.linksheet.feature.shizuku.preference.ShizukuManager
import app.linksheet.feature.shizuku.service.UserServiceConfig
import app.linksheet.feature.shizuku.service.WrappedShizuku
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.TestSuiteScope
import de.infix.testBalloon.integration.robolectric.RobolectricTestSuiteContent
import de.infix.testBalloon.integration.robolectric.robolectric
import de.infix.testBalloon.integration.robolectric.robolectricTestSuite
import fe.composekit.core.HexSha256Hash
import fe.std.result.StdResult
import fe.std.result.tryCatch
import rikka.shizuku.Shizuku
import java.security.MessageDigest

internal val testUserServiceConfig = UserServiceConfig(
    packageName = "app.linksheet",
    versionCode = 1,
    debuggable = false,
    tag = "test",
)

internal inline fun <reified Content : RobolectricTestSuiteContent> TestSuiteScope.shizukuRobolectricTestSuite(
    portableCoroutines: Boolean = false,
) {
    robolectricTestSuite<Content>(
        "API level ${Build.VERSION_CODES.BAKLAVA}",
        testConfig = TestConfig.robolectric {
            sdk = Build.VERSION_CODES.BAKLAVA
            if (portableCoroutines) {
                portablePackages += "kotlinx.coroutines"
            }
        }
    )
}

internal fun createCertificateHash(value: String): HexSha256Hash {
    val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return HexSha256Hash(digest.toHexString())
}

internal fun createSignature(value: String): Signature {
    return Signature(value.toByteArray(Charsets.UTF_8))
}

internal fun createTestManager(packageName: String, certificateValue: String = "A"): ShizukuManager {
    return ShizukuManager(packageName, listOf(createCertificateHash(certificateValue).value))
}

internal class FakeShizuku : WrappedShizuku {
    var binds = 0
    var unbinds = 0
    var permissionRequests = 0
    var failBind = false
    var failPermissionRequest = false

    override fun getUid(): StdResult<Int> = tryCatch { 0 }
    override fun pingBinder(): StdResult<Boolean> = tryCatch { true }
    override fun checkSelfPermission(): StdResult<Int> = tryCatch { PackageManager.PERMISSION_GRANTED }
    override fun requestPermission(code: Int): StdResult<Unit> = tryCatch {
        permissionRequests++
        check(!failPermissionRequest)
    }

    override fun unbindUserService(args: Shizuku.UserServiceArgs, conn: ServiceConnection): StdResult<Unit> = tryCatch {
        unbinds++
    }

    override fun bindUserService(args: Shizuku.UserServiceArgs, conn: ServiceConnection): StdResult<Unit> = tryCatch {
        binds++
        check(!failBind)
    }
}
