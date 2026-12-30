package app.linksheet.feature.engine.ui.expression

import androidx.compose.foundation.layout.height
import androidx.compose.material3.AssistChip
import androidx.compose.material3.InputChip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.linksheet.feature.engine.ui.composable.Text12

@Composable
fun ExpressionInputChip(
    label: @Composable () -> Unit,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    InputChip(
        modifier = Modifier.height(32.dp),
        selected = true,
        leadingIcon = leadingIcon,
        label = label,
        onClick = {

        }
    )
}

@Composable
fun ExpressionAssistChip(text: String) {
    AssistChip(
        modifier = Modifier.height(32.dp),
        label = {
            Text12(text = text)
        },
        onClick = {}
    )
}
