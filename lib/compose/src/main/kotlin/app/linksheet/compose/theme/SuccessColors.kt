package app.linksheet.compose.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.ktx.rememberTonalPalette
import com.materialkolor.ktx.toneColor

@Immutable
data class SuccessColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
)

val LocalSuccessColors = staticCompositionLocalOf<SuccessColors> {
    error("SuccessColors not provided")
}

@Composable
fun rememberSuccessColors(seedColor: Color, darkTheme: Boolean): SuccessColors {
    val palette = rememberTonalPalette(seed = Color(0xFF1A7F37), harmonizeWith = seedColor)
    return remember(palette, darkTheme) {
        if (darkTheme) {
            SuccessColors(
                success = palette.toneColor(80),
                onSuccess = palette.toneColor(20),
                successContainer = palette.toneColor(30),
                onSuccessContainer = palette.toneColor(90),
            )
        } else {
            SuccessColors(
                success = Color(0xFF3B693A),
                onSuccess = Color.White,
                successContainer = Color(0xFFBCF0B4),
                onSuccessContainer = Color(0xFF002105),
            )
        }
    }
}
