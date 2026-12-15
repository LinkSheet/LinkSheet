package app.linksheet.feature.shizuku.core

import android.os.*
import dev.rikka.tools.refine.Refine
import java.io.FileDescriptor

object BinderProxy {
    @Throws(RemoteException::class)
    fun shellCommand(
        binder: IBinder?,
        fdIn: FileDescriptor?,
        fdOut: FileDescriptor?,
        fdErr: FileDescriptor?,
        args: Array<String>?,
        callback: ShellCallback?,
        resultReceiver: ResultReceiver?
    ) {
        val binderHidden = Refine.unsafeCast<IBinderHidden>(binder)
        binderHidden.shellCommand(fdIn, fdOut, fdErr, args, callback, resultReceiver)
    }
}
