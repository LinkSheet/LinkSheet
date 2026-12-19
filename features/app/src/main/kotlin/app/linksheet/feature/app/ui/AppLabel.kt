package app.linksheet.feature.app.ui

import android.content.res.Resources
import app.linksheet.feature.app.R
import app.linksheet.feature.app.core.ActivityAppInfo


fun ActivityAppInfo.toLabel(resources: Resources): String {
    if (componentLabel != null) {
        return resources.getString(R.string.app__text_label_app_component, appInfo.label, componentLabel)
    }
    return appInfo.label
}

