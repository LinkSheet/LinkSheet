package fe.linksheet.composable.page.home

import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.linksheet.compose.appbar.SaneAppBarTitle
import fe.linksheet.R

// Lower than the default, since there is no navigation icon above the title
private val ExpandedHeight = 126.dp

// The app bar insets its title by 16dp, but the cards on the home page start at 20dp
private val TitleStartPadding = 4.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeTopAppBar(scrollBehavior: TopAppBarScrollBehavior) {
    LargeTopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            // Not Color.Transparent: it is a transparent black, which turns grey while fading to the scrolled color
            containerColor = MaterialTheme.colorScheme.background
        ),
        title = {
            SaneAppBarTitle(
                modifier = Modifier.padding(start = TitleStartPadding),
                headline = stringResource(id = R.string.app_name)
            )
        },
        expandedHeight = ExpandedHeight,
        scrollBehavior = scrollBehavior
    )
}

/**
 * Collapses the title while scrolling, but leaves it alone if all cards fit on the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberHomeScrollBehavior(listState: LazyListState): TopAppBarScrollBehavior {
    val state = rememberTopAppBarState()
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = state,
        // Collapsing the title makes room for the list, which may then no longer be scrollable
        canScroll = { listState.canScrollForward || listState.canScrollBackward || state.collapsedFraction > 0f }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
internal suspend fun TopAppBarState.animateExpand() {
    animate(initialValue = heightOffset, targetValue = 0f) { value, _ -> heightOffset = value }
    contentOffset = 0f
}
