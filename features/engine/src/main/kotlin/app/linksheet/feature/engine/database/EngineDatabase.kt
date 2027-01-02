package app.linksheet.feature.engine.database

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import app.linksheet.api.database.KnownInitCallback
import app.linksheet.feature.engine.database.dao.*
import app.linksheet.feature.engine.database.entity.*
import app.linksheet.feature.engine.database.migration.RenameScenarioExpressionTableSpec

@Database(
    entities = [
        CachedHtml::class,
        PreviewCache::class,
        ResolvedUrl::class,
        ResolveType::class,
        UrlEntry::class,
        ExpressionRule::class,
        Scenario::class,
        ScenarioExpressionRule::class
    ],
    version = EngineDatabase.LATEST_VERSION,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = RenameScenarioExpressionTableSpec::class),
    ],
    exportSchema = true
)
abstract class EngineDatabase internal constructor() : RoomDatabase() {
    abstract fun htmlCacheDao(): HtmlCacheDao
    abstract fun previewCacheDao(): PreviewCacheDao
    abstract fun resolvedUrlCacheDao(): ResolvedUrlCacheDao
    abstract fun resolveTypeDao(): ResolveTypeDao
    abstract fun urlEntryDao(): UrlEntryDao
    abstract fun expressionRuleDao(): ExpressionRuleDao
    abstract fun scenarioDao(): ScenarioDao
    abstract fun scenarioExpressionRuleDao(): ScenarioExpressionRuleDao

    companion object {
        const val LATEST_VERSION = 4

        private fun buildMigrations(): Array<Migration> {
            return arrayOf(
            )
        }

        internal fun Builder<EngineDatabase>.configureAndBuild(): EngineDatabase {
            return addCallback(KnownInitCallback(ResolveType))
                .addMigrations(*buildMigrations())
                .build()
        }

        internal fun create(context: Context, name: String): EngineDatabase {
            return Room
                .databaseBuilder(context, EngineDatabase::class.java, name)
                .configureAndBuild()
        }
    }
}
