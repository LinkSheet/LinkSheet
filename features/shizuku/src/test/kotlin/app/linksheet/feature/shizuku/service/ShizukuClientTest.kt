package app.linksheet.feature.shizuku.service

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Binder
import app.linksheet.feature.shizuku.FakeShizuku
import app.linksheet.feature.shizuku.IShizukuUserService
import app.linksheet.feature.shizuku.shizukuRobolectricTestSuite
import app.linksheet.feature.shizuku.testUserServiceConfig
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import assertk.assertions.isSameInstanceAs
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.testSuite
import de.infix.testBalloon.integration.robolectric.RobolectricTestSuiteContent
import fe.linksheet.testlib.core.baseTest
import kotlinx.coroutines.flow.MutableStateFlow

val ShizukuClientTestSuite by testSuite(testConfig = TestConfig.baseTest()) {
    shizukuRobolectricTestSuite<ShizukuClientTestSuiteImpl>(portableCoroutines = true)
}

internal class ShizukuClientTestSuiteImpl : RobolectricTestSuiteContent({
    val component = ComponentName("app.linksheet", "service")
    val eventFactories = listOf(
        "BinderDead" to { ClientEvent.BinderDead },
        "BinderReceived" to { ClientEvent.BinderReceived },
        "RequestPermission" to { ClientEvent.RequestPermission },
        "BindFailed" to { ClientEvent.BindFailed },
        "Close" to { ClientEvent.Close },
        "PermissionRequestResult" to {
            ClientEvent.PermissionRequestResult(10000, PackageManager.PERMISSION_GRANTED)
        },
        "BindingDied" to { ClientEvent.BindingDied(component) },
        "ServiceDisconnected" to { ClientEvent.ServiceDisconnected(component) },
        "ServiceConnected" to { ClientEvent.ServiceConnected(component, Binder()) },
    )

    for ((eventName, createEvent) in eventFactories) {
        test("closed state ignores $eventName") {
            val transition = reduceShizukuClientState(
                state = ClientState.Closed,
                event = createEvent(),
                allowed = true,
                permissionGranted = true,
            )
            assertThat(transition).isNull()
        }
    }

    test("idle drops a stale service connection") {
        val transition = reduceShizukuClientState(
            state = ClientState.Idle,
            event = ClientEvent.ServiceConnected(ComponentName("app.linksheet", "service"), Binder()),
            allowed = true,
            permissionGranted = true,
        )

        assertThat(transition).isEqualTo(
            Transition(
                ClientState.Idle,
                listOf(Effect.Unbind)
            )
        )
    }

    test("awaiting reconnection does not manually bind on duplicate bind triggers") {
        val transition = reduceShizukuClientState(
            state = ClientState.AwaitingReconnection,
            event = ClientEvent.BinderReceived,
            allowed = true,
            permissionGranted = true,
        )

        assertThat(transition).isEqualTo(
            Transition(
                ClientState.AwaitingReconnection,
                listOf(Effect.RefreshStatus)
            )
        )
    }

    test("bind failure returns only binding to idle") {
        val failed = reduceShizukuClientState(
            state = ClientState.Binding,
            event = ClientEvent.BindFailed,
            allowed = true,
            permissionGranted = true,
        )
        val stale = reduceShizukuClientState(
            state = ClientState.Bound,
            event = ClientEvent.BindFailed,
            allowed = true,
            permissionGranted = true,
        )

        assertThat(failed).isEqualTo(Transition(ClientState.Idle))
        assertThat(stale).isNull()
    }

    val fixture = testFixture { ClientFixture() }

    fixture asParameterForEach {
        test("closed client ignores delayed callbacks without clearing a replacement service") { fixture ->
            fixture.client.onBinderReceived()
            fixture.client.close()
            fixture.client.close()
            val replacement = IShizukuUserService.Stub.asInterface(Binder())
            fixture.userService.value = replacement

            fixture.client.onBinderReceived()
            fixture.client.onBinderDead()
            fixture.client.onRequestPermissionResult(10000, PackageManager.PERMISSION_GRANTED)
            fixture.client.onServiceConnected(fixture.component, Binder())
            fixture.client.onServiceDisconnected(fixture.component)
            fixture.client.onBindingDied(fixture.component)
            fixture.client.requestPermission()

            assertThat(fixture.wrapped.binds).isEqualTo(1)
            assertThat(fixture.wrapped.unbinds).isEqualTo(1)
            assertThat(fixture.wrapped.permissionRequests).isEqualTo(0)
            assertThat(fixture.userService.value).isSameInstanceAs(replacement)
        }

        test("duplicate binder and permission callbacks do not restart a pending or active binding") { fixture ->
            fixture.client.onBinderReceived()
            fixture.client.onBinderReceived()
            fixture.client.onServiceConnected(fixture.component, Binder())
            fixture.client.onRequestPermissionResult(10000, PackageManager.PERMISSION_GRANTED)

            assertThat(fixture.wrapped.binds).isEqualTo(1)
            assertThat(fixture.wrapped.unbinds).isEqualTo(0)
            fixture.client.close()
        }

        test("failed bind can be retried") { fixture ->
            fixture.wrapped.failBind = true
            fixture.client.onBinderReceived()
            fixture.wrapped.failBind = false
            fixture.client.onBinderReceived()
            assertThat(fixture.wrapped.binds).isEqualTo(2)
            fixture.client.close()
        }

        test("disabled callbacks do not bind or request permission") { fixture ->
            fixture.client.onBinderReceived()
            fixture.allowed = false
            fixture.client.onRequestPermissionResult(10000, PackageManager.PERMISSION_GRANTED)
            fixture.client.requestPermission()
            assertThat(fixture.wrapped.binds).isEqualTo(1)
            assertThat(fixture.wrapped.permissionRequests).isEqualTo(0)
            fixture.client.close()
        }

        test("permission request failure does not bind or request a status refresh") { fixture ->
            fixture.wrapped.failPermissionRequest = true

            fixture.client.requestPermission()

            assertThat(fixture.wrapped.permissionRequests).isEqualTo(1)
            assertThat(fixture.wrapped.binds).isEqualTo(0)
            assertThat(fixture.statusRefreshRequests).isEqualTo(0)
            fixture.client.close()
        }

        test("binder and permission callbacks request status refreshes") { fixture ->
            fixture.client.onBinderReceived()
            assertThat(fixture.statusRefreshRequests).isEqualTo(1)
            fixture.client.onRequestPermissionResult(10000, PackageManager.PERMISSION_GRANTED)
            assertThat(fixture.statusRefreshRequests).isEqualTo(2)
            fixture.client.onBinderDead()
            assertThat(fixture.statusRefreshRequests).isEqualTo(3)

            fixture.client.onServiceConnected(fixture.component, Binder())
            assertThat(fixture.statusRefreshRequests).isEqualTo(3)
            fixture.client.onServiceDisconnected(fixture.component)
            assertThat(fixture.statusRefreshRequests).isEqualTo(3)
            fixture.client.close()
        }

        test("automatic reconnection does not duplicate the binding") { fixture ->
            fixture.client.onBinderReceived()
            val firstBinder = Binder()
            fixture.client.onServiceConnected(fixture.component, firstBinder)
            assertThat(fixture.userService.value?.asBinder()).isSameInstanceAs(firstBinder)
            fixture.client.onServiceDisconnected(fixture.component)

            assertThat(fixture.userService.value).isNull()
            assertThat(fixture.wrapped.binds).isEqualTo(1)

            val replacementBinder = Binder()
            fixture.client.onServiceConnected(fixture.component, replacementBinder)
            assertThat(fixture.userService.value?.asBinder()).isSameInstanceAs(replacementBinder)
            fixture.client.onBinderReceived()
            fixture.client.onRequestPermissionResult(10000, PackageManager.PERMISSION_GRANTED)

            assertThat(fixture.wrapped.binds).isEqualTo(1)
            fixture.client.close()
        }

        test("dead binding is unbound and rebound while allowed") { fixture ->
            fixture.client.onBinderReceived()
            fixture.client.onServiceConnected(fixture.component, Binder())

            fixture.client.onBindingDied(fixture.component)

            assertThat(fixture.wrapped.unbinds).isEqualTo(1)
            assertThat(fixture.wrapped.binds).isEqualTo(2)
            fixture.client.close()
        }

        test("dead binding is not rebound when trust is revoked") { fixture ->
            fixture.client.onBinderReceived()
            fixture.allowed = false

            fixture.client.onBindingDied(fixture.component)

            assertThat(fixture.wrapped.unbinds).isEqualTo(1)
            assertThat(fixture.wrapped.binds).isEqualTo(1)
            fixture.client.close()
        }
    }
})

private class ClientFixture {
    val wrapped = FakeShizuku()
    val userService = MutableStateFlow<IShizukuUserService?>(null)
    var statusRefreshRequests = 0
    var allowed = true
    val client = ShizukuClient(
        testUserServiceConfig,
        wrapped,
        userService,
        { statusRefreshRequests++ },
        { allowed }
    )
    val component = ComponentName("app.linksheet", "service")
}
