@file:OptIn(ExperimentalTime::class)

package fe.linksheet.module.preference.state

import androidx.lifecycle.LifecycleOwner
import fe.android.lifecycle.LifecycleAwareService
import fe.android.lifecycle.koin.extension.service
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.linksheet.extension.kotlin.nowMillis
import fe.linksheet.module.preference.app.DefaultAppPreferenceRepository
import fe.linksheet.module.preference.experiment.ExperimentRepository
import fe.linksheet.module.preference.experiment.Experiments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.dsl.module
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

val AppStateServiceModule = module {
//    includes(PreferenceRepositoryModule)
    service<AppStateService> {
        AppStateService(
            clock = scope.get(),
            preferenceRepository = scope.get(),
            appStateRepository = scope.get(),
            experimentsRepository = scope.get()
        )
    }
}

internal class AppStateService(
    val clock: Clock,
    val preferenceRepository: DefaultAppPreferenceRepository,
    val appStateRepository: DefaultAppStateRepository,
    val experimentsRepository: ExperimentRepository,
) : LifecycleAwareService {
    private val logger = Logger("AppStateService")

    private val updates = mapOf(
        AppStatePreferences.newDefaults.`2024-12-16` to NewDefaults20241216,
        AppStatePreferences.newDefaults.`2025-07-29` to NewDefaults20250729(preferenceRepository),
        AppStatePreferences.newDefaults.`2025-08-03` to NewDefaults20250803,
        AppStatePreferences.newDefaults.`2025-12-15` to NewDefaults20251215(preferenceRepository),
        AppStatePreferences.newDefaults.`2026-04-27` to NewDefaults20260427,
        AppStatePreferences.newDefaults.`2026-10-29` to NewDefaults20261029(preferenceRepository),
        AppStatePreferences.newDefaults.`2026-12-21` to NewDefaults20261221,
    )

    override suspend fun onAppInitialized(owner: LifecycleOwner) {
        runMigrations()
        init(now = clock.nowMillis())
    }

    suspend fun runMigrations() = withContext(Dispatchers.IO) {
        AppStatePreferences.runMigrations(appStateRepository)
        preferenceRepository.init()
        Experiments.runMigrations(experimentsRepository)
    }

    suspend fun init(now: Long) = withContext(Dispatchers.IO) {
        val requiredUpdates = updates.filterKeys { !appStateRepository.hasStoredValue(it) }
        logger.info("Updates required: ${requiredUpdates.size}")

        for ([preference, update] in requiredUpdates) {
            logger.info("Running update for ${preference.key}")
            update.execute(experimentsRepository)
            appStateRepository.put(preference, now)
        }
    }
}
