package app.linksheet.feature.engine.database

import android.content.Context
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.feature.engine.core.EngineDatabaseTestRule
import app.linksheet.feature.engine.database.entity.ExpressionRule
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.database.entity.Scenario
import app.linksheet.feature.engine.database.entity.ScenarioExpressionRule
import fe.linksheet.testlib.core.BaseUnitTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONArray
import org.json.JSONObject
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
internal class ScenarioExpressionRuleDaoTest : BaseUnitTest {
    @get:Rule
    val databaseRule = EngineDatabaseTestRule(applicationContext)

    @Test
    fun `create named rules for one scenario and exclude drafts from execution`() = runTest {
        val database = databaseRule.database
        val scenarioId = database.scenarioDao().insertReplace(Scenario(name = "First", position = 1, referrerApp = null))
        val otherId = database.scenarioDao().insertReplace(Scenario(name = "Second", position = 2, referrerApp = null))
        val dao = database.scenarioExpressionRuleDao()

        suspend fun insertDraftRule(targetScenarioId: Long, name: String): Long {
            val ruleId = database.expressionRuleDao().insertReplace(
                ExpressionRule(bytes = byteArrayOf(), type = ExpressionRuleType.Post, name = name.trim())
            )
            dao.insertReplace(ScenarioExpressionRule(targetScenarioId, ruleId))
            return ruleId
        }

        val firstId = insertDraftRule(scenarioId, " First rule ")
        val secondId = insertDraftRule(scenarioId, "Second rule")
        insertDraftRule(otherId, "Other rule")

        val rules = dao.getRules(scenarioId).first()
        assertEquals(listOf(firstId, secondId), rules.map { it.id })
        assertEquals(listOf("First rule", "Second rule"), rules.map { it.name })
        assertArrayEquals(byteArrayOf(), rules.first().bytes)
        assertNull(dao.getRule(otherId, firstId).first())
        assertEquals(emptyMap<Scenario, List<ExpressionRule>>(), dao.getAllScenarioExpressionRules().first())

        val expression = ExpressionRule(bytes = byteArrayOf(1), type = ExpressionRuleType.Post, name = "Ready")
        val expressionRuleId = database.expressionRuleDao().insertReplace(expression)
        dao.insertReplace(ScenarioExpressionRule(scenarioId, expressionRuleId))
        val executable = dao.getAllScenarioExpressionRules().first()
        assertEquals("First", executable.keys.single().name)
        assertEquals(listOf(expressionRuleId), executable.values.single().map { it.id })
        assertEquals("Ready", executable.values.single().single().name)
    }

    @Test
    fun `migration retains existing expressions and assigns a rule name`() = runTest {
        val name = "scenario-rule-migration-test"
        applicationContext.deleteDatabase(name)
        val schemaFile = File("schemas/app.linksheet.feature.engine.database.EngineDatabase/3.json")
        val schema = JSONObject(schemaFile.readText(Charsets.UTF_8)).getJSONObject("database")
        val oldDatabase = applicationContext.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        try {
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                oldDatabase.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: JSONArray()
                for (indexNumber in 0 until indices.length()) {
                    val sql = indices.getJSONObject(indexNumber).getString("createSql")
                    oldDatabase.execSQL(sql.replace("\${TABLE_NAME}", table))
                }
            }
            val setupQueries = schema.getJSONArray("setupQueries")
            for (index in 0 until setupQueries.length()) {
                oldDatabase.execSQL(setupQueries.getString(index))
            }
            oldDatabase.execSQL("INSERT INTO scenario (id, name, position) VALUES (1, 'Existing', 1)")
            oldDatabase.execSQL("INSERT INTO expression_rule (id, bytes, type) VALUES (2, X'01', 1)")
            oldDatabase.execSQL("INSERT INTO scenario_expression (scenarioId, expressionId) VALUES (1, 2)")
            oldDatabase.version = 3
        } finally {
            oldDatabase.close()
        }

        val migratedDatabase = EngineDatabase.create(applicationContext, name)
        try {
            val rule = migratedDatabase.scenarioExpressionRuleDao().getRules(1).first().single()
            assertEquals("Rule", rule.name)
            assertArrayEquals(byteArrayOf(1), rule.bytes)
            assertEquals(2L, rule.id)
        } finally {
            migratedDatabase.close()
            applicationContext.deleteDatabase(name)
        }
    }
}
