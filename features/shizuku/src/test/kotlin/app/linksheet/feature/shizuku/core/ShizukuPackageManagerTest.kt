package app.linksheet.feature.shizuku.core

import android.os.ResultReceiver
import app.linksheet.feature.shizuku.shizukuRobolectricTestSuite
import assertk.all
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.prop
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.testSuite
import de.infix.testBalloon.integration.robolectric.RobolectricTestSuiteContent
import fe.linksheet.testlib.core.baseTest
import fe.std.result.assert.assertFailure
import fe.std.result.assert.assertSuccess
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import java.io.FileDescriptor

val ShizukuPackageManagerTestSuite by testSuite(testConfig = TestConfig.baseTest()) {
    shizukuRobolectricTestSuite<ShizukuPackageManagerTestSuiteImpl>(portableCoroutines = true)
}

internal class ShizukuPackageManagerTestSuiteImpl : RobolectricTestSuiteContent({
    test("verify app links sends the package and returns the shell result") {
        val executor = RecordingExecutor(resultCode = 7)
        val packageManager = ShizukuPackageManager(shellCommandExecutor = executor)

        val result = packageManager.verifyAppLinks(AppLinkTarget.Package("com.example.app"))

        assertSuccess(result).isEqualTo(7)
        assertThat(executor.arguments.asList()).isEqualTo(listOf("verify-app-links", "com.example.app"))
    }

    test("verify app links omits a missing package") {
        val executor = RecordingExecutor()
        val packageManager = ShizukuPackageManager(shellCommandExecutor = executor)

        packageManager.verifyAppLinks(AppLinkTarget.All)

        assertThat(executor.arguments.asList()).isEqualTo(listOf("verify-app-links"))
    }

    test("reset app links sends the package and returns the shell result") {
        val executor = RecordingExecutor(resultCode = 3)
        val packageManager = ShizukuPackageManager(shellCommandExecutor = executor)

        val result = packageManager.resetAppLinks(AppLinkTarget.Package("com.example.app"))

        assertSuccess(result).isEqualTo(3)
        assertThat(executor.arguments.asList()).isEqualTo(listOf("reset-app-links", "com.example.app"))
    }

    test("reset app links defaults to all packages") {
        val executor = RecordingExecutor()
        val packageManager = ShizukuPackageManager(shellCommandExecutor = executor)

        packageManager.resetAppLinks(AppLinkTarget.All)

        assertThat(executor.arguments.asList()).isEqualTo(listOf("reset-app-links", "all"))
    }

    test("shell execution failures are returned as execution exceptions") {
        val cause = IllegalStateException("failed")
        val packageManager = ShizukuPackageManager(shellCommandExecutor = { _, _, _ -> throw cause })

        val result = packageManager.runPackageCommand(
            args = arrayOf("verify-app-links"),
        )

        assertFailure(result).isInstanceOf<ShizukuShellCommandException.Execution>().all {
            prop(ShizukuShellCommandException.Execution::command).isEqualTo("[verify-app-links]")
            prop(ShizukuShellCommandException.Execution::cause)
                .isNotNull()
                .isInstanceOf<IllegalStateException>()
                .prop(Throwable::message)
                .isEqualTo(cause.message)
        }
    }

    test("missing shell results return a timeout exception") {
        val packageManager = ShizukuPackageManager(shellCommandExecutor = { _, _, _ -> })

        val result = packageManager.runPackageCommand(
            args = arrayOf("verify-app-links"),
        )

        assertFailure(result).isInstanceOf<ShizukuShellCommandException.Timeout>()
            .prop(ShizukuShellCommandException.Timeout::command)
            .isEqualTo("[verify-app-links]")
    }

    test("cancellation is propagated") {
        val packageManager = ShizukuPackageManager(shellCommandExecutor = { _, _, _ -> })
        val command = launch(start = CoroutineStart.UNDISPATCHED) {
            packageManager.runPackageCommand(arrayOf("verify-app-links"))
        }

        command.cancel()
        command.join()

        assertThat(command.isCancelled).isEqualTo(true)
    }
})

private class RecordingExecutor(
    private val resultCode: Int = 0,
) : ShellCommandExecutor {
    lateinit var arguments: Array<String>

    override fun execute(args: Array<String>, output: FileDescriptor, resultReceiver: ResultReceiver) {
        arguments = args.copyOf()
        resultReceiver.send(resultCode, null)
    }
}
