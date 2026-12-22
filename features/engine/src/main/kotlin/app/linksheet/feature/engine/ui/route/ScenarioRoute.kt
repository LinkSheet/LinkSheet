package app.linksheet.feature.engine.ui.route

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.linksheet.compose.appbar.SaneAppBarBackButton
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.navigation.ScenarioRuleRoute
import app.linksheet.feature.engine.viewmodel.ScenarioViewModel
import fe.android.compose.text.DefaultContent.Companion.text
import fe.composekit.component.list.column.shape.ClickableShapeListItem
import fe.composekit.component.list.item.ContentPosition
import fe.composekit.component.page.SaneScaffoldSettingsPageInternal
import fe.composekit.layout.column.group
import fe.composekit.route.Route
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import app.linksheet.compose.R as CommonR

@Composable
fun ScenarioRoute(
    id: Long,
    onBackPressed: () -> Unit,
    navigate: (Route) -> Unit,
    viewModel: ScenarioViewModel = koinViewModel(parameters = { parametersOf(id) }),
) {
    val scenario by viewModel.getScenario().collectAsStateWithLifecycle(initialValue = null)
    val rules by viewModel.getRules().collectAsStateWithLifecycle(initialValue = emptyList())
    val newRuleDialog = rememberNewRuleDialog { name ->
        viewModel.createRule(name)
    }
    scenario?.let {
        ScenarioRouteInternal(
            scenario = it,
            rules = rules,
            onBackPressed = onBackPressed,
            onAddRule = newRuleDialog::open,
            onRuleSelected = { ruleId -> navigate(ScenarioRuleRoute(id, ruleId)) },
        )
    }
}

@Composable
private fun ScenarioRouteInternal(
    scenario: Scenario,
    rules: List<ExpressionRule>,
    onBackPressed: () -> Unit,
    onAddRule: () -> Unit,
    onRuleSelected: (Long) -> Unit,
) {
    var selectedItems by rememberSaveable { mutableStateOf(setOf<Int>()) }
    val hasSelection = rememberSaveable(selectedItems) { selectedItems.isNotEmpty() }
    SaneScaffoldSettingsPageInternal(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (hasSelection) {
                        IconButton(onClick = {

                        }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(CommonR.string.generic__button_text_back),
                            )
                        }
                    } else {
                        SaneAppBarBackButton(onBackPressed = onBackPressed)
                    }
                },
                title = {
                    Text(
                        text = if (hasSelection) {
                            stringResource(id = CommonR.string.generic__n_selected, selectedItems.size)
                        } else {
                            scenario.name
                        }
                    )
                },
                actions = {
                    if (hasSelection) {
                        IconButton(onClick = {}) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = null
                            )
                        }
                        IconButton(onClick = {}) {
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
                modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()),
                onClick = onAddRule,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = CommonR.string.generic__button_text_add)
                )
            }
        },
    ) {
        if (rules.isNotEmpty()) {
            divider(id = R.string.settings_scenario__divider_rules)
            group(list = rules, key = { it.id }) { rule, padding, shape ->
                ClickableShapeListItem(
                    padding = padding,
                    shape = shape,
                    position = ContentPosition.Leading,
                    headlineContent = text(rule.name),
                    role = Role.Button,
                    onClick = { onRuleSelected(rule.id) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun ScenarioOverviewRoutePreview() {
    PreviewTheme {
        ScenarioRouteInternal(
            scenario = Scenario(id = 1, name = "Default scenario", position = 1, referrerApp = null),
            rules = listOf(
                ExpressionRule(
                    id = 1,
                    bytes = byteArrayOf(),
                    type = ExpressionRuleType.Post,
                    name = "Example rule"
                )
            ),
            onBackPressed = {},
            onAddRule = {},
            onRuleSelected = {},
        )
    }
}
