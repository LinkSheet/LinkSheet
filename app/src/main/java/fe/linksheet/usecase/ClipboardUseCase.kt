package fe.linksheet.usecase

import android.content.ClipboardManager
import android.net.Uri
import fe.composekit.extension.getFirstText
import fe.composekit.extension.setText
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.linksheet.util.intent.parser.IntentParser
import fe.linksheet.web.UriUtil
import fe.std.coroutines.RefreshableStateFlow
import fe.std.coroutines.asStateFlow
import fe.std.result.getOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

class ClipboardUseCase(
    private val isPermittedFlow: StateFlow<Boolean>,
    private val extractUrl: () -> Boolean,
    private val parseTextUrlsToHttps: () -> Boolean,
    private val clipboardManager: ClipboardManager,
    private val coroutineScope: CoroutineScope,
) {
    private val logger = Logger("ClipboardUseCase")
    private val _contentFlow = RefreshableStateFlow { readClipboard() }
    val contentFlow = _contentFlow.asStateFlow()

    private fun observeClipboardChanges(): Flow<Unit> {
        return callbackFlow {
            val listener = ClipboardManager.OnPrimaryClipChangedListener { trySend(Unit) }
            clipboardManager.addPrimaryClipChangedListener(listener)
            awaitClose {
                clipboardManager.removePrimaryClipChangedListener(listener)
            }
        }
    }

    fun init() {
        logger.debug { "init" }
        val changeFlow = observeClipboardChanges()
        coroutineScope.launch {
            merge(changeFlow, isPermittedFlow).collect {
                contentFlow.refresh()
            }
        }
    }

    private fun readClipboard(): ClipboardState {
        if (!isPermittedFlow.value) {
            return ClipboardState.Disabled
        }

        return clipboardManager.getFirstText()
            ?.let { tryParseUriString(it) }
            ?.let { ClipboardState.Content(it) }
            ?: ClipboardState.Empty
    }

    fun refresh() = coroutineScope.launch {
        logger.debug { "Received manual refresh request, refreshing" }
        contentFlow.refresh()
    }

    fun tryUpdateClipboard(label: String, uriStr: String) {
        val uri = tryParseUriString(uriStr)
        if (uri != null) {
            clipboardManager.setText(label, uri.toString())
        }
    }

    private fun tryParseUriString(uriStr: String): Uri? {
        if (extractUrl()) {
            val result = IntentParser.parseText(uriStr, parseTextUrlsToHttps())
            return result.getOrNull()
        }
        return UriUtil.parseWebUriStrict(uriStr)
    }
}

sealed interface ClipboardState {
    data object Disabled : ClipboardState
    data object Empty : ClipboardState
    data class Content(val content: Uri) : ClipboardState
}
