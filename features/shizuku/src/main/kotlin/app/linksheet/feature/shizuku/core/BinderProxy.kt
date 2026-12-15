package app.linksheet.feature.shizuku.core

import android.os.Build
import android.os.IBinder
import android.os.RemoteException
import android.os.ResultReceiver
import java.io.FileDescriptor

object BinderProxy {
    @Throws(RemoteException::class)
    fun shellCommand(
        b: IBinder?,
        `in`: FileDescriptor?, out: FileDescriptor?, err: FileDescriptor?,
        args: Array<String?>?, callback: ShellCallback?,
        resultReceiver: ResultReceiver?
    ) {
        val binderHidden: IBinderHidden = Refine.unsafeCast(b)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binderHidden.shellCommand(`in`, out, err, args, callback, resultReceiver)
        } else binderHidden.shellCommand(`in`, out, err, args, resultReceiver)
    }
}
