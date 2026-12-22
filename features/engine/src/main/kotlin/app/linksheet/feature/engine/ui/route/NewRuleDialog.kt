package app.linksheet.feature.engine.ui.route

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.compose.theme.DialogTitleStyle
import app.linksheet.feature.engine.R
import fe.android.compose.dialog.helper.result.ResultDialog
import fe.android.compose.dialog.helper.result.ResultDialogState
import fe.android.compose.dialog.helper.result.rememberResultDialogState
import fe.android.compose.feedback.FeedbackType
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.feedback.wrap
import fe.android.compose.text.ComposableTextContent.Companion.content
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.dialog.ContentSize
import fe.composekit.component.dialog.SaneAlertDialogTextButton
import fe.composekit.component.dialog.SaneDialogContentSettings
import fe.composekit.component.dialog.SaneIconAlertDialog2
import my.nanihadesuka.compose.ScrollbarSettings
import app.linksheet.compose.R as CommonR

@Composable
fun rememberNewRuleDialog(onConfirm: (String) -> Unit): ResultDialogState<String> {
    val interaction = LocalHapticFeedbackInteraction.current
    val state = rememberResultDialogState<String>()
    ResultDialog(state = state, onClose = onConfirm) {
        NewRuleDialog(
            onDismiss = interaction.wrap(FeedbackType.Decline, state::dismiss),
            onConfirm = { name ->
                interaction.perform(FeedbackType.Confirm)
                state.close(name)
            },
        )
    }

    return state
}

@Composable
fun NewRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val name = rememberTextFieldState()
    SaneIconAlertDialog2(
        state = rememberLazyListState(),
        settings = ScrollbarSettings(enabled = false),
        contentSettings = SaneDialogContentSettings(
            innerPadding = PaddingValues(horizontal = 16.dp),
            contentSize = ContentSize.WrapContent,
        ),
        icon = { Icon(imageVector = Icons.AutoMirrored.Rounded.Rule, contentDescription = null) },
        title = content {
            Text(text = stringResource(R.string.settings_scenario__title_new_rule), style = DialogTitleStyle)
        },
        onDismiss = {
                onDismiss()
        },
        confirmButton = {
            Button(
                enabled = name.text.isNotBlank(), onClick = {
                    onConfirm(name.text.toString().trim())
                }) {
                textContent(CommonR.string.generic__button_text_create).content()
            }
        },
        dismissButton = {
            SaneAlertDialogTextButton(
                content = textContent(CommonR.string.generic__button_text_cancel),
                onClick = onDismiss,
            )
        },
    ) {
        TextField(
            state = name,
            placeholder = { Text(stringResource(R.string.settings_scenario__label_rule_name)) },
        )
    }
}

@Preview
@Composable
private fun NewRuleDialogPreview() {
    PreviewTheme {
        NewRuleDialog(onDismiss = {}, onConfirm = {})
    }
}
