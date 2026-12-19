package app.linksheet.feature.app.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import app.linksheet.feature.app.core.ActivityAppInfo

@Composable
fun AppPackageText(modifier: Modifier = Modifier, appInfo: ActivityAppInfo)  {
    Text(
        modifier = modifier,
        text = appInfo.packageName,
        fontSize = 12.sp,
        lineHeight = 12.sp
    )
}
