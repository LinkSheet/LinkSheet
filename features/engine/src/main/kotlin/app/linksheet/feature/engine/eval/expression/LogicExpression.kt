@file:OptIn(ExperimentalSerializationApi::class)

package app.linksheet.feature.engine.eval.expression

import androidx.annotation.Keep
import app.linksheet.feature.engine.eval.EvalContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Keep
@Serializable
@SerialName(OpCodes.AND)
class AndExpression(
    @ProtoNumber(1)
    override val left: Expression<Boolean>,
    @ProtoNumber(2)
    override val right: Expression<Boolean>
) : LeftRightExpression<Boolean> {
    override fun eval(ctx: EvalContext): Boolean {
        return left.eval(ctx) && right.eval(ctx)
    }
}

@Keep
@Serializable
@SerialName(OpCodes.ALL_OF)
class AllOfExpression(
    @ProtoNumber(1)
    val expressions: Array<Expression<Boolean>>,
) : Expression<Boolean> {
    override fun eval(ctx: EvalContext): Boolean {
        for (expression in expressions) {
            if (!expression.eval(ctx)) return false
        }
        return true
    }
}

@Keep
@Serializable
@SerialName(OpCodes.OR)
class OrExpression(
    @ProtoNumber(1)
    override val left: Expression<Boolean>,
    @ProtoNumber(2)
    override val right: Expression<Boolean>
) : LeftRightExpression<Boolean> {
    override fun eval(ctx: EvalContext): Boolean {
        return left.eval(ctx) || right.eval(ctx)
    }
}

@Keep
@Serializable
@SerialName(OpCodes.ANY_OF)
class AnyOfExpression(
    @ProtoNumber(1)
    val expressions: Array<Expression<Boolean>>,
) : Expression<Boolean> {
    override fun eval(ctx: EvalContext): Boolean {
        for (expression in expressions) {
            if (expression.eval(ctx)) return true
        }
        return false
    }
}

@Keep
@Serializable
@SerialName(OpCodes.NOT)
class NotExpression(
    @ProtoNumber(1)
    val expression: Expression<Boolean>
) : Expression<Boolean> {
    override fun eval(ctx: EvalContext): Boolean {
        return !expression.eval(ctx)
    }
}
