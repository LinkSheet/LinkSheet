package app.linksheet.feature.engine.usecase

import android.content.Intent
import app.linksheet.feature.engine.core.EngineResult
import app.linksheet.feature.engine.database.entity.ExpressionRuleType
import app.linksheet.feature.engine.eval.KnownTokens
import app.linksheet.feature.engine.eval.expression.*
import app.linksheet.feature.engine.scenario.SimpleRuleAction
import app.linksheet.feature.engine.scenario.SimpleRuleDraft
import fe.std.uri.StdUrl

class SimpleDraftConverterUseCase {
    fun convertToExpression(draft: SimpleRuleDraft): Expression<EngineResult?>? {
        fun buildConditionExpression(): Expression<Boolean>? {
            val regexExpression = draft.regex?.takeIf { it.isNotEmpty() }?.let {
                RegexMatchEntireExpression(
                    regex = RegexExpression(expression = ConstantExpression(it)),
                    string = UrlStringExpression(expression = draft.type.urlToken),
                )
            }
            val sourceAppExpressions = draft.sourceApps.map {
                StringEqualsExpression(
                    left = GetSourceAppExtraExpression(expression = KnownTokens.EngineRunContext),
                    right = ConstantExpression(it),
                    ignoreCase = true,
                )
            }

            val sourceExpression = when (sourceAppExpressions.size) {
                0 -> null
                1 -> sourceAppExpressions.single()
                else -> AnyOfExpression(sourceAppExpressions.toTypedArray())
            }

            if (regexExpression != null && sourceExpression != null) {
                return AllOfExpression(arrayOf(regexExpression, sourceExpression))
            }
            return regexExpression ?: sourceExpression
        }

        if (draft.action == null) return null
        val condition = buildConditionExpression() ?: return null

        return IfExpression(
            condition = condition,
            body = when (val action = draft.action) {
                SimpleRuleAction.ForwardOtherProfile -> ForwardOtherProfileResultExpression(draft.type.urlToken)
                is SimpleRuleAction.Intent -> IntentEngineResultExpression(
                    expression = IntentPackageExpression(
                        action = ConstantExpression(Intent.ACTION_VIEW),
                        data = UrlToAndroidUriExpression(draft.type.urlToken),
                        packageName = ConstantExpression(action.targetApp),
                    ),
                )
            },
        )
    }

    fun convertToDraft(
        type: ExpressionRuleType,
        expression: Expression<EngineResult?>,
    ): SimpleRuleDraft? {
        if (expression !is IfExpression<*>) return null

        (val regex, val sourceApps) = unpackCondition(type, expression.condition) ?: return null
        val action = unpackBody(type, expression.body) ?: return null

        return SimpleRuleDraft(
            type = type,
            regex = regex,
            sourceApps = sourceApps,
            action = action,
        )
    }

    private data class ParsedCondition(
        val regex: String?,
        val sourceApps: Set<String>,
    )

    private fun unpackCondition(type: ExpressionRuleType, condition: Expression<Boolean>): ParsedCondition? {
        var regex: String? = null
        val sourceApps = mutableSetOf<String>()

        fun unpackSourceAppPackage(expr: StringEqualsExpression): Boolean {
            val left = expr.left as? GetSourceAppExtraExpression ?: return false
            if (!left.expression.isToken(KnownTokens.EngineRunContext)) return false

            val right = expr.right as? ConstantExpression<*> ?: return false
            val packageName = right.const as? String ?: return false
            sourceApps += packageName
            return true
        }

        fun unpackUrlRegexMatch(expr: RegexMatchEntireExpression): Boolean {
            if (regex != null) return false
            val regexExpr = expr.regex as? RegexExpression ?: return false
            val stringExpr = expr.string as? UrlStringExpression ?: return false
            if (!stringExpr.expression.isToken(type.urlToken)) return false

            val patternExpr = regexExpr.expression as? ConstantExpression<*> ?: return false
            val pattern = patternExpr.const as? String ?: return false
            regex = pattern
            return true
        }

        fun unpackSourceApps(expr: Expression<Boolean>): Boolean {
            if (sourceApps.isNotEmpty()) return false
            if (expr is StringEqualsExpression) {
                return unpackSourceAppPackage(expr)
            }
            if (expr is AnyOfExpression) {
                if (expr.expressions.isEmpty()) return false
                return expr.expressions.all { item ->
                    item is StringEqualsExpression && unpackSourceAppPackage(item)
                }
            }
            return false
        }

        fun unpackConditionItem(item: Expression<Boolean>): Boolean {
            return when (item) {
                is StringEqualsExpression, is AnyOfExpression -> unpackSourceApps(item)
                is RegexMatchEntireExpression -> unpackUrlRegexMatch(item)
                else -> false
            }
        }

        val ok = when (condition) {
            is AllOfExpression -> condition.expressions.isNotEmpty() && condition.expressions.all(::unpackConditionItem)
            else -> unpackConditionItem(condition)
        }
        if (!ok) return null
        if (regex == null && sourceApps.isEmpty()) return null

        return ParsedCondition(regex = regex, sourceApps = sourceApps)
    }

    private fun unpackBody(type: ExpressionRuleType, body: Expression<*>): SimpleRuleAction? {
        if (body is ForwardOtherProfileResultExpression) {
            if (!body.expression.isToken(type.urlToken)) return null
            return SimpleRuleAction.ForwardOtherProfile
        }
        if (body is IntentEngineResultExpression) {
            val intentExpr = body.expression as? IntentPackageExpression ?: return null
            val actionExpr = intentExpr.action as? ConstantExpression<*> ?: return null
            if (actionExpr.const != Intent.ACTION_VIEW) return null

            val dataExpr = intentExpr.data as? UrlToAndroidUriExpression ?: return null
            if (!dataExpr.expression.isToken(type.urlToken)) return null

            val pkgExpr = intentExpr.packageName as? ConstantExpression<*> ?: return null
            val pkg = pkgExpr.const as? String ?: return null
            return SimpleRuleAction.Intent(targetApp = pkg)
        }
        return null
    }

    private val ExpressionRuleType.urlToken: InjectTokenExpression<StdUrl>
        get() = when (this) {
            ExpressionRuleType.Pre -> KnownTokens.OriginalUrl
            ExpressionRuleType.Post -> KnownTokens.ResultUrl
        }

    private fun Expression<*>.isToken(token: InjectTokenExpression<*>): Boolean {
        return this is InjectTokenExpression<*> && this.name == token.name
    }
}
