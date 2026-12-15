package app.linksheet.feature.shizuku.core

import android.content.Context
import android.content.Intent
import app.linksheet.api.eventbus.BroadcastEventBus
import app.linksheet.api.eventbus.IntentEventHandler
import fe.composekit.core.AndroidVersion
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.linksheet.util.IntentFilters
import fe.std.result.tryCatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch


class AutoDisableHandlerFeature(
    private val eventBus: BroadcastEventBus,
    private val allowed: Flow<Boolean>,
    private val autoDisableLinkHandlers: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val isAllowed: () -> Boolean,
) : IntentEventHandler {
    private val logger = Logger("AutoDisableHandler")

    fun init() = scope.launch {
        try {
            allowed.combine(autoDisableLinkHandlers) { allowed, autoDisable -> allowed && autoDisable }
                .distinctUntilChanged()
                .collect { register ->
                    if (register) {
                        eventBus.register(this@AutoDisableHandlerFeature)
                    } else {
                        eventBus.unregister(this@AutoDisableHandlerFeature)
                    }
                }
        } finally {
            eventBus.unregister(this@AutoDisableHandlerFeature)
        }
    }

    override val filter = IntentFilters.packageState

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_PACKAGE_ADDED) return
        val packageName = intent.data?.schemeSpecificPart ?: return

        if (!isAllowed()) return
        if (!AndroidVersion.isAtLeastApi31S()) return
        logger.debug("Disabling link handling for $packageName")
        // TODO: Handle dead binder etc.
        tryCatch {
            ShizukuDomainVerification.setDomainVerificationLinkHandlingAllowed(
                packageName,
                false
            )
        }
    }
}
