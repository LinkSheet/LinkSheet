package app.linksheet.compose.appbar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import fe.android.compose.text.TextContent
import app.linksheet.compose.R as CommonR

@Composable
fun <T, Id : Any> SelectionTopAppBar(
    title: TextContent,
    selection: SelectionState<T, Id>,
    items: List<T>,
    onBackPressed: () -> Unit,
    onDelete: (selectedIds: Set<Id>) -> Unit = {},
) {
    TopAppBar(
        navigationIcon = {
            if (selection.active) {
                IconButton(onClick = selection::clear) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(CommonR.string.generic__button_text_cancel),
                    )
                }
            } else {
                SaneAppBarBackButton(onBackPressed = onBackPressed)
            }
        },
        title = {
            if (selection.active) {
                Text(text = stringResource(id = CommonR.string.generic__n_selected, selection.selectedIds.size))
            } else {
                title.content()
            }
        },
        actions = {
            if (selection.active) {
                IconButton(onClick = { selection.selectAll(items) }) {
                    Icon(
                        imageVector = Icons.Rounded.SelectAll,
                        contentDescription = null
                    )
                }
                IconButton(modifier = Modifier.testTag(SelectionTopAppBarTestTags.DELETE), onClick = {
                    onDelete(selection.selectedIds.toSet())
                    selection.clear()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null
                    )
                }
            }
        },
    )
}

object SelectionTopAppBarTestTags {
    const val DELETE = "selection_delete_test_tag"
}
