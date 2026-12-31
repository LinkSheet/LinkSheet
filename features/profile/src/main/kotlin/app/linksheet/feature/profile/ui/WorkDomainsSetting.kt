package app.linksheet.feature.profile.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.linksheet.feature.profile.R
import app.linksheet.feature.profile.core.WorkDomains
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.component.list.item.default.DefaultTwoLineIconClickableShapeListItem

@Composable
internal fun WorkDomainsSetting(read: () -> String, save: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    DefaultTwoLineIconClickableShapeListItem(
        headlineContent = textContent(R.string.settings_profile_switcher__title_work_domains),
        supportingContent = textContent(R.string.settings_profile_switcher__text_work_domains),
        icon = Icons.Rounded.Person.iconPainter,
        onClick = { draft = read() }
    )

    val value = draft ?: return
    val valid = WorkDomains.isValid(value)
    AlertDialog(
        onDismissRequest = { draft = null },
        title = { Text(stringResource(R.string.settings_profile_switcher__title_work_domains)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { draft = it },
                minLines = 3,
                maxLines = 8,
                isError = !valid,
                supportingText = {
                    val hint = if (valid) R.string.settings_profile_switcher__hint_work_domains
                    else R.string.settings_profile_switcher__error_work_domains
                    Text(stringResource(hint))
                }
            )
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                save(value.trim())
                draft = null
            }) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = { draft = null }) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}
