package fe.linksheet.composable.page.home.card

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import fe.composekit.component.ContentType
import fe.composekit.component.list.column.SaneLazyColumnDefaults

internal val HomeCardSpacing: Dp = SaneLazyColumnDefaults.VerticalSpacing

/**
 * A card on the home page. Cards bring their own spacing since the list also contains
 * the settings groups, whose items have to be placed directly next to each other.
 */
internal fun LazyListScope.cardItem(key: Any, content: @Composable () -> Unit) {
    item(key = key, contentType = ContentType.ClickableAlert) {
        Box(modifier = Modifier.padding(top = HomeCardSpacing)) {
            content()
        }
    }
}
