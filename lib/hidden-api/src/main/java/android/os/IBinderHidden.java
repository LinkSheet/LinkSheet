package android.os;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import dev.rikka.tools.refine.RefineAs;

import java.io.FileDescriptor;

@RefineAs(IBinder.class)
public class IBinderHidden {
    public void shellCommand(@Nullable FileDescriptor in, @Nullable FileDescriptor out,
            @Nullable FileDescriptor err, @NonNull String[] args, @Nullable ShellCallback callback,
            @NonNull ResultReceiver resultReceiver) throws RemoteException {
        throw new UnsupportedOperationException();
    }
}
