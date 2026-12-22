package app.linksheet.feature.engine.navigation

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import app.linksheet.compose.util.animatedComposable
import app.linksheet.feature.engine.R
import app.linksheet.feature.engine.ui.route.ScenarioOverviewRoute
import app.linksheet.feature.engine.ui.route.ScenarioRoute
import app.linksheet.feature.engine.ui.route.ScenarioRuleRoute
import app.linksheet.feature.engine.viewmodel.ScenarioRuleBlocksViewModel
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.composekit.route.NavSubGraph
import fe.composekit.route.Route
import fe.composekit.route.RouteNavItemNew
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import app.linksheet.feature.engine.ui.route.ScenarioRuleBlockPickerRoute as ScenarioRuleBlockPickerScreen

@Keep
@Serializable
object ScenarioNavSubGraph : NavSubGraph<ScenarioNavSubGraph, ScenarioOverviewRoute>, Route {
    override val subGraphRoute = ScenarioNavSubGraph
    override val startDestination = ScenarioOverviewRoute
    override val graph: NavGraphBuilder.(NavHostController) -> Unit = { navController ->
        animatedComposable<ScenarioOverviewRoute> { _, route ->
            ScenarioOverviewRoute(
                onBackPressed = navController::popBackStack,
                navigate = navController::navigate
            )
        }

        animatedComposable<ScenarioRoute> { _, route ->
            ScenarioRoute(
                onBackPressed = navController::popBackStack,
                id = route.id,
                navigate = navController::navigate,
            )
        }

        animatedComposable<ScenarioRuleRoute> { backStackEntry, route ->
            val blocksViewModel = koinViewModel<ScenarioRuleBlocksViewModel>(
                viewModelStoreOwner = backStackEntry,
            )
            ScenarioRuleRoute(
                scenarioId = route.scenarioId,
                ruleId = route.ruleId,
                onBackPressed = navController::popBackStack,
                navigate = navController::navigate,
                blocksViewModel = blocksViewModel,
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
data object ScenarioRuleBlockPickerRoute : Route
