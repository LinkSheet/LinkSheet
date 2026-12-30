package fe.linksheet.activity.bottomsheet.content.success.appcontent

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import app.linksheet.compose.theme.HkGroteskFontFamily
import app.linksheet.feature.app.core.ActivityAppInfo
import app.linksheet.feature.app.ui.AppInfoIcon
import app.linksheet.feature.app.ui.AppPackageText
import app.linksheet.feature.app.ui.toLabel
import app.linksheet.feature.app.fake.PackageInfoFakes
import app.linksheet.feature.app.fake.YatsePackageInfoFake
import app.linksheet.feature.app.util.PackageInfoFake
import app.linksheet.feature.app.util.toActivityAppInfo
import fe.linksheet.R

object AppListItemRowDefaults {
    val RowHeight = 60.dp
}

@Composable
fun AppListItemRow(
    modifier: Modifier = Modifier,
    appInfo: ActivityAppInfo,
    preferred: Boolean,
    showPackage: Boolean
) {
    val label = appInfo.toLabel(LocalResources.current)
    Row(
        modifier = modifier.then(Modifier.height(IntrinsicSize.Min)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppInfoIcon(appInfo = appInfo)

        Column {
            if (preferred) {
                Text(
                    text = stringResource(id = R.string.open_with_app, label),
                    fontFamily = HkGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(text = label)
            }

            if (showPackage) {
                AppPackageText(appInfo = appInfo)
            }
        }
    }
}

private data class PreviewAppListItemState(
    val fake: PackageInfoFake,
    val preferred: Boolean,
    val showPackage: Boolean
)

private class ActivityAppInfoPreviewParameter() : PreviewParameterProvider<PreviewAppListItemState> {
    override val values = sequenceOf(
        PreviewAppListItemState(PackageInfoFakes.Youtube, preferred = false, showPackage = false),
        PreviewAppListItemState(PackageInfoFakes.Youtube, preferred = false, showPackage = true),
        PreviewAppListItemState(PackageInfoFakes.Youtube, preferred = true, showPackage = false),
        PreviewAppListItemState(PackageInfoFakes.Youtube, preferred = true, showPackage = true),
        PreviewAppListItemState(YatsePackageInfoFake, preferred = true, showPackage = true),
    )
}

@Preview(showBackground = true)
@Composable
private fun AppListItemRowPreview(@PreviewParameter(ActivityAppInfoPreviewParameter::class) state: PreviewAppListItemState) {
    AppListItemRow(
        appInfo = state.fake.toActivityAppInfo(),
        preferred = state.preferred,
        showPackage = state.showPackage
    )
}
