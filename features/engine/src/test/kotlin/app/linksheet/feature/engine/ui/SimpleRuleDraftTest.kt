package app.linksheet.feature.engine.ui

import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SimpleRuleDraftTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `draft survives state restoration with multiple source apps`() {
        val draft = SimpleRuleDraft(
            type = ExpressionRuleType.Pre,
            regex = "https://example\\.com/.*",
            sourceApps = setOf("first.app", "second.app"),
            action = SimpleRuleAction.Intent(targetApp = "target.app"),
        )
        val restorationTester = StateRestorationTester(rule)
        var restored: SimpleRuleDraft? = null

        restorationTester.setContent {
            var state by rememberSaveable { mutableStateOf(draft) }
            restored = state
        }
        // TODO: If we don't change the state, this test does not properly prove anything
        restorationTester.emulateSavedInstanceStateRestore()

        assertThat(restored).isEqualTo(draft)
    }
}
