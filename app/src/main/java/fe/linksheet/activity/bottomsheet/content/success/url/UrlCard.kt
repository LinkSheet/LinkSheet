package fe.linksheet.activity.bottomsheet.content.success.url

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.linksheet.compose.preview.TestImageLoader
import app.linksheet.compose.theme.HkGroteskFontFamily
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import io.github.fornewid.placeholder.foundation.PlaceholderHighlight
import io.github.fornewid.placeholder.material3.placeholder
import io.github.fornewid.placeholder.material3.shimmer
import me.saket.unfurl.UnfurlResult
import app.linksheet.compose.R as CommonR

@Composable
fun UrlCard(
    uri: String,
    unfurlResult: UnfurlResult?,
    imageLoader: ImageLoader?,
    onDoubleClick: (() -> Unit)? = null,
    onEditClick: () -> Unit
) {
    val data = when (unfurlResult) {
        null -> null
        else -> UrlCardData(unfurlResult.title, unfurlResult.favicon, unfurlResult.thumbnail)
    }

    UrlCard(
        uri = uri,
        data = data,
        imageLoader = imageLoader,
        onDoubleClick = onDoubleClick,
        onEditClick = onEditClick
    )
}

data class UrlCardData(
    val title: String?,
    val favicon: Any?,
    val thumbnail: Any?,
)

@Composable
fun UrlCard(
    uri: String,
    data: UrlCardData? = null,
    imageLoader: ImageLoader? = null,
    onDoubleClick: (() -> Unit)? = null,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    var showFullUrl by remember { mutableStateOf(false) }
//    var expanded by remember { mutableStateOf(true) }

    val platform = LocalPlatformContext.current
    val imageLoader = remember {
        imageLoader ?: SingletonImageLoader.get(platform)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardDefaults.shape)
            .combinedClickable(
                onClick = {},
                onDoubleClick = onDoubleClick,
                onLongClick = {
                    showFullUrl = !showFullUrl
                }
            )
            .layoutId("url_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (data?.thumbnail != null) {
                UrlCardThumbnail(imageLoader = imageLoader, thumbnail = data.thumbnail)
            }

            Row(
                modifier = Modifier
                    .heightIn(
                        min = 60.dp,
                        max = if (!showFullUrl && data == null) 60.dp else Dp.Unspecified
                    )
//                    .thenIf(!showFullUrl && data == null) { it.heightIn(min = 60.dp) }
                    .padding(start = 10.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (data?.favicon != null) {
                    UrlCardFavicon(imageLoader = imageLoader, favicon = data.favicon)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (data?.title != null) {
                        Text(
                            text = data.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = HkGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = uri,
                        maxLines = if (showFullUrl) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp,
                    )
                }

                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    // TODO: Checkout if we should reduce this button's size
                    FilledTonalIconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(id = CommonR.string.generic__text_edit)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlCardThumbnail(imageLoader: ImageLoader, thumbnail: Any) {
    SubcomposeAsyncImage(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 200.dp)
            .testTag("thumbnail"),
        model = thumbnail.toString(),
        imageLoader = imageLoader,
        alignment = Alignment.Center,
        contentScale = ContentScale.FillWidth,
        contentDescription = ""
    ) {
        val state by painter.state.collectAsState()
        when (state) {
            is AsyncImagePainter.State.Success -> {
                SubcomposeAsyncImageContent(modifier = Modifier.clip(CardDefaults.shape))
            }

            is AsyncImagePainter.State.Empty, is AsyncImagePainter.State.Loading -> {
                Spacer(
                    modifier = Modifier
                        .requiredHeight(200.dp)
                        .clip(CardDefaults.shape)
                        .placeholder(
                            visible = true,
                            highlight = PlaceholderHighlight.shimmer(),
                        )
                )
            }

            is AsyncImagePainter.State.Error -> {
            }
        }
    }
}

@Composable
private fun UrlCardFavicon(imageLoader: ImageLoader, favicon: Any) {
    SubcomposeAsyncImage(
        modifier = Modifier
            .size(16.dp)
            .testTag("favicon"),
        // favicon has type Any -> unfurler passed HttpUrl -> call toString to ensure coil can handle it
        model = favicon.toString(),
        imageLoader = imageLoader,
        contentDescription = ""
    ) {
        val state by painter.state.collectAsState()
        if (state is AsyncImagePainter.State.Success) {
            SubcomposeAsyncImageContent(
                modifier = Modifier.size(16.dp),
                contentScale = ContentScale.FillHeight
            )
        }
    }
}

class UrlCardPreviewData(
    val url: String,
    val data: UrlCardData?,
)

private class UrlCardPreviewProvider : PreviewParameterProvider<UrlCardPreviewData> {
    override val values: Sequence<UrlCardPreviewData> = sequenceOf(
        UrlCardPreviewData(
            url = "https://www.youtube.com/watch?v=EwpDg9hfZeY",
            data = UrlCardData(
                title = "Top 15 Best Android Apps - March 2025!",
                favicon = "6jdOxUfMlrA",
                thumbnail = "6jdOxUfMlrA"
            )
        ),
        UrlCardPreviewData(
            url = "https://www.youtube.com/watch?v=EwpDg9hfZeY",
            data = UrlCardData(
                title = "Top 20 Best Android Apps - April 2025!",
                favicon = "EwpDg9hfZeY",
                thumbnail = "EwpDg9hfZeY",
            )
        ),
        UrlCardPreviewData(
            url = "https://linksheet.app",
            data = null
        )
    )
}

@Composable
@Preview
private fun UrlCardPreview(@PreviewParameter(UrlCardPreviewProvider::class) data: UrlCardPreviewData) {
    val imageLoader = TestImageLoader(LocalContext.current) {
        default(ColorImage(Color.Blue.toArgb()))
    }

    UrlCard(
        uri = data.url,
        data = data.data,
        imageLoader = imageLoader,
        onEditClick = {}
    )
}
