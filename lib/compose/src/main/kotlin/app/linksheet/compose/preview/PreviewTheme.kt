package app.linksheet.compose.preview

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.linksheet.compose.theme.DarkColors
import app.linksheet.compose.theme.LightColors
import app.linksheet.compose.theme.LocalSuccessColors
import app.linksheet.compose.theme.NewTypography
import app.linksheet.compose.theme.rememberSuccessColors
import fe.android.compose.feedback.LocalHapticFeedbackInteraction
import fe.android.compose.feedback.PreviewHapticFeedbackInteraction

@Composable
fun PreviewTheme(content: @Composable () -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val successColors = rememberSuccessColors(colorScheme.primary, darkTheme)
    CompositionLocalProvider(
        LocalHapticFeedbackInteraction provides PreviewHapticFeedbackInteraction,
        LocalSuccessColors provides successColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NewTypography,
            content = content
        )
    }
}
