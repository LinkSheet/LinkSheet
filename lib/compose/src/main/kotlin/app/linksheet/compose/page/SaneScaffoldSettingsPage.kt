package app.linksheet.compose.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FabPosition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import app.linksheet.compose.appbar.SaneScaffoldTopAppBar
import fe.android.compose.extension.thenIf
import fe.android.compose.text.DefaultContent.Companion.text
import fe.android.compose.text.TextContent
import fe.composekit.component.list.column.SaneLazyColumnDefaults
import fe.composekit.component.page.SaneScaffoldSettingsPageInternal
import fe.composekit.layout.column.SaneLazyListScope

@Deprecated(
    message = "Switch to the SaneScaffoldSettingsPage overload that takes appBar.",
    replaceWith = ReplaceWith(
        "SaneScaffoldSettingsPage(" +
            "modifier = modifier, appBar = if (largeTopAppBar) " +
            "SaneScaffoldTopAppBar.Large(headline = text(headline), onBackPressed = onBackPressed, " +
            "actions = actions, enableBackButton = enableBackButton) else " +
            "SaneScaffoldTopAppBar.Small(headline = text(headline), onBackPressed = onBackPressed, " +
            "actions = actions, enableBackButton = enableBackButton), " +
            "floatingActionButton = floatingActionButton, " +
            "floatingActionButtonPosition = floatingActionButtonPosition, state = state, " +
            "contentPadding = contentPadding, verticalArrangement = verticalArrangement, " +
            "content = content)",
        "app.linksheet.compose.appbar.SaneScaffoldTopAppBar",
        "fe.android.compose.text.DefaultContent.Companion.text",
    ),
)
@Composable
fun SaneScaffoldSettingsPage(
    modifier: Modifier = Modifier,
    headline: String,
    onBackPressed: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    enableBackButton: Boolean = true,
    largeTopAppBar: Boolean = true,
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = SaneLazyColumnDefaults.ContentPadding,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: SaneLazyListScope.() -> Unit,
) {
    SaneScaffoldSettingsPage(
        modifier = modifier,
        appBar = if (largeTopAppBar) {
            SaneScaffoldTopAppBar.Large(
                headline = text(headline),
                onBackPressed = onBackPressed,
                actions = actions,
                enableBackButton = enableBackButton,
            )
        } else {
            SaneScaffoldTopAppBar.Small(
                headline = text(headline),
                onBackPressed = onBackPressed,
                actions = actions,
                enableBackButton = enableBackButton,
            )
        },
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Deprecated(
    message = "Switch to the SaneScaffoldSettingsPage overload that takes appBar.",
    replaceWith = ReplaceWith(
        "SaneScaffoldSettingsPage(" +
            "modifier = modifier, appBar = if (largeTopAppBar) " +
            "SaneScaffoldTopAppBar.Large(headline = headline, onBackPressed = onBackPressed, " +
            "actions = actions, enableBackButton = enableBackButton) else " +
            "SaneScaffoldTopAppBar.Small(headline = headline, onBackPressed = onBackPressed, " +
            "actions = actions, enableBackButton = enableBackButton), " +
            "floatingActionButton = floatingActionButton, " +
            "floatingActionButtonPosition = floatingActionButtonPosition, state = state, " +
            "contentPadding = contentPadding, verticalArrangement = verticalArrangement, " +
            "content = content)",
        "app.linksheet.compose.appbar.SaneScaffoldTopAppBar",
    ),
)
@Composable
fun SaneScaffoldSettingsPage(
    modifier: Modifier = Modifier,
    headline: TextContent,
    onBackPressed: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    enableBackButton: Boolean = true,
    largeTopAppBar: Boolean = true,
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = SaneLazyColumnDefaults.ContentPadding,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: SaneLazyListScope.() -> Unit,
) {
    SaneScaffoldSettingsPage(
        modifier = modifier,
        appBar = if (largeTopAppBar) {
            SaneScaffoldTopAppBar.Large(
                headline = headline,
                onBackPressed = onBackPressed,
                actions = actions,
                enableBackButton = enableBackButton,
            )
        } else {
            SaneScaffoldTopAppBar.Small(
                headline = headline,
                onBackPressed = onBackPressed,
                actions = actions,
                enableBackButton = enableBackButton,
            )
        },
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Composable
fun SaneScaffoldSettingsPage(
    modifier: Modifier = Modifier,
    appBar: SaneScaffoldTopAppBar,
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = SaneLazyColumnDefaults.ContentPadding,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: SaneLazyListScope.() -> Unit,
) {
    val scrollBehavior = appBar.scrollBehavior?.invoke()
    SaneScaffoldSettingsPageInternal(
        modifier = modifier.thenIf(scrollBehavior != null) {
            it.nestedScroll(scrollBehavior.nestedScrollConnection)
        },
        topBar = {
            appBar.content(scrollBehavior)
        },
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = verticalArrangement,
        content = content
    )
}
