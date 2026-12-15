package android.os;

import androidx.annotation.Nullable;
import dev.rikka.tools.refine.RefineAs;

import java.io.FileDescriptor;

@RefineAs(IBinder.class)
public interface IBinderHidden {
    void shellCommand(FileDescriptor in, FileDescriptor out, FileDescriptor err, String[] args, @Nullable ShellCallback shellCallback, ResultReceiver resultReceiver) throws RemoteException;
}
