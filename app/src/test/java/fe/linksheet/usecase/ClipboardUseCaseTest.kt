package fe.linksheet.usecase

import android.content.ClipboardManager
import android.os.Build
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import fe.android.compose.extension.setPlainText
import fe.composekit.extension.getSystemServiceOrThrow
import fe.linksheet.testlib.core.BaseUnitTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class ClipboardUseCaseTest : BaseUnitTest {
    @org.junit.Test
    fun `url is extracted from text when extractUrl experiment is enabled`() = runTest {
        val clipboardManager = applicationContext.getSystemServiceOrThrow<ClipboardManager>()
        val useCase = ClipboardUseCase(
            isPermittedFlow = MutableStateFlow(true),
            extractUrl = { true },
            parseTextUrlsToHttps = { true },
            clipboardManager = clipboardManager,
            coroutineScope = backgroundScope
        )
        useCase.init()
        assertThat(useCase.contentFlow.value).isEqualTo(ClipboardState.Empty)
        useCase.contentFlow.test {
            clipboardManager.setPlainText("Test")
            assertThat(awaitItem()).isEqualTo(ClipboardState.Empty)
            clipboardManager.setPlainText("Test https://google.com")
            assertThat(awaitItem()).isEqualTo(ClipboardState.Content("https://google.com".toUri()))
        }
    }

    @org.junit.Test
    fun `clipboard must only contain url when extractUrl experiment is disabled`() = runTest {
        val clipboardManager = applicationContext.getSystemServiceOrThrow<ClipboardManager>()
        val useCase = ClipboardUseCase(
            isPermittedFlow = MutableStateFlow(true),
            extractUrl = { false },
            parseTextUrlsToHttps = { true },
            clipboardManager = clipboardManager,
            coroutineScope = backgroundScope
        )
        useCase.init()
        assertThat(useCase.contentFlow.value).isEqualTo(ClipboardState.Empty)
        useCase.contentFlow.test {
            clipboardManager.setPlainText("Test")
            assertThat(awaitItem()).isEqualTo(ClipboardState.Empty)
            clipboardManager.setPlainText("Test https://google.com")
            assertThat(useCase.contentFlow.value).isEqualTo(ClipboardState.Empty)
            clipboardManager.setPlainText("https://linksheet.app")
            assertThat(awaitItem()).isEqualTo(ClipboardState.Content("https://linksheet.app".toUri()))
        }
    }
}
