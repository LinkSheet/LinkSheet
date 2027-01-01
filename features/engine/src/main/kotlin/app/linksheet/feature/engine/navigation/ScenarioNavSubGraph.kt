package app.linksheet.feature.engine.navigation

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import app.linksheet.compose.util.animatedComposable
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.ui.route.ScenarioOverviewScreen
import app.linksheet.feature.engine.ui.route.ScenarioScreen
import app.linksheet.feature.engine.ui.route.complex.ScenarioRuleBlockPickerScreen
import app.linksheet.feature.engine.ui.route.complex.ScenarioRuleScreen
import app.linksheet.feature.engine.ui.route.simple.SimpleRuleEditScreen
import app.linksheet.feature.engine.ui.route.simple.SimpleRuleSourceAppsPickerScreen
import app.linksheet.feature.engine.ui.route.simple.SimpleRuleTargetAppPickerScreen
import app.linksheet.feature.engine.viewmodel.ScenarioRuleBlocksViewModel
import app.linksheet.feature.engine.viewmodel.SimpleRuleViewModel
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.route.NavSubGraph
import fe.composekit.route.Route
import fe.composekit.route.RouteNavItemNew
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Keep
@Serializable
object ScenarioNavSubGraph : NavSubGraph<ScenarioNavSubGraph, ScenarioOverviewRoute>, Route {
    override val subGraphRoute = ScenarioNavSubGraph
    override val startDestination = ScenarioOverviewRoute
    override val graph: NavGraphBuilder.(NavHostController) -> Unit = { navController ->
        animatedComposable<ScenarioOverviewRoute> { _, route ->
            ScenarioOverviewScreen(
                onBackPressed = navController::popBackStack,
                navigate = navController::navigate
            )
        }

        animatedComposable<ScenarioRoute> { _, route ->
            ScenarioScreen(
                onBackPressed = navController::popBackStack,
                id = route.id,
                navigate = navController::navigate,
            )
        }

        animatedComposable<ScenarioRuleRoute> { backStackEntry, route ->
            val blocksViewModel = koinViewModel<ScenarioRuleBlocksViewModel>(
                viewModelStoreOwner = backStackEntry,
            )
            ScenarioRuleScreen(
                scenarioId = route.scenarioId,
                ruleId = route.ruleId,
                onBackPressed = navController::popBackStack,
                navigate = navController::navigate,
                blocksViewModel = blocksViewModel,
            )
        }

        animatedComposable<SimpleRuleEditRoute> { backStackEntry, route ->
            val ruleViewModel = koinViewModel<SimpleRuleViewModel>(
                viewModelStoreOwner = backStackEntry,
                parameters = { parametersOf(route.scenarioId, route.ruleId) },
            )
            SimpleRuleEditScreen(
                scenarioId = route.scenarioId,
                ruleId = route.ruleId,
                onBackPressed = navController::popBackStack,
                openSourceAppsPicker = {
                    navController.navigate(SimpleRuleSourceAppsPickerRoute(route.scenarioId, route.ruleId))
                },
                openTargetAppPicker = {
                    navController.navigate(SimpleRuleTargetAppPickerRoute(route.scenarioId, route.ruleId))
                },
                viewModel = ruleViewModel,
            )
        }

        animatedComposable<SimpleRuleSourceAppsPickerRoute> { _, route ->
            val editorEntry = checkNotNull(navController.previousBackStackEntry) {
                "Source apps picker must be opened from a rule"
            }
            val ruleViewModel = koinViewModel<SimpleRuleViewModel>(
                viewModelStoreOwner = editorEntry,
                parameters = { parametersOf(route.scenarioId, route.ruleId) },
            )
            SimpleRuleSourceAppsPickerScreen(
                onBackPressed = navController::popBackStack,
                viewModel = ruleViewModel,
            )
        }

        animatedComposable<SimpleRuleTargetAppPickerRoute> { _, route ->
            val editorEntry = checkNotNull(navController.previousBackStackEntry) {
                "Target apps picker must be opened from a rule"
            }
            val ruleViewModel = koinViewModel<SimpleRuleViewModel>(
                viewModelStoreOwner = editorEntry,
                parameters = { parametersOf(route.scenarioId, route.ruleId) },
            )
            SimpleRuleTargetAppPickerScreen(
                onBackPressed = navController::popBackStack,
                viewModel = ruleViewModel,
            )
        }

        animatedComposable<ScenarioRuleBlockPickerRoute> { _, _ ->
            val ruleBackStackEntry = checkNotNull(navController.previousBackStackEntry) {
                "Scenario block picker must be opened from a rule"
            }
            val blocksViewModel = koinViewModel<ScenarioRuleBlocksViewModel>(
                viewModelStoreOwner = ruleBackStackEntry,
            )
            ScenarioRuleBlockPickerScreen(
                onBackPressed = navController::popBackStack,
                onBlockSelected = { block ->
                    blocksViewModel.addBlock(block)
                    navController.popBackStack()
                },
            )
        }
    }
}

@Keep
@Serializable
data object ScenarioOverviewRoute : Route {
    val NavItem by lazy {
        RouteNavItemNew(
            this,
            Icons.Outlined.Widgets.iconPainter,
            textContent(R.string.settings_scenario__title_scenarios),
            textContent(R.string.settings_scenario__text_scenarios),
        )
    }
}

@Keep
@Serializable
data class ScenarioRoute(val id: Long) : Route

@Keep
@Serializable
data class ScenarioRuleRoute(val scenarioId: Long, val ruleId: Long) : Route

@Keep
@Serializable
data class SimpleRuleEditRoute(val scenarioId: Long, val ruleId: Long? = null) : Route

@Keep
@Serializable
data class SimpleRuleSourceAppsPickerRoute(val scenarioId: Long, val ruleId: Long?) : Route

@Keep
@Serializable
data class SimpleRuleTargetAppPickerRoute(val scenarioId: Long, val ruleId: Long?) : Route

@Keep
@Serializable
data object ScenarioRuleBlockPickerRoute : Route
