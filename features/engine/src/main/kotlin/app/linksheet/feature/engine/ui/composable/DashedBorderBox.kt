package app.linksheet.feature.engine.ui.composable

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun DashedBorderBox(
    modifier: Modifier = Modifier,
    text: AnnotatedString,
    fontSize: TextUnit = 10.sp,
    surface: Color,
    strokeWidth: Dp = 1.dp,
    color: () -> Color,
    cornerRadius: Dp = 12.dp,
    padding: Dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val labelHalfHeight = with(LocalDensity.current) { fontSize.toDp() / 2 }
    val contentTopPadding = maxOf(padding, labelHalfHeight + 2.dp)

    Box(
        modifier = modifier
            .padding(top = labelHalfHeight + 2.dp)
            .dashedBorder(text, fontSize, surface, strokeWidth, color, cornerRadius),
    ) {
        Column(
            modifier = Modifier.padding(
                start = padding,
                top = contentTopPadding,
                end = padding,
                bottom = padding,
            ),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

private fun Modifier.dashedBorder(
    text: AnnotatedString,
    fontSize: TextUnit,
    surface: Color,
    strokeWidth: Dp,
    color: () -> Color,
    cornerRadius: Dp,
): Modifier = composed {
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { strokeWidth.toPx() }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    val textMeasurer = rememberTextMeasurer()

    then(
        Modifier.drawWithCache {
            val stroke = Stroke(
                width = strokeWidthPx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
            )
            onDrawBehind {
                val borderColor = color()
                drawRoundRect(
                    color = borderColor,
                    style = stroke,
                    cornerRadius = CornerRadius(cornerRadiusPx),
                )

                val textLayoutResult = textMeasurer.measure(
                    text = text,
                    style = TextStyle(
                        color = borderColor,
                        background = surface,
                        fontSize = fontSize,
                    ),
                )
                drawText(
                    textLayoutResult = textLayoutResult,
                    topLeft = Offset(
                        x = cornerRadiusPx,
                        y = -textLayoutResult.size.height / 2f,
                    ),
                )
            }
        },
    )
}
