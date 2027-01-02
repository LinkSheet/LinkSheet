package app.linksheet.feature.engine.ui.route.simple

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.compose.theme.DialogTitleStyle
import app.linksheet.feature.engine.R
import fe.android.compose.dialog.helper.plain.Dialog
import fe.android.compose.dialog.helper.plain.DialogState
import fe.android.compose.dialog.helper.plain.rememberDialogState
import fe.android.compose.feedback.FeedbackType
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.feedback.wrap
import fe.android.compose.text.ComposableTextContent.Companion.content
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.dialog.ContentSize
import fe.composekit.component.dialog.SaneAlertDialogTextButton
import fe.composekit.component.dialog.SaneDialogDefaults
import fe.composekit.component.dialog.SaneIconAlertDialog2
import my.nanihadesuka.compose.ScrollbarSettings
import app.linksheet.compose.R as CommonR

@Composable
fun rememberDiscardChangesDialog(onDiscard: () -> Unit): DialogState {
    val interaction = LocalHapticFeedbackInteraction.current
    val state = rememberDialogState()
    Dialog(state = state, onClose = onDiscard) {
        DiscardChangesDialog(
            onDismiss = interaction.wrap(FeedbackType.Decline, state::dismiss),
            onConfirm = {
                interaction.perform(FeedbackType.Confirm)
                state.close()
            },
        )
    }

    return state
}

@Composable
private fun DiscardChangesDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SaneIconAlertDialog2(
        state = rememberLazyListState(),
        settings = ScrollbarSettings(enabled = false),
        contentSettings = SaneDialogDefaults.ContentSettings.copy(
            contentSize = ContentSize.WrapContent,
        ),
        icon = { Icon(imageVector = Icons.Rounded.Warning, contentDescription = null) },
        title = content {
            Text(
                text = stringResource(R.string.settings_scenario__title_discard_changes),
                style = DialogTitleStyle,
            )
        },
        onDismiss = onDismiss,
        confirmButton = {
            SaneAlertDialogTextButton(
                content = textContent(R.string.settings_scenario__button_text_discard),
                onClick = onConfirm,
            )
        },
        dismissButton = {
            SaneAlertDialogTextButton(
                content = textContent(CommonR.string.generic__button_text_cancel),
                onClick = onDismiss,
            )
        },
    ) {
        Text(text = stringResource(R.string.settings_scenario__text_discard_changes))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DiscardChangesDialogPreview() {
    PreviewTheme {
        DiscardChangesDialog(onDismiss = {}, onConfirm = {})
    }
}
