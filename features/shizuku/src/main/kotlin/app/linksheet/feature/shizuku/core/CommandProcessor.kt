package app.linksheet.feature.shizuku.core

import android.os.Build
import androidx.annotation.RequiresApi
import app.linksheet.feature.shizuku.IShizukuUserService
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration.Companion.milliseconds

class CommandProcessor(
    private val allowed: Flow<Boolean>,
    private val userServiceFlow: StateFlow<IShizukuUserService?>,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val logger = Logger("CommandProcessor")
    private val commandQueue = Channel<ShizukuCommand<*>>(Channel.UNLIMITED)
    private var job: Job? = null

    fun init() = scope.launch {
        allowed.combine(userServiceFlow) { allowed, userService -> allowed to userService }
            .distinctUntilChanged()
            .collect { (allowed, service) ->
                logger.debug { "commandProcessor collect($allowed, $service)" }
                updateActive(allowed, service)
            }
    }

    suspend fun updateActive(allowed: Boolean, userService: IShizukuUserService?) {
        job?.cancelAndJoin()
        var queuedCommand = commandQueue.tryReceive()
        while (queuedCommand.isSuccess) {
            queuedCommand = commandQueue.tryReceive()
        }

        if (allowed && userService != null) {
            job = scope.launch(dispatcher) { process(userService) }
        }
    }

    private suspend fun process(userService: IShizukuUserService) {
        while (currentCoroutineContext().isActive) {
            val cmd = commandQueue.receive()
            logger.debug { "received cmd $cmd" }
            cmd.execute(userService)
        }
    }

    fun enqueue(cmd: ShizukuCommand<*>) {
        commandQueue.trySend(cmd)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    suspend fun reset(resultHandler: (Int) -> Unit) {
        enqueue(
            ShizukuCommand(
                command = { reset("all") },
                resultHandler = resultHandler
            )
        )
        delay(5000.milliseconds)
        enqueue(
            ShizukuCommand(
                command = { verify(null) },
                resultHandler = resultHandler
            )
        )
    }
}
