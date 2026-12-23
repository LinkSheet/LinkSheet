package fe.linksheet.composable.page.settings.apps.verifiedlinkhandlers

import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.linksheet.compose.preview.PreviewContainer
import app.linksheet.feature.app.applist.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSortSheet(
    sortState: SortByState,
    filterState: FilterState,
    onDismiss: (SortByState, FilterState) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scope = rememberCoroutineScope()
    var sortState by remember { mutableStateOf(sortState) }
    var filterState by remember { mutableStateOf(filterState) }

    ModalBottomSheet(
        onDismissRequest = { onDismiss(sortState, filterState) },
        sheetState = sheetState
    ) {
        SheetContent(
            sortState = sortState,
            filterState = filterState,
            onSortStateChange = { sortState = it },
            onFilterState = { filterState = it },
//            onDismiss = {
//                scope.launch { sheetState.hide() }
//                    .invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
//            }
        )
    }
}

@Composable
private fun SheetContent(
    sortState: SortByState,
    filterState: FilterState,
    onSortStateChange: (SortByState) -> Unit,
    onFilterState: (FilterState) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(horizontal = 20.dp, vertical = 0.dp),
        //        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SortByColumn(
            state = sortState,
            onChange = onSortStateChange
        )

        FilterColumn(
            state = filterState,
            onChange = onFilterState
        )
    }
}


@Preview(showBackground = true)
@Composable
private fun SheetContentPreview() {
    PreviewContainer {
        SheetContent(
            sortState = SortByState(SortType.AZ, true),
            filterState = FilterState(StateModeFilter.ShowAll, TypeFilter.All, true),
            onSortStateChange = {

            },
            onFilterState = {

            }
        )
    }
}
