package app.linksheet.compose.appbar;

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import fe.android.compose.text.TextContent

sealed interface SaneScaffoldTopAppBar {
    val scrollBehavior: (@Composable () -> TopAppBarScrollBehavior)?
    val content: @Composable (TopAppBarScrollBehavior?) -> Unit

    data class Large(
        val headline: TextContent,
        val onBackPressed: () -> Unit,
        val actions: @Composable RowScope.() -> Unit = {},
        val enableBackButton: Boolean = true,
    ) : SaneScaffoldTopAppBar {
        override val scrollBehavior: (@Composable () -> TopAppBarScrollBehavior) = {
            TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
                rememberTopAppBarState(),
                canScroll = { true }
            )
        }

        override val content: @Composable ((TopAppBarScrollBehavior?) -> Unit) = { behavior ->
            SaneLargeTopAppBar(
                headline = headline,
                enableBackButton = enableBackButton,
                onBackPressed = onBackPressed,
                actions = actions,
                scrollBehavior = checkNotNull(behavior)
            )
        }
    }

    data class Small(
        val headline: TextContent,
        val onBackPressed: () -> Unit,
        val actions: @Composable RowScope.() -> Unit = {},
        val enableBackButton: Boolean = true,
    ) : SaneScaffoldTopAppBar {
        override val scrollBehavior: (@Composable () -> TopAppBarScrollBehavior) = {
            TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
        }

        override val content: @Composable ((TopAppBarScrollBehavior?) -> Unit) = { behavior ->
            SaneSmallTopAppBar(
                headline = headline,
                enableBackButton = enableBackButton,
                onBackPressed = onBackPressed,
                actions = actions,
                scrollBehavior = checkNotNull(behavior)
            )
        }
    }

    data class Custom(
        override val scrollBehavior: @Composable (() -> TopAppBarScrollBehavior)? = null,
        override val content: @Composable ((TopAppBarScrollBehavior?) -> Unit),
    ) : SaneScaffoldTopAppBar
}
