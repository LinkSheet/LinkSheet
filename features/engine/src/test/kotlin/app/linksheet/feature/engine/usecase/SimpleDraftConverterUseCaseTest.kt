package app.linksheet.feature.engine.usecase

import android.os.Build
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.eval.expression.*
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import de.infix.testBalloon.framework.core.TestConfig
import de.infix.testBalloon.framework.core.testSuite
import de.infix.testBalloon.integration.robolectric.RobolectricTestSuiteContent
import de.infix.testBalloon.integration.robolectric.robolectric
import de.infix.testBalloon.integration.robolectric.robolectricTestSuite
import fe.linksheet.testlib.core.baseTest
import kotlin.reflect.KClass

val SimpleDraftConverterUseCaseTestSuite by testSuite(testConfig = TestConfig.baseTest()) {
    robolectricTestSuite<SimpleDraftConverterUseCaseTestSuiteImpl>(
        "API level ${Build.VERSION_CODES.BAKLAVA}",
        testConfig = TestConfig.robolectric {
            sdk = Build.VERSION_CODES.BAKLAVA
        },
    )
}

internal class SimpleDraftConverterUseCaseTestSuiteImpl : RobolectricTestSuiteContent({
    val converter = SimpleDraftConverterUseCase()

    data class DraftCase(
        val name: String,
        val draft: SimpleRuleDraft,
        val expectedCondition: KClass<out Expression<Boolean>>,
    )

    val supportedCases = listOf(
        DraftCase(
            name = "regex only forward rule",
            draft = SimpleRuleDraft(
                type = ExpressionRuleType.Pre,
                regex = "https://example\\.com/.*",
                action = SimpleRuleAction.ForwardOtherProfile,
            ),
            expectedCondition = RegexMatchEntireExpression::class,
        ),
        DraftCase(
            name = "single source app intent rule",
            draft = SimpleRuleDraft(
                type = ExpressionRuleType.Post,
                regex = null,
                sourceApps = setOf("com.example.chat"),
                action = SimpleRuleAction.Intent(targetApp = "com.example.browser"),
            ),
            expectedCondition = StringEqualsExpression::class,
        ),
        DraftCase(
            name = "multiple source apps forward rule",
            draft = SimpleRuleDraft(
                type = ExpressionRuleType.Pre,
                regex = null,
                sourceApps = setOf("com.example.chat", "com.example.mail"),
                action = SimpleRuleAction.ForwardOtherProfile,
            ),
            expectedCondition = AnyOfExpression::class,
        ),
        DraftCase(
            name = "regex and multiple source apps intent rule",
            draft = SimpleRuleDraft(
                type = ExpressionRuleType.Post,
                regex = "https://example\\.com/.*",
                sourceApps = setOf("com.example.chat", "com.example.mail"),
                action = SimpleRuleAction.Intent(targetApp = "com.example.browser"),
            ),
            expectedCondition = AllOfExpression::class,
        ),
    )

    val invalidDraftCases = listOf(
        "empty condition" to { SimpleRuleDraft(
            type = ExpressionRuleType.Pre,
            regex = null,
            action = SimpleRuleAction.ForwardOtherProfile,
        )},
        "empty intent target" to {

        },
    )

    testSuite("convertToExpression") {
        for ((val name, val draft, val expectedCondition) in supportedCases) {
            test("builds ${expectedCondition.simpleName} for $name") {
                val expression = converter.convertToExpression(draft)
                assertThat(expression).isNotNull()
                val ifExpression = expression as IfExpression<*>
                assertThat(ifExpression.condition).isInstanceOf(expectedCondition)
            }
        }

        for ([name, draft] in invalidDraftCases) {
            test("instantiating invalid draft $name throws exception") {
                assertFailure { draft()  }
            }
        }
    }

    testSuite("convertToDraft") {
        for ((val name, val draft) in supportedCases) {
            test("unpacks $name") {
                val expression = converter.convertToExpression(draft)
                assertThat(expression).isNotNull()
                assertThat(converter.convertToDraft(draft.type, expression!!)).isEqualTo(draft)
            }
        }

        test("returns null for unsupported expression") {
            assertThat(converter.convertToDraft(ExpressionRuleType.Pre, ConstantExpression(null))).isNull()
        }
    }
})
