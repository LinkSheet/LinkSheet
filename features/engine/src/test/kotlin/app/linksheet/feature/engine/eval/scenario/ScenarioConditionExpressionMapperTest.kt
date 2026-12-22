package app.linksheet.feature.engine.eval.scenario

import app.linksheet.feature.engine.eval.EvalContextImpl
import app.linksheet.feature.engine.eval.expression.Expression
import app.linksheet.feature.engine.eval.expression.InjectTokenExpression
import app.linksheet.feature.engine.eval.expression.toInput
import app.linksheet.feature.engine.scenario.ScenarioCondition
import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import fe.std.uri.StdUrl
import fe.std.uri.toStdUrlOrThrow
import org.junit.Test

class ScenarioConditionExpressionMapperTest {
    private val urlToken = InjectTokenExpression<StdUrl>(name = "url")

    @Test
    fun `maps nested and or and not conditions`() {
        val condition = ScenarioCondition.AllOf(
            conditions = listOf(
                ScenarioCondition.UrlHostEquals(host = "example.com"),
                ScenarioCondition.AnyOf(
                    conditions = listOf(
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "watch"),
                        ScenarioCondition.UrlPathMatchesPattern(pattern = "shorts/[^/?#]+"),
                    ),
                ),
                ScenarioCondition.Not(
                    condition = ScenarioCondition.UrlPathMatchesPattern(
                        pattern = "embed/[^/?#]+",
                    ),
                ),
            ),
        ).toExpression(urlToken)

        assertThat(condition.matches("https://example.com/watch?v=video")).isTrue()
        assertThat(condition.matches("https://example.com/shorts/video")).isTrue()
        assertThat(condition.matches("https://example.com/embed/video")).isFalse()
        assertThat(condition.matches("https://other.example/watch?v=video")).isFalse()
    }

    @Test
    fun `matches a regex against the entire url`() {
        val condition = ScenarioCondition.UrlMatchesPattern(
            pattern = "https://example\\.com/.*",
        ).toExpression(urlToken)

        assertThat(condition.matches("https://example.com/watch?v=video")).isTrue()
        assertThat(condition.matches("https://other.example/watch?v=video")).isFalse()
    }

    private fun Expression<Boolean>.matches(url: String): Boolean {
        return eval(EvalContextImpl(urlToken.toInput(url.toStdUrlOrThrow())))
    }
}
