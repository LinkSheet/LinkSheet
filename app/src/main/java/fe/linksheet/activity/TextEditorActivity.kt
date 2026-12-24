package fe.linksheet.activity

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import fe.composekit.core.getEnumExtra
import fe.composekit.core.putEnumExtra
import fe.composekit.intent.buildIntent
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.linksheet.TextValidator
import fe.linksheet.Validator
import fe.linksheet.WebUriTextValidator
import fe.linksheet.composable.page.edit.TextEditorPage
import fe.linksheet.composable.page.edit.TextSource
import fe.linksheet.composable.ui.AppTheme
import org.koin.core.component.KoinComponent


class TextEditorActivity : BaseComponentActivity(), KoinComponent {
    private val logger = Logger("TextEditorActivity")

    companion object {
        const val EXTRA_TEXT = "EXTRA_TEXT"
        const val EXTRA_VALIDATOR = "EXTRA_VALIDATOR"
        const val EXTRA_SOURCE = "EXTRA_SOURCE"

        context(context: Context)
        fun buildIntent(initialText: String? = null, source: ExtraSource, validator: Validator): Intent {
            return buildIntent(context, TextEditorActivity::class) {
                putExtra(EXTRA_TEXT, initialText)
                putEnumExtra(EXTRA_SOURCE, source)
                putEnumExtra(EXTRA_VALIDATOR, validator)
            }
        }
    }

    enum class ExtraSource {
        ClipboardCard, BottomSheet
    }

    private fun Intent.getSource(default: ExtraSource): TextSource {
        return when (getEnumExtra<ExtraSource>(EXTRA_SOURCE) ?: default) {
            ExtraSource.ClipboardCard -> TextSource.ClipboardCard
            ExtraSource.BottomSheet -> TextSource.BottomSheet
        }
    }

    private fun Intent.getValidator(default: Validator): TextValidator<Uri> {
        return when (getEnumExtra<Validator>(EXTRA_VALIDATOR) ?: default) {
            Validator.WebUriTextValidator -> WebUriTextValidator
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialText = intent.getStringExtra(EXTRA_TEXT) ?: ""

        val source = intent.getSource(ExtraSource.ClipboardCard)
        val validator = intent.getValidator(Validator.WebUriTextValidator)

        setContent(edgeToEdge = true) {
            AppTheme {
                TextEditorPage(
                    source = source,
                    validator = validator,
                    initialText = initialText,
                    onDone = { text ->
                        val data = buildIntent { putExtra(EXTRA_TEXT, text) }
                        logger.debug { "onDone: $text, $data" }

                        setResult(RESULT_OK, data)
                        finish()
                    },
                    onDismiss = {
                        setResult(RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }
}
