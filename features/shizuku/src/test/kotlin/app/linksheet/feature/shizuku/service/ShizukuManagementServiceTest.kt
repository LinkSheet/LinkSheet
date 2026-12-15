package app.linksheet.feature.shizuku.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import app.linksheet.api.eventbus.BroadcastEventBus
import app.linksheet.api.eventbus.IntentEventHandler
import app.linksheet.feature.shizuku.*
import app.linksheet.feature.shizuku.core.ShizukuPackageManager
import app.linksheet.feature.shizuku.preference.ShizukuManager
import app.linksheet.feature.shizuku.usecase.ShizukuManagerIdentity
import app.linksheet.feature.shizuku.usecase.ShizukuManagerIdentityUseCase
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.testSuite
import de.infix.testBalloon.integration.robolectric.RobolectricTestSuiteContent
import fe.composekit.core.PackageSignatureInfo
import fe.composekit.flag.ComponentEnabledStateFlags
import fe.linksheet.testlib.core.baseTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import rikka.shizuku.Shizuku

val ShizukuManagementServiceTestSuite by testSuite(testConfig = TestConfig.baseTest()) {
    shizukuRobolectricTestSuite<ShizukuManagementServiceTestSuiteImpl>()
}

internal class ShizukuManagementServiceTestSuiteImpl : RobolectricTestSuiteContent({
    val fixture = testFixture {
        ManagementServiceFixture().apply { initialize() }
    } closeWith { _ ->
        destroy()
    }

    fixture asParameterForEach {
        test("manager is unavailable before initialization") { fixture ->
            val uninitializedService = fixture.createService()
            assertThat(uninitializedService.buildManagerIntent()).isNull()
            uninitializedService.statusFlow.refresh()
            assertThat(uninitializedService.statusFlow.value).isEqualTo(ShizukuStatus.Unknown)
        }

        test("manager is unavailable until a check is received") { fixture ->
            assertThat(fixture.service.buildManagerIntent()).isNull()
            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus.Unknown)
            assertThat(fixture.managerFlow.subscriptionCount.value).isEqualTo(1)
        }

        test("manager launch and status follow emitted checks") { fixture ->
            val manager = createTestManager(packageName = "com.example.manager")
            fixture.emit(manager, ShizukuManagerIdentity.Verified(manager.packageName))

            assertThat(fixture.service.buildManagerIntent()?.`package`).isEqualTo(manager.packageName)
            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus(true, true, false, false))

            fixture.emit(manager, ShizukuManagerIdentity.CertMismatch)

            assertThat(fixture.service.buildManagerIntent()).isNull()
            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus(true, false, false, false))

            fixture.emit(manager, ShizukuManagerIdentity.NotInstalled)

            assertThat(fixture.service.buildManagerIntent()).isNull()
            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus.Unknown)

            val other = createTestManager(packageName = "com.example.other")
            fixture.emit(other, ShizukuManagerIdentity.Verified(other.packageName))

            assertThat(fixture.service.buildManagerIntent()?.`package`).isEqualTo(other.packageName)
            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus(true, true, false, false))
        }

        test("feature is enabled only while the emitted manager check is valid") { fixture ->
            val manager = createTestManager(packageName = "com.example.manager")
            fixture.enabledFlow.value = true
            fixture.idleMainLooper()
            assertThat(fixture.componentStates).isEqualTo(emptyList())

            fixture.emit(manager, ShizukuManagerIdentity.CertMismatch)
            assertThat(fixture.componentStates.last()).isEqualTo(ComponentEnabledStateFlags.COMPONENT_ENABLED_STATE_DISABLED)

            fixture.emit(manager, ShizukuManagerIdentity.Verified(manager.packageName))
            assertThat(fixture.componentStates.last()).isEqualTo(ComponentEnabledStateFlags.COMPONENT_ENABLED_STATE_ENABLED)

            fixture.emit(manager, ShizukuManagerIdentity.CertMismatch)
            assertThat(fixture.componentStates.last()).isEqualTo(ComponentEnabledStateFlags.COMPONENT_ENABLED_STATE_DISABLED)
        }

        test("selected manager package replacement reruns verification") { fixture ->
            val manager = createTestManager(packageName = "com.example.manager")
            fixture.enabledFlow.value = true
            fixture.emit(manager, ShizukuManagerIdentity.Verified(manager.packageName))

            fixture.installedSignature = "B"
            fixture.eventBus.dispatch(Intent(Intent.ACTION_PACKAGE_REPLACED, Uri.parse("package:${manager.packageName}")))
            fixture.idleMainLooper()

            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus(true, false, false, false))
            assertThat(fixture.componentStates.last()).isEqualTo(ComponentEnabledStateFlags.COMPONENT_ENABLED_STATE_DISABLED)
        }

        test("unrelated package changes do not rerun verification") { fixture ->
            val manager = createTestManager(packageName = "com.example.manager")
            fixture.emit(manager, ShizukuManagerIdentity.Verified(manager.packageName))

            fixture.installedSignature = "B"
            fixture.eventBus.dispatch(Intent(Intent.ACTION_PACKAGE_REPLACED, Uri.parse("package:com.example.other")))
            fixture.idleMainLooper()

            assertThat(fixture.service.statusFlow.value).isEqualTo(ShizukuStatus(true, true, false, false))
        }

        test("auto disable registration follows manager trust without duplicates") { fixture ->
            val manager = createTestManager(packageName = "com.example.manager")
            fixture.autoDisableLinkHandlers.value = true
            fixture.enabledFlow.value = true
            fixture.emit(manager, ShizukuManagerIdentity.Verified(manager.packageName))

            assertThat(fixture.eventBus.handlerCount).isEqualTo(2)

            fixture.emit(manager, ShizukuManagerIdentity.Verified(manager.packageName))
            assertThat(fixture.eventBus.handlerCount).isEqualTo(2)

            fixture.emit(manager, ShizukuManagerIdentity.CertMismatch)
            assertThat(fixture.eventBus.handlerCount).isEqualTo(1)
        }

        test("management service removes listeners on disable and lifecycle destruction") { fixture ->
            val owner = object : LifecycleOwner {
                val registry = LifecycleRegistry(this)
                override val lifecycle: Lifecycle get() = registry
            }
            val manager = createTestManager(packageName = "com.example.manager")
            val enabled = MutableStateFlow(true)
            val wrapped = FakeShizuku()
            val initialListenerCounts = listenerCounts()
            val service = ShizukuManagementService(
                enabledFlow = enabled,
                config = testUserServiceConfig,
                wrappedShizuku = wrapped,
                managerFlow = MutableStateFlow(manager),
                identityUseCase = ShizukuManagerIdentityUseCase(
                    getSignatureInfo = { PackageSignatureInfo.History(arrayOf(createSignature("A"))) }
                ),
                packageManager = ShizukuPackageManager(shellCommandExecutor = { _, _, _ -> }),
                eventBus = object : BroadcastEventBus {
                    override fun register(handler: IntentEventHandler) = Unit
                    override fun unregister(handler: IntentEventHandler) = Unit
                },
                autoDisableLinkHandlers = MutableStateFlow(false),
                getLaunchIntent = { Intent() },
                setComponentEnabledSetting = { _, _, _ -> },
            )
            owner.registry.currentState = Lifecycle.State.CREATED
            service.onAppInitialized(owner)
            fixture.idleMainLooper()
            assertThat(listenerCounts()).isEqualTo(initialListenerCounts.map { it + 1 })

            enabled.value = false
            fixture.idleMainLooper()
            assertThat(listenerCounts()).isEqualTo(initialListenerCounts)

            enabled.value = true
            fixture.idleMainLooper()
            assertThat(listenerCounts()).isEqualTo(initialListenerCounts.map { it + 1 })

            owner.registry.currentState = Lifecycle.State.DESTROYED
            fixture.idleMainLooper()
            assertThat(listenerCounts()).isEqualTo(initialListenerCounts)
            assertThat(wrapped.unbinds).isEqualTo(2)
        }
    }
})

@OptIn(ExperimentalCoroutinesApi::class)
private class ManagementServiceFixture {
    private val mainDispatcher = UnconfinedTestDispatcher()
    val managerFlow = MutableSharedFlow<ShizukuManager>(replay = 1)
    val enabledFlow = MutableStateFlow(false)
    val autoDisableLinkHandlers = MutableStateFlow(false)
    val componentStates = mutableListOf<ComponentEnabledStateFlags>()
    val eventBus = FakeBroadcastEventBus()
    var installedSignature: String? = "A"
    private val owner = object : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }
    val service = createService()

    suspend fun initialize() {
        Dispatchers.setMain(mainDispatcher)
        owner.registry.currentState = Lifecycle.State.CREATED
        service.onAppInitialized(owner)
        idleMainLooper()
    }

    fun destroy() {
        try {
            enabledFlow.value = false
            idleMainLooper()
            owner.registry.currentState = Lifecycle.State.DESTROYED
            idleMainLooper()
        } finally {
            Dispatchers.resetMain()
        }
    }

    fun createService() = ShizukuManagementService(
        enabledFlow = enabledFlow,
        config = testUserServiceConfig,
        wrappedShizuku = RealWrappedShizuku,
        managerFlow = managerFlow,
        identityUseCase = ShizukuManagerIdentityUseCase(
            getSignatureInfo = {
                installedSignature?.let { signature ->
                    PackageSignatureInfo.History(arrayOf(createSignature(signature)))
                }
            }
        ),
        packageManager = ShizukuPackageManager(shellCommandExecutor = { _, _, _ -> }),
        eventBus = eventBus,
        autoDisableLinkHandlers = autoDisableLinkHandlers,
        getLaunchIntent = { packageName -> Intent("test.launch").setPackage(packageName) },
        setComponentEnabledSetting = { _, state, _ -> componentStates.add(state) },
    )

    fun emit(manager: ShizukuManager, managerIdentity: ShizukuManagerIdentity) {
        installedSignature = when (managerIdentity) {
            is ShizukuManagerIdentity.Verified -> "A"
            ShizukuManagerIdentity.CertMismatch -> "B"
            ShizukuManagerIdentity.NotInstalled -> null
            ShizukuManagerIdentity.NotSelected -> null
        }
        check(managerFlow.tryEmit(manager))
        idleMainLooper()
    }

    fun idleMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}

private fun listenerCounts(): List<Int> = listOf("RECEIVED_LISTENERS", "DEAD_LISTENERS", "PERMISSION_LISTENERS")
    .map { name ->
        val field = Shizuku::class.java.getDeclaredField(name).apply { isAccessible = true }
        (field.get(null) as List<*>).size
    }

private class FakeBroadcastEventBus : BroadcastEventBus {
    private val handlers = mutableListOf<IntentEventHandler>()
    val handlerCount: Int
        get() = handlers.size

    override fun register(handler: IntentEventHandler) {
        handlers.add(handler)
    }

    override fun unregister(handler: IntentEventHandler) {
        handlers.remove(handler)
    }

    fun dispatch(intent: Intent) {
        val context = RuntimeEnvironment.getApplication() as Context
        for (handler in handlers) {
            handler.onReceive(context, intent)
        }
    }
}
