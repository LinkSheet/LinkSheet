package app.linksheet.feature.shizuku.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import app.linksheet.api.eventbus.BroadcastEventBus
import app.linksheet.api.eventbus.IntentEventHandler
import app.linksheet.feature.shizuku.IShizukuUserService
import app.linksheet.feature.shizuku.core.AutoDisableHandler
import app.linksheet.feature.shizuku.core.AppLinkTarget
import app.linksheet.feature.shizuku.core.CommandProcessor
import app.linksheet.feature.shizuku.core.ShizukuPackageManager
import app.linksheet.feature.shizuku.preference.ShizukuManager
import app.linksheet.feature.shizuku.usecase.ShizukuManagerIdentity
import app.linksheet.feature.shizuku.usecase.ShizukuManagerIdentityUseCase
import app.linksheet.feature.shizuku.usecase.ShizukuManagerWithIdentity
import app.linksheet.feature.shizuku.usecase.isUsable
import fe.android.lifecycle.LifecycleAwareService
import fe.composekit.core.AndroidVersion
import fe.composekit.flag.ComponentEnabledFlags
import fe.composekit.flag.ComponentEnabledStateFlags
import fe.composekit.intent.buildIntent
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.linksheet.util.IntentFilters
import fe.std.coroutines.RefreshableStateFlow
import fe.std.coroutines.asStateFlow
import fe.std.result.StdResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import kotlin.time.Duration.Companion.milliseconds

@MainThread
class ShizukuManagementService(
    private val enabledFlow: StateFlow<Boolean>,
    private val config: UserServiceConfig,
    private val wrappedShizuku: WrappedShizuku,
    private val managerFlow: Flow<ShizukuManager>,
    private val identityUseCase: ShizukuManagerIdentityUseCase,
    private val packageManager: ShizukuPackageManager,
    private val eventBus: BroadcastEventBus,
    private val autoDisableLinkHandlers: StateFlow<Boolean>,
    private val getLaunchIntent: (String) -> Intent?,
    private val setComponentEnabledSetting: (ComponentName, ComponentEnabledStateFlags, ComponentEnabledFlags) -> Unit,
) : LifecycleAwareService, IntentEventHandler {
    companion object {
        private const val MANAGER_ACTIVITY_CLASS = "moe.shizuku.manager.MainActivity"
    }

    private val shizukuProviderComponent = ComponentName(config.packageName, "rikka.shizuku.ShizukuProvider")
    private val logger = Logger("ShizukuManagementService")
    private var clientFlow = MutableStateFlow<ShizukuClient?>(null)
    private val statusRefreshRequests = MutableSharedFlow<Unit>(replay = 1)
    private var commandProcessor: CommandProcessor? = null

    private val managerState = MutableStateFlow<ShizukuManagerWithIdentity?>(null)

    private val managerIdentity: ShizukuManagerIdentity?
        get() = managerState.value?.identity

    private val _userServiceFlow = MutableStateFlow<IShizukuUserService?>(null)
    val userServiceFlow = _userServiceFlow.asStateFlow()

    private val _statusFlow = RefreshableStateFlow(ShizukuStatus.Unknown) {
        computeShizukuStatus()
    }
    val statusFlow = _statusFlow.asStateFlow()

    override val filter = IntentFilters.packageState

    override suspend fun onAppInitialized(owner: LifecycleOwner) {
        eventBus.register(this)
        identityUseCase.observeManagersWithIdentity(managerFlow)
            .onEach { managerState.value = it }
            .launchIn(owner.lifecycleScope)

        val allowedFlow = enabledFlow.combine(managerState.filterNotNull()) { enabled, manager ->
            enabled && manager.identity.isUsable
        }

        owner.lifecycleScope.launch {
            try {
                allowedFlow
                    .collect { allowed ->
                        clientFlow.value = handleFeatureEnabled(clientFlow.value, allowed)
                        statusRefreshRequests.emit(Unit)
                    }
            } finally {
                clientFlow.value?.let(::closeClient)
                clientFlow.value = null
            }
        }
        owner.lifecycleScope.launch {
            statusRefreshRequests.collect { _statusFlow.refresh() }
        }

        if (AndroidVersion.isAtLeastApi31S()) {
            AutoDisableHandler(
                eventBus,
                allowedFlow,
                autoDisableLinkHandlers,
                owner.lifecycleScope,
                ::isBindingAllowed
            ).init()
            commandProcessor = CommandProcessor(allowedFlow, userServiceFlow, owner.lifecycleScope)
            commandProcessor?.init()
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    suspend fun reset(resultHandler: (StdResult<Int>) -> Unit) {
//        commandProcessor?.reset(resultHandler)
        val resetResult = packageManager.resetAppLinks(AppLinkTarget.All)
        resultHandler(resetResult)

        delay(5000.milliseconds)

        val verifyResult = packageManager.verifyAppLinks(AppLinkTarget.All)
        resultHandler(verifyResult)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val packageName = intent.data?.schemeSpecificPart ?: return

        managerState.update { current ->
            if (current == null) return@update null
            if (current.manager.packageName != packageName) return@update current

            current.copy(
                identity = identityUseCase.checkManager(current.manager)
            )
        }
    }

    fun buildManagerIntent(): Intent? {
        val managerIdentity = managerIdentity
        if (managerIdentity !is ShizukuManagerIdentity.Verified) return null

        val launchIntent = getLaunchIntent(managerIdentity.packageName)
        if (launchIntent != null) return launchIntent

        return buildIntent(
            action = Intent.ACTION_VIEW,
            componentName = ComponentName(managerIdentity.packageName, MANAGER_ACTIVITY_CLASS)
        )
    }

    private fun computeShizukuStatus(): ShizukuStatus {
        val managerIdentity = managerIdentity ?: return ShizukuStatus.Unknown
        if (managerIdentity is ShizukuManagerIdentity.NotSelected || managerIdentity is ShizukuManagerIdentity.NotInstalled) {
            return ShizukuStatus(installed = false, validSignature = false, running = false, permission = false)
        }
        if (managerIdentity is ShizukuManagerIdentity.CertMismatch) {
            return ShizukuStatus(installed = true, validSignature = false, running = false, permission = false)
        }

        val running = isShizukuRunning()
        return ShizukuStatus(
            installed = true,
            validSignature = true,
            running = running,
            permission = if (running) checkPermission() else false
        )
    }

    fun requestPermission() {
        clientFlow.value?.requestPermission()
    }

    fun isShizukuRunning(): Boolean {
        return clientFlow.value?.isShizukuRunning() == true
    }

    fun checkPermission(): Boolean {
        return clientFlow.value?.checkPermission() == true
    }

    private fun handleFeatureEnabled(client: ShizukuClient?, enable: Boolean): ShizukuClient? {
        logger.debug { "Setting $shizukuProviderComponent state to $enable" }
        if (enable) {
            setComponentEnabledSetting(
                shizukuProviderComponent,
                ComponentEnabledStateFlags.COMPONENT_ENABLED_STATE_ENABLED,
                ComponentEnabledFlags.DONT_KILL_APP
            )
            if (client != null) return client

            val client = ShizukuClient(
                config,
                wrappedShizuku,
                _userServiceFlow,
                requestStatusRefresh = { statusRefreshRequests.tryEmit(Unit) },
                isBindingAllowed = ::isBindingAllowed
            )
            Shizuku.addBinderReceivedListenerSticky(client)
            Shizuku.addBinderDeadListener(client)
            Shizuku.addRequestPermissionResultListener(client)
            return client
        }

        client?.let(::closeClient)
        _userServiceFlow.tryEmit(null)
        setComponentEnabledSetting(
            shizukuProviderComponent,
            ComponentEnabledStateFlags.COMPONENT_ENABLED_STATE_DISABLED,
            ComponentEnabledFlags.DONT_KILL_APP
        )
        return null
    }

    private fun closeClient(client: ShizukuClient) {
        client.close()
        Shizuku.removeBinderReceivedListener(client)
        Shizuku.removeBinderDeadListener(client)
        Shizuku.removeRequestPermissionResultListener(client)
    }

    private fun isBindingAllowed(): Boolean {
        return enabledFlow.value && managerIdentity?.isUsable == true
    }
}
