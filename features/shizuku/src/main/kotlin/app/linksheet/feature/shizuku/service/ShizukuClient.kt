package app.linksheet.feature.shizuku.service

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.annotation.MainThread
import app.linksheet.feature.shizuku.IShizukuUserService
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.std.result.getOrNull
import fe.std.result.isFailure
import kotlinx.coroutines.flow.MutableStateFlow
import rikka.shizuku.Shizuku

@MainThread
class ShizukuClient(
    config: UserServiceConfig,
    private val wrappedShizuku: WrappedShizuku,
    private val userServiceFlow: MutableStateFlow<IShizukuUserService?>,
    private val requestStatusRefresh: () -> Unit,
    private val isBindingAllowed: () -> Boolean,
) : Shizuku.OnRequestPermissionResultListener, Shizuku.OnBinderReceivedListener, Shizuku.OnBinderDeadListener,
    ServiceConnection {

    companion object {
        internal const val REQUEST_CODE = 10000
    }

    private val logger = Logger("ShizukuClient")
    private var bindingState = ClientState.Idle
    private val closed: Boolean
        get() = bindingState == ClientState.Closed

    private val serviceArgs = Shizuku.UserServiceArgs(ComponentName(config.packageName, ShizukuUserService::class.java.name))
        .version(config.versionCode)
        .processNameSuffix("shizuku")
        .debuggable(config.debuggable)
        .daemon(false)
        .tag("${config.tag}_shizuku")

    fun checkPermission(): Boolean {
        if (closed) return false
        return wrappedShizuku.checkSelfPermission().getOrNull() == PackageManager.PERMISSION_GRANTED
    }

    fun isShizukuRunning(): Boolean {
        if (closed) return false
        return wrappedShizuku.pingBinder().getOrNull() == true
    }

    fun requestPermission() {
        processEvent(ClientEvent.RequestPermission)
    }

    fun close() {
        processEvent(ClientEvent.Close)
    }

    private fun processEvent(event: ClientEvent) {
        logger.debug { "processEvent: $event, closed=$closed" }
        val allowed = isBindingAllowed()
        val permissionGranted = when (event) {
            ClientEvent.BinderReceived, is ClientEvent.BindingDied -> allowed && checkPermission()
            is ClientEvent.PermissionRequestResult -> event.grantResult == PackageManager.PERMISSION_GRANTED
            else -> false
        }

        (val nextState, val effects) = reduceShizukuClientState(
            state = bindingState,
            event = event,
            allowed = allowed,
            permissionGranted = permissionGranted,
        ) ?: return
        bindingState = nextState
        for (effect in effects) {
            execute(effect)
        }
    }

    private fun execute(effect: Effect) {
        when (effect) {
            Effect.Bind -> {
                val result = wrappedShizuku.bindUserService(serviceArgs, this)
                if (result.isFailure()) {
                    logger.error("Failed to bind Shizuku user service", result.exception)
                    processEvent(ClientEvent.BindFailed)
                }
            }

            Effect.Unbind -> {
                val pingBinderResult = wrappedShizuku.pingBinder()
                if (pingBinderResult.getOrNull() == true) {
                    val unbindResult = wrappedShizuku.unbindUserService(serviceArgs, this)
                    if (unbindResult.isFailure()) {
                        logger.error("Failed to unbind Shizuku user service", unbindResult.exception)
                    }
                }

                userServiceFlow.tryEmit(null)
            }
            Effect.RefreshStatus -> requestStatusRefresh()
            Effect.RequestPermission -> {
                val result = wrappedShizuku.requestPermission(REQUEST_CODE)
                if (result.isFailure()) {
                    logger.error("Failed to request Shizuku permission", result.exception)
                }
            }

            Effect.ClearService -> userServiceFlow.tryEmit(null)
            is Effect.PublishService -> {
                val userService = IShizukuUserService.Stub.asInterface(effect.service)
                userServiceFlow.tryEmit(userService)
            }
        }
    }

    override fun onServiceConnected(name: ComponentName, service: IBinder) {
        processEvent(ClientEvent.ServiceConnected(name, service))
    }

    override fun onServiceDisconnected(name: ComponentName) {
        processEvent(ClientEvent.ServiceDisconnected(name))
    }

    override fun onBindingDied(name: ComponentName) {
        processEvent(ClientEvent.BindingDied(name))
    }

    override fun onBinderReceived() {
        processEvent(ClientEvent.BinderReceived)
    }

    override fun onBinderDead() {
        processEvent(ClientEvent.BinderDead)
    }

    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
        processEvent(ClientEvent.PermissionRequestResult(requestCode, grantResult))
    }
}

internal enum class ClientState {
    Idle, Binding, Bound, AwaitingReconnection, Closed,
}

internal sealed interface ClientEvent {
    data object BinderDead : ClientEvent
    data object BinderReceived : ClientEvent
    data object RequestPermission : ClientEvent
    data object BindFailed : ClientEvent
    data object Close : ClientEvent
    data class PermissionRequestResult(val requestCode: Int, val grantResult: Int) : ClientEvent
    data class BindingDied(val name: ComponentName) : ClientEvent
    data class ServiceDisconnected(val name: ComponentName) : ClientEvent
    data class ServiceConnected(val name: ComponentName, val service: IBinder) : ClientEvent
}

internal sealed interface Effect {
    data object Bind : Effect
    data object Unbind : Effect
    data object RefreshStatus : Effect
    data object RequestPermission : Effect
    data object ClearService : Effect
    data class PublishService(val service: IBinder) : Effect
}

internal data class Transition(
    val nextState: ClientState,
    val effects: List<Effect> = emptyList(),
)

internal fun reduceShizukuClientState(
    state: ClientState,
    event: ClientEvent,
    allowed: Boolean,
    permissionGranted: Boolean,
): Transition? {
    if (state == ClientState.Closed) {
        return null
    }
    if (event is ClientEvent.Close) {
        return Transition(ClientState.Closed, [Effect.Unbind])
    }
    if (!allowed) {
        return Transition(ClientState.Idle, [Effect.Unbind, Effect.RefreshStatus])
    }

    return when (event) {
        is ClientEvent.PermissionRequestResult if event.requestCode != ShizukuClient.REQUEST_CODE -> {
            null
        }
        is ClientEvent.ServiceDisconnected if state == ClientState.Idle -> {
            null
        }
        ClientEvent.BindFailed -> {
            if (state == ClientState.Binding) {
                Transition(ClientState.Idle)
            } else {
                null
            }
        }
        ClientEvent.BinderDead -> {
            Transition(ClientState.Idle, [Effect.ClearService, Effect.RefreshStatus])
        }
        ClientEvent.BinderReceived if state == ClientState.Idle && permissionGranted -> {
            Transition(ClientState.Binding, [Effect.Bind, Effect.RefreshStatus])
        }
        is ClientEvent.PermissionRequestResult if state == ClientState.Idle && permissionGranted -> {
            Transition(ClientState.Binding, [Effect.Bind, Effect.RefreshStatus])
        }
        ClientEvent.BinderReceived, is ClientEvent.PermissionRequestResult -> {
            Transition(state, [Effect.RefreshStatus])
        }
        is ClientEvent.BindingDied if permissionGranted -> {
            Transition(ClientState.Binding, [Effect.Unbind, Effect.Bind])
        }
        is ClientEvent.BindingDied -> {
            Transition(ClientState.Idle, [Effect.Unbind])
        }
        is ClientEvent.ServiceConnected if state == ClientState.Idle -> {
            Transition(state, [Effect.Unbind])
        }
        is ClientEvent.ServiceConnected -> {
            Transition(ClientState.Bound, [Effect.PublishService(event.service)])
        }
        is ClientEvent.ServiceDisconnected -> {
            Transition(ClientState.AwaitingReconnection, [Effect.ClearService])
        }
        ClientEvent.RequestPermission -> {
            Transition(state, [Effect.RequestPermission])
        }
    }
}
