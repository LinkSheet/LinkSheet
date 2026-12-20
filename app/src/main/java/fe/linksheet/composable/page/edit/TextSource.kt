package fe.linksheet.composable.page.edit

import androidx.annotation.StringRes
import fe.linksheet.R

sealed class TextSource(@param:StringRes val id: Int) {
    data object ClipboardCard : TextSource(R.string.text_editor__text_source_clipboard)
    data object BottomSheet : TextSource(R.string.text_editor__text_source_bottomsheet)
}
