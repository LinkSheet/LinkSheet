package app.linksheet.feature.engine.ui.composable

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chrisjenx.yakcov.FieldValidationState
import com.chrisjenx.yakcov.text
import fe.composekit.component.ContentType

fun LazyListScope.validatorErrorTextItem(
    key: Any,
    validationState: FieldValidationState,
    modifier: Modifier = Modifier,
) {
    if (validationState.isError) {
        item(
            key = key,
            contentType = ContentType.TextItem,
        ) {
            ValidatorErrorText(validationState = validationState, modifier = modifier)
        }
    }
}

@Composable
fun ValidatorErrorText(validationState: FieldValidationState, modifier: Modifier = Modifier) {
    val errorText = validationState.text()
    if (errorText != null) {
        Text(
            modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            text = errorText,
            color = MaterialTheme.colorScheme.error,
            fontSize = 12.sp
        )
    }
}
