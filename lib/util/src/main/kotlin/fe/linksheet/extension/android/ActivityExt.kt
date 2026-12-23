package fe.linksheet.extension.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import fe.std.result.IResult
import fe.std.result.tryCatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun Activity.tryStartActivity(intent: Intent): IResult<Unit> {
    return tryCatch { startActivity(intent) }
}

suspend fun Context.showToastSuspending(
    @StringRes textId: Int,
    duration: Int = Toast.LENGTH_SHORT
) {
    withContext(Dispatchers.Main) {
        Toast.makeText(this@showToastSuspending, getString(textId), duration).show()
    }
}

suspend fun Activity.showToastSuspending(@StringRes textId: Int, duration: Int = Toast.LENGTH_SHORT) {
    (this as Context).showToastSuspending(textId = textId, duration = duration)
}

fun Activity.showToast(
    @StringRes textId: Int,
    duration: Int = Toast.LENGTH_SHORT,
    uiThread: Boolean = false,
) {
    showToast(getString(textId), duration, uiThread)
}

fun Activity.showToast(
    text: String,
    duration: Int = Toast.LENGTH_SHORT,
    uiThread: Boolean = false,
) {
    val toast = { Toast.makeText(this, text, duration).show() }

    if (uiThread) runOnUiThread(toast)
    else toast()
}
