package app.linksheet.compose.appbar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import app.linksheet.compose.theme.HkGroteskFontFamily
import fe.android.compose.text.TextContent
import fe.android.compose.text.TextContentWrapper
import app.linksheet.compose.R as CommonR

@Composable
fun SaneAppBarTitle(modifier: Modifier = Modifier, headline: TextContent) {
    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.merge(
            TextStyle(fontFamily = HkGroteskFontFamily, fontWeight = FontWeight.SemiBold),
        ),
    ) {
        TextContentWrapper(modifier = modifier, textContent = headline)
    }
}

@Composable
fun SaneAppBarBackButton(
    modifier: Modifier = Modifier,
    onBackPressed: () -> Unit
) {
    IconButton(modifier = modifier, onClick = onBackPressed) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(CommonR.string.generic__button_text_back),
        )
    }
}
