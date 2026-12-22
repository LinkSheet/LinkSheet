package app.linksheet.feature.engine.eval.scenario

import app.linksheet.feature.engine.eval.expression.*
import app.linksheet.feature.engine.scenario.SCENARIO_CONDITION_MAX_DEPTH
import app.linksheet.feature.engine.scenario.ScenarioCondition
import fe.std.uri.StdUrl

fun ScenarioCondition.toExpression(url: Expression<StdUrl>): Expression<Boolean> {
    return toExpression(url, depth = 0)
}

private fun ScenarioCondition.toExpression(
    url: Expression<StdUrl>,
    depth: Int,
): Expression<Boolean> {
    check(depth <= SCENARIO_CONDITION_MAX_DEPTH) {
        "Scenario condition nesting exceeds $SCENARIO_CONDITION_MAX_DEPTH"
    }
    return when (this) {
        is ScenarioCondition.AllOf -> combineConditions(conditions, url, depth) { left, right ->
            AndExpression(left, right)
        }

        is ScenarioCondition.AnyOf -> combineConditions(conditions, url, depth) { left, right ->
            OrExpression(left, right)
        }

        is ScenarioCondition.Not -> {
            this.condition ?: TODO("Handle me")
            NotExpression(this.condition.toExpression(url, depth + 1))
        }

        is ScenarioCondition.UrlMatchesPattern -> matchEntireUrl(url, pattern)

        is ScenarioCondition.UrlHostEquals -> StringEqualsExpression(
            left = UrlGetComponentExpression(
                expression = url,
                component = ConstantExpression(Component.Host),
            ),
            right = ConstantExpression(host),
            ignoreCase = true,
        )

        is ScenarioCondition.UrlPathMatchesPattern -> matchEntireUrlPath(url, pattern)
    }
}

private fun combineConditions(
    conditions: List<ScenarioCondition>,
    url: Expression<StdUrl>,
    depth: Int,
    combine: (Expression<Boolean>, Expression<Boolean>) -> Expression<Boolean>,
): Expression<Boolean> {
    check(conditions.isNotEmpty()) { "Logical conditions must not be empty" }
    val iterator = conditions.iterator()
    var expression = iterator.next().toExpression(url, depth + 1)
    while (iterator.hasNext()) {
        expression = combine(expression, iterator.next().toExpression(url, depth + 1))
    }
    return expression
}

private fun matchEntireUrl(url: Expression<StdUrl>, pattern: String): Expression<Boolean> {
    return RegexMatchEntireExpression(
        regex = RegexExpression(ConstantExpression(pattern)),
        string = UrlStringExpression(url),
    )
}

private fun matchEntireUrlPath(url: Expression<StdUrl>, pattern: String): Expression<Boolean> {
    return RegexMatchEntireExpression(
        regex = RegexExpression(ConstantExpression(pattern)),
        string = UrlGetComponentExpression(
            expression = url,
            component = ConstantExpression(Component.Path),
        ),
    )
}
