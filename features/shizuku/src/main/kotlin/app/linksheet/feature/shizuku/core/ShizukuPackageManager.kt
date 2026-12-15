package app.linksheet.feature.shizuku.core

import android.os.Bundle
import android.os.IBinderHidden
import android.os.ParcelFileDescriptor
import android.os.ResultReceiver
import android.util.Log
import app.linksheet.feature.shizuku.extension.wrapShizuku
import dev.rikka.tools.refine.Refine
import rikka.shizuku.SystemServiceHelper
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

object ShizukuPackageManager {
    private const val TAG = "ShizukuPackageManager"
    private const val COMMAND_TIMEOUT_SECONDS = 30L

    fun verifyAppLinks(packageName: String?): Int {
        val args = listOfNotNull("verify-app-links", packageName).toTypedArray()
        return runPackageCommand(args)
    }

    fun resetAppLinks(packageName: String?): Int {
        return runPackageCommand(arrayOf("reset-app-links", packageName ?: "all"))
    }

    private fun runPackageCommand(args: Array<String>): Int {
        val binder = SystemServiceHelper.getSystemService("package").wrapShizuku()
        val packageManager = Refine.unsafeCast<IBinderHidden>(binder)
        return runPackageCommand(packageManager, args)
    }

    internal fun runPackageCommand(packageManager: IBinderHidden, args: Array<String>): Int {
        val resultCode = AtomicInteger()
        val resultLatch = CountDownLatch(1)
        val resultReceiver = object : ResultReceiver(null) {
            override fun onReceiveResult(code: Int, data: Bundle?) {
                resultCode.set(code)
                resultLatch.countDown()
            }
        }

        ParcelFileDescriptor.open(File("/dev/null"), ParcelFileDescriptor.MODE_READ_WRITE).use { output ->
            packageManager.shellCommand(
                null,
                output.fileDescriptor,
                output.fileDescriptor,
                args,
                null,
                resultReceiver
            )
        }

        val completed = resultLatch.await(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        check(completed) { "Package manager shell command timed out: ${args.contentToString()}" }

        val code = resultCode.get()
        Log.d(TAG, "runPackageCommand: args=${args.contentToString()}, code=$code")
        return code
    }
}
