package app.linksheet.feature.shizuku.core

import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.ResultReceiver
import android.util.Log
import app.linksheet.feature.shizuku.extension.wrapShizuku
import fe.std.result.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.SystemServiceHelper
import java.io.File
import java.io.FileDescriptor
import kotlin.time.Duration.Companion.seconds

class ShizukuPackageManager(
    private val shellCommandExecutor: ShellCommandExecutor
) {
    companion object {
        private const val TAG = "ShizukuPackageManager"
    }

    suspend fun verifyAppLinks(target: AppLinkTarget): StdResult<Int> {
        val cmd = "verify-app-links"
        val args = when (target) {
            AppLinkTarget.All -> arrayOf(cmd)
            is AppLinkTarget.Package -> arrayOf(cmd, target.packageName)
        }
        return runPackageCommand(args)
    }

    suspend fun resetAppLinks(target: AppLinkTarget): StdResult<Int> {
        val packageName = when (target) {
            AppLinkTarget.All -> "all"
            is AppLinkTarget.Package -> target.packageName
        }
        val args = arrayOf("reset-app-links", packageName)
        return runPackageCommand(args)
    }

    internal suspend fun runPackageCommand(
        args: Array<String>,
    ): StdResult<Int> {
        val command = args.contentToString()
        Log.d(TAG, "Running $command")

        val resultCode = CompletableDeferred<Int>()
        val resultReceiver = object : ResultReceiver(null) {
            override fun onReceiveResult(code: Int, data: Bundle?) {
                resultCode.complete(code)
            }
        }

        val executionResult = tryCatch {
            ParcelFileDescriptor.open(File("/dev/null"), ParcelFileDescriptor.MODE_READ_WRITE).use { output ->
                shellCommandExecutor.execute(args, output.fileDescriptor, resultReceiver)
            }
        }

        if (executionResult.isFailure()) {
            val throwable = executionResult.exception
            Log.e(TAG, "Failed $command", throwable)
            return +ShizukuShellCommandException.Execution(command, throwable)
        }

        val code = withTimeoutOrNull(30.seconds) { resultCode.await() }
            ?: return +ShizukuShellCommandException.Timeout(command)

        Log.d(TAG, "runPackageCommand: args=$command, code=$code")
        return code.success
    }
}

sealed interface AppLinkTarget {
    @JvmInline
    value class Package(val packageName: String) : AppLinkTarget
    object All : AppLinkTarget
}

sealed class ShizukuShellCommandException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Timeout(val command: String) : ShizukuShellCommandException(
        "Package manager shell command timed out: $command"
    )

    class Execution(val command: String, cause: Throwable) : ShizukuShellCommandException(
        "Package manager shell command failed: $command",
        cause
    )
}

fun interface ShellCommandExecutor {
    fun execute(args: Array<String>, output: FileDescriptor, resultReceiver: ResultReceiver)
}

object RealShellCommandExecutor : ShellCommandExecutor {
    override fun execute(args: Array<String>, output: FileDescriptor, resultReceiver: ResultReceiver) {
        val binder = SystemServiceHelper.getSystemService("package").wrapShizuku()
        BinderProxy.shellCommand(binder, output, output, output, args, null, resultReceiver)
    }
}
