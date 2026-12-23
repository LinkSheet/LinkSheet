package fe.linksheet.activity.bottomsheet.content.success.url

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.DoubleArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.linksheet.compose.extension.toImageBitmap
import app.linksheet.compose.preview.PreviewTheme
import app.linksheet.feature.downloader.core.DownloadCheckResult
import app.linksheet.feature.libredirect.LibRedirectResult
import app.linksheet.feature.profile.core.CrossProfile
import coil3.ImageLoader
import fe.android.compose.icon.BitmapIconPainter.Companion.bitmap
import fe.android.compose.icon.IconPainter
import fe.android.compose.icon.iconPainter
import fe.android.compose.text.DefaultContent.Companion.text
import fe.android.compose.text.StringResourceContent.Companion.textContent
import fe.android.compose.text.TextContent
import fe.linksheet.R
import fe.linksheet.activity.bottomsheet.AppInteraction
import fe.linksheet.activity.bottomsheet.BottomSheetInteraction
import fe.linksheet.activity.bottomsheet.BottomSheetStateController
import fe.linksheet.activity.bottomsheet.ClickModifier
import fe.linksheet.module.resolver.IntentResolveResult
import me.saket.unfurl.UnfurlResult
import app.linksheet.feature.downloader.R as DownloaderR


@Composable
fun UrlBarWrapper(
    result: IntentResolveResult.Default,
    imageLoader: ImageLoader?,
    enableDownloader: Boolean,
    enableIgnoreLibRedirectButton: Boolean,
    enableOpenExternallyButton: Boolean,
    enableUrlCardDoubleTap: Boolean,
    enableManualRedirect: Boolean,
    enableManualDownload: Boolean,
    controller: BottomSheetStateController,
    profiles: List<CrossProfile>?,
) {
    val uriString = result.uri.toString()

    UrlBar(
        uri = uriString,
        imageLoader = imageLoader,
        profiles = profiles,
        unfurlResult = result.unfurlResult,
        actions = UrlBarActions(
            downloadable = when {
                enableDownloader -> result.downloadable as? DownloadCheckResult.Downloadable
                else -> null
            },
            libRedirect = when {
                enableIgnoreLibRedirectButton -> result.libRedirectResult as? LibRedirectResult.Redirected
                else -> null
            },
            openExternalIntent = if (enableOpenExternallyButton && result.customTab) result.intent else null,
            manualRedirect = enableManualRedirect,
            manualDownload = enableManualDownload,
        ),
        dispatch = controller.dispatch,
        onDoubleClick = enableUrlCardDoubleTap.if2 {
            if (result.app != null) {
                controller.dispatch(
                    AppInteraction.PreferredAppChoiceButton(
                        result.app,
                        ClickModifier.None,
                        result.intent
                    )
                )
            }
        }
    )
}

@Suppress("NOTHING_TO_INLINE")
inline fun <T> Boolean.if2(fn: T): T? {
    return if (this) fn else null
}

@Immutable
data class UrlBarActions(
    val downloadable: DownloadCheckResult.Downloadable? = null,
    val libRedirect: LibRedirectResult.Redirected? = null,
    val openExternalIntent: Intent? = null,
    val manualRedirect: Boolean = false,
    val manualDownload: Boolean = false,
)

@Composable
fun UrlBar(
    uri: String,
    imageLoader: ImageLoader?,
    unfurlResult: UnfurlResult?,
    profiles: List<CrossProfile>?,
    actions: UrlBarActions,
    dispatch: (BottomSheetInteraction) -> Unit,
    onDoubleClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        UrlCard(
            uri = uri,
            imageLoader = imageLoader,
            unfurlResult = unfurlResult,
            onDoubleClick = onDoubleClick,
            onEditClick = { dispatch(BottomSheetInteraction.Edit(uri)) }
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            item(key = R.string.copy_url) {
                UrlActionButton(
                    text = textContent(R.string.copy_url),
                    icon = Icons.Filled.ContentCopy.iconPainter,
                    onClick = { dispatch(BottomSheetInteraction.CopyUrl(uri)) }
                )
            }

            item(key = R.string.share) {
                UrlActionButton(
                    text = textContent(R.string.share),
                    icon = Icons.Outlined.Share.iconPainter,
                    onClick = { dispatch(BottomSheetInteraction.ShareUrl(uri)) }
                )
            }

            val downloadable = actions.downloadable
            if (downloadable != null) {
                item(key = R.string.download) {
                    UrlActionButton(
                        text = textContent(R.string.download),
                        icon = Icons.Filled.Download.iconPainter,
                        onClick = { dispatch(BottomSheetInteraction.StartDownload(uri, downloadable)) }
                    )
                }
            } else if (actions.manualDownload) {
                item(key = DownloaderR.string.action_downloader__try_to_download) {
                    UrlActionButton(
                        text = textContent(DownloaderR.string.action_downloader__try_to_download),
                        icon = Icons.Rounded.Search.iconPainter,
                        onClick = { dispatch(BottomSheetInteraction.ManualDownload(uri)) }
                    )
                }
            }

            val libRedirect = actions.libRedirect
            if (libRedirect != null) {
                item(key = R.string.ignore_libredirect) {
                    UrlActionButton(
                        text = textContent(R.string.ignore_libredirect),
                        icon = Icons.Filled.FastForward.iconPainter,
                        onClick = { dispatch(BottomSheetInteraction.IgnoreLibRedirect(libRedirect)) }
                    )
                }
            }

            if (actions.manualRedirect) {
                item(key = R.string.bottom_sheet__button_manual_redirect) {
                    UrlActionButton(
                        text = textContent(R.string.bottom_sheet__button_manual_redirect),
                        icon = Icons.Rounded.DoubleArrow.iconPainter,
                        onClick = { dispatch(BottomSheetInteraction.ManualRedirect(uri)) }
                    )
                }
            }

            val openExternalIntent = actions.openExternalIntent
            if (openExternalIntent != null) {
                item(key = R.string.bottom_sheet__button_open_externally) {
                    UrlActionButton(
                        text = textContent(R.string.bottom_sheet__button_open_externally),
                        icon = Icons.AutoMirrored.Rounded.OpenInNew.iconPainter,
                        onClick = { dispatch(BottomSheetInteraction.OpenExternally(openExternalIntent)) }
                    )
                }
            }

            if (profiles != null) {
                for (target in profiles) {
                    item {
                        UrlActionButton(
                            text = text(target.switchLabel),
                            icon = bitmap(target.drawable.toImageBitmap()),
                            onClick = { dispatch(BottomSheetInteraction.SwitchProfile(uri, target)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlActionButton(text: TextContent, icon: IconPainter, onClick: () -> Unit) {
    val painter = icon.rememberPainter()

    ElevatedAssistChip(
        onClick = onClick,
        elevation = AssistChipDefaults.assistChipElevation(),
        shape = CircleShape,
        leadingIcon = {
            Icon(
                modifier = Modifier.size(18.dp),
                painter = painter,
                tint = MaterialTheme.colorScheme.onSurface,
                contentDescription = null
            )
        },
        label = text.content
    )
}

@Preview(name = "UrlPreview", showBackground = true)
@Composable
private fun UrlBarPreview() {
    PreviewTheme {
        UrlBar(
            uri = "https://developer.android.com/jetpack/compose/text/configure-layout",
            unfurlResult = null,
            imageLoader = null,
            actions = UrlBarActions(),
            dispatch = {},
//            editUri = { it },
            profiles = null,
            onDoubleClick = null,
        )
    }
}
