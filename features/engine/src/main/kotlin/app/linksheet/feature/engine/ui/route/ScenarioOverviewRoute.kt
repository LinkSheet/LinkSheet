package app.linksheet.feature.engine.ui.route

import android.content.res.Resources
import android.os.Parcelable
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.appbar.SaneAppBarBackButton
import app.linksheet.compose.extension.listIndexedHelper
import app.linksheet.compose.util.ListState
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.navigation.ScenarioRoute
import app.linksheet.feature.engine.viewmodel.ScenarioOverviewViewModel
import fe.android.compose.feedback.FeedbackType
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.text.ComposableTextContent.Companion.content
import fe.android.compose.text.DefaultContent.Companion.text
import fe.composekit.component.CommonDefaults
import fe.composekit.component.PreviewThemeNew
import fe.composekit.component.list.column.shape.ClickableShapeListItem
import fe.composekit.component.list.column.shape.ShapeListItemDefaults
import fe.composekit.component.page.SaneScaffoldSettingsPageInternal
import fe.composekit.component.shape.CustomShapeDefaults
import fe.composekit.route.Route
import kotlinx.parcelize.Parcelize
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import app.linksheet.compose.R as CommonR


@Composable
fun ScenarioOverviewRoute(
    onBackPressed: () -> Unit,
    navigate: (Route) -> Unit,
    viewModel: ScenarioOverviewViewModel = koinViewModel(),
) {
    val scenarios by viewModel.getAll().collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(key1 = scenarios) {
        Log.d("ScenarioOverviewRoute", "$scenarios")
    }
    val newScenarioDialog = rememberNewScenarioDialog(onConfirm = {
        viewModel.createScenario(it)
    })

    ScenarioOverviewRouteInternal(
        scenarios = scenarios,
        onCreate = newScenarioDialog::open,
        navigateScenario = {
            navigate(ScenarioRoute(it.id))
        },
        onBackPressed = onBackPressed,
        move = { from, to ->
            viewModel.move(from, to)
            true
        }
    )
}

@Stable
@Parcelize
class SelectionState(private val allItemCount: Int) : Parcelable {
    val selectedItems = mutableStateSetOf<Int>()
    val activeState = mutableStateOf(false)
    val active: Boolean
        get() = activeState.value

    fun select(isSelected: Boolean, index: Int) {
        if (!activeState.value) return
        if (isSelected) {
            selectedItems -= index
        } else {
            selectedItems += index
        }
    }

    fun toggle() {
        if (activeState.value) {
            selectedItems.clear()
            activeState.value = false
        } else {
            activeState.value = true
        }
    }

    fun selectAll() {
        if (allItemCount == selectedItems.size) {
            selectedItems.clear()
        } else {
            for (i in 0 until allItemCount) {
                selectedItems.add(i)
            }
        }
    }
}

@Composable
private fun ScenarioOverviewRouteInternal(
    scenarios: List<Scenario>,
    onCreate: () -> Unit,
    navigateScenario: (Scenario) -> Unit,
    onBackPressed: () -> Unit,
    move: (from: Scenario, to: Scenario) -> Boolean
) {
    val context = LocalContext.current
    val interaction = LocalHapticFeedbackInteraction.current

    var localScenarios by remember(scenarios) {
        mutableStateOf(scenarios)
    }
    val mapState = remember(scenarios) {
        ListState.Items
    }

    val state = rememberSaveable(localScenarios) {
        SelectionState(allItemCount = localScenarios.size)
    }

    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        localScenarios = localScenarios.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }
//        move(scenarios[from.index], scenarios[to.index])
        interaction.perform(FeedbackType.SegmentFrequentTick)
    }
    val resources = LocalResources.current


    SaneScaffoldSettingsPageInternal(
//        headline = stringResource(id = R.string.settings_scenario__title_scenarios),
//        onBackPressed = onBackPressed,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (state.active) {
                        IconButton(onClick = state::toggle) {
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
                    Text(
                        text = if (state.active) {
                            stringResource(id = CommonR.string.generic__n_selected, state.selectedItems.size)
                        } else {
                            stringResource(id = R.string.settings_scenario__title_scenarios)
                        }
                    )
                },
                actions = {
                    if (state.active) {
                        IconButton(onClick = state::selectAll) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = null
                            )
                        }
                        IconButton(onClick = {

                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                modifier = Modifier.padding(paddingValues = WindowInsets.navigationBars.asPaddingValues()),
                onClick = onCreate
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = CommonR.string.generic__button_text_add)
                )
            }
        },
        state = lazyListState
    ) {
        listIndexedHelper(
            noItems = R.string.settings_scenario__title_scenarios,
            listState = mapState,
            list = localScenarios,
            listKey = { it.id },
        ) { index, item, padding, shape ->
            ReorderableItem(
                modifier = Modifier.fillMaxWidth(),
                state = reorderableLazyListState,
                key = item.id,
            ) {
                val isSelected = index in state.selectedItems
                ScenarioListItem(
                    scenario = item,
                    shape = shape,
                    padding = padding,
                    customActions = listOf(
                        createAction(resources, CommonR.string.generic__action_move_up) {
                            if (index > 0) move(item, localScenarios[index - 1]) else false
                        },
                        createAction(resources, CommonR.string.generic__action_move_down) {
                            if (index < localScenarios.size - 1) move(item, localScenarios[index + 1]) else false
                        },
                    ),
                    isSelected = isSelected,
                    selectionModeActive = state.active,
                    onClick = {
                        if (state.active) {
                            state.select(isSelected = isSelected, index = index)
                        } else {
                            navigateScenario(item)
                        }
                    },
                    onLongClick = {
                        if (!state.active) {
                            state.toggle()
                            state.select(isSelected = isSelected, index = index)
                        }
                    },
                    onCheckedChange = {
                        if (state.active) {
                            state.select(isSelected = it, index = index)
                        }
                    },
                    onRemoveClick = {

                    }
                )
            }
        }
    }
}

fun createAction(
    resources: Resources,
    @StringRes id: Int,
    action: () -> Boolean
): CustomAccessibilityAction {
    return CustomAccessibilityAction(
        label = resources.getString(id),
        action = action
    )
}

@Composable
private fun ReorderableCollectionItemScope.ScenarioListItem(
    scenario: Scenario,
    shape: Shape = CustomShapeDefaults.SingleShape,
    padding: PaddingValues = CommonDefaults.EmptyPadding,
    customActions: List<CustomAccessibilityAction>,
    isSelected: Boolean,
    selectionModeActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onRemoveClick: () -> Unit,
) {
    val interaction = LocalHapticFeedbackInteraction.current
    val resources = LocalResources.current
    val interactionSource = remember { MutableInteractionSource() }
    ClickableShapeListItem(
        modifier = Modifier.semantics { this@semantics.customActions = customActions },
        shape = shape,
        padding = padding,
        colors = ShapeListItemDefaults.colors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        onClick = onClick,
        onLongClick = onLongClick,
        headlineContent = text(scenario.name),
        supportingContent = content {
            Text(
                text = scenario.id.toString(),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        },
//        leadingContent = rememberOptionalContent(selectionModeActive, selectionModeActive, isSelected) {
//            Checkbox(
//                checked = isSelected,
//                onCheckedChange = onCheckedChange
//            )
//        },
        trailingContent = {
//            Row(modifier = Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
//                IconButton(onClick = onUp) {
//                    Icon(
//                        modifier = Modifier.size(24.dp),
//                        imageVector = Icons.Rounded.KeyboardArrowUp,
//                        contentDescription = null
//                    )
//                }
//                IconButton(onClick = onDown) {
//                    Icon(
//                        modifier = Modifier.size(24.dp),
//                        imageVector = Icons.Rounded.KeyboardArrowDown,
//                        contentDescription = null
//                    )
//                }
//            }
//            if (isSelected) {
//                Row(modifier = Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
//                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
//                        IconButton(
//                            onClick = onRemoveClick,
//                        ) {
//                            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
//                        }
//                    }
//                }
//            }
            if (!selectionModeActive) {
                IconButton(
                    modifier = Modifier.draggableHandle(
                        onDragStarted = { interaction.perform(FeedbackType.DragStart) },
                        onDragStopped = { interaction.perform(FeedbackType.GestureEnd) },
                        interactionSource = interactionSource,
                    ),
                    onClick = {},
                ) {
                    Icon(imageVector = Icons.Rounded.DragHandle, contentDescription = null)
                }
            } else {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = onCheckedChange
                )
            }
        }
    )
}

@Preview
@Composable
private fun ScenarioListItemPreview() {
//    ScenarioListItem(
//        scenario = ScenarioEntity(
//            id = Uuid.NIL,
//            name = "Test scenario",
//            position = 0,
//            referrerApp = null
//        )
//    )
}


@Preview
@Composable
private fun ScenarioOverviewRoutePreview() {
    PreviewThemeNew {
        ScenarioOverviewRouteInternal(
            scenarios = listOf(
                Scenario(
                    id = 1,
                    name = "Test scenario",
                    position = 0,
                    referrerApp = null
                ),
                Scenario(
                    id = 2,
                    name = "Test scenario 2",
                    position = 1,
                    referrerApp = null
                ),
                Scenario(
                    id = 3,
                    name = "Test scenario 3",
                    position = 1,
                    referrerApp = null
                )
            ),
            onCreate = {},
            navigateScenario = {},
            onBackPressed = {},
            move = { from, to -> false }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview
@Composable
fun Test() {
    Column(Modifier.selectableGroup()) {
        HorizontalDivider()

        var selectedIndex: Int? by rememberSaveable { mutableStateOf(null) }
        repeat(3) { idx ->
            val selected = selectedIndex == idx
            ListItem(
                selected = selected,
                onClick = { selectedIndex = if (selected) null else idx },
                leadingContent = { RadioButton(selected = selected, onClick = null) },
                trailingContent = { Icon(Icons.Default.Favorite, contentDescription = null) },
                supportingContent = { Text("Additional info") },
                content = { Text("Item ${idx + 1}") },
            )

            HorizontalDivider()
        }
    }
}
