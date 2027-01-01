package app.linksheet.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fe.composekit.component.PreviewThemeNew

@Composable
fun <T> ConnectedToggleButtonWithDescription(
    modifier: Modifier = Modifier,
    current: T,
    items: List<T>,
    description: String,
    onChange: (T) -> Unit,
    itemModifier: (T) -> Modifier = { Modifier },
    itemContent: @Composable RowScope.(T) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ConnectedToggleButtonFlowRow(
            current = current,
            items = items,
            onChange = onChange,
            itemModifier = itemModifier,
            itemContent = itemContent,
        )

        Text(
            modifier = Modifier.padding(horizontal = 8.dp),
            text = description,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private enum class ConnectedToggleDescriptionPreviewMode {
    Auto, Manual
}

@Preview(showBackground = true)
@Composable
private fun ConnectedToggleButtonWithDescriptionPreview() {
    PreviewThemeNew {
        ConnectedToggleButtonWithDescription(
            items = ConnectedToggleDescriptionPreviewMode.entries,
            current = ConnectedToggleDescriptionPreviewMode.Auto,
            description = "Automatically follow redirects before opening an app.",
            onChange = {},
            itemContent = {
                Text(text = it.name)
            },
        )
    }
}
