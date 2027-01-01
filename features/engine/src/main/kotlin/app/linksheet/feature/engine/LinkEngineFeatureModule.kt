package app.linksheet.feature.engine

import app.linksheet.api.DiQualifier
import app.linksheet.feature.engine.database.EngineDatabase
import app.linksheet.feature.engine.database.repository.CacheRepository
import app.linksheet.feature.engine.database.repository.ScenarioRepository
import app.linksheet.feature.engine.usecase.SimpleDraftConverterUseCase
import app.linksheet.feature.engine.viewmodel.ScenarioOverviewViewModel
import app.linksheet.feature.engine.viewmodel.ScenarioRuleBlocksViewModel
import app.linksheet.feature.engine.viewmodel.ScenarioViewModel
import app.linksheet.feature.engine.viewmodel.SimpleRuleViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val LinkEngineFeatureModule = module {
    single<EngineDatabase> { EngineDatabase.create(context = get(), name = "engine") }
    factory {
        val db = get<EngineDatabase>()
        CacheRepository(
            htmlCacheDao = db.htmlCacheDao(),
            previewCacheDao = db.previewCacheDao(),
            resolvedUrlCacheDao = db.resolvedUrlCacheDao(),
            resolveTypeDao = db.resolveTypeDao(),
            urlEntryDao = db.urlEntryDao(),
            clock = get(),
            incognitoMode = get(DiQualifier.PrivacyIncognitoModePreference)
        )
    }
    factory {
        val db = get<EngineDatabase>()
        ScenarioRepository(
            scenarioDao = db.scenarioDao(),
            expressionRuleDao = db.expressionRuleDao(),
            scenarioExpressionDao = db.scenarioExpressionDao(),
        )
    }
    viewModelOf(::ScenarioOverviewViewModel)
    viewModelOf(::ScenarioRuleBlocksViewModel)
    factory { SimpleDraftConverterUseCase() }
    viewModel { [scenarioId: Long, ruleId: Long?] ->
        SimpleRuleViewModel(
            scenarioRepository = get(),
            scenarioId = scenarioId,
            ruleId = ruleId,
            allAppsUseCase = get(),
            draftConverter = get(),
        )
    }
    viewModel { parameters ->
        ScenarioViewModel(
            context = get(),
            scenarioRepository = get(),
            id = parameters.get(),
        )
    }
}
