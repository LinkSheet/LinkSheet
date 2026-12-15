package app.linksheet.feature.shizuku.service

import androidx.lifecycle.LifecycleOwner
import fe.android.lifecycle.LifecycleAwareService

class ShizukuClient : LifecycleAwareService {
    override suspend fun onAppInitialized(owner: LifecycleOwner) {
    }
}
