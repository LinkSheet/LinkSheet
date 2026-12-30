@file:OptIn(ExperimentalSerializationApi::class)

package app.linksheet.feature.engine.eval

import androidx.annotation.Keep
import app.linksheet.feature.engine.core.EngineResult
import app.linksheet.feature.engine.eval.expression.Expression
import fe.std.result.StdResult
import fe.std.result.tryCatch
import kotlinx.serialization.*
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber

open class BundleSerializer internal constructor(
    private val protobuf: ProtoBuf
) {
    companion object Default : BundleSerializer(protobuf = ProtoBuf.Default) {
        const val CURRENT_VERSION = 1
    }

    private fun <R, E : Expression<R>> makeBundle(version: Int, expression: E): ExpressionBundle {
        @Suppress("UNCHECKED_CAST")
        return ExpressionBundle(version, expression as Expression<EngineResult?>)
    }

    fun <R, E : Expression<R>> encodeToHexString(version: Int, expression: E): StdResult<String> {
        return tryCatch { protobuf.encodeToHexString(makeBundle(version, expression)) }
    }

    fun encodeToHexString(expression: ExpressionBundle): StdResult<String> {
        return tryCatch { protobuf.encodeToHexString(expression) }
    }

    fun <R, E : Expression<R>> encodeToByteArray(expression: E): StdResult<ByteArray> {
        return tryCatch { protobuf.encodeToByteArray(makeBundle(CURRENT_VERSION, expression)) }
    }

    fun encodeToByteArray(expression: ExpressionBundle): StdResult<ByteArray> {
        return tryCatch { protobuf.encodeToByteArray(expression) }
    }

    fun decodeFromHexString(hexString: String): StdResult<ExpressionBundle> {
        return tryCatch { protobuf.decodeFromHexString(hexString) }
    }

    fun decodeFromByteArray(bytes: ByteArray): StdResult<ExpressionBundle> {
        return tryCatch { protobuf.decodeFromByteArray(bytes) }
    }
}

@Keep
@Serializable
@SerialName("-")
class ExpressionBundle(
    @ProtoNumber(1)
    val version: Int,
    @ProtoNumber(2)
    val expression: Expression<EngineResult?>,
)
