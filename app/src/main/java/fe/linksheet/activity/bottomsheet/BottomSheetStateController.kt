package fe.linksheet.activity.bottomsheet

import android.app.Activity
import kotlinx.coroutines.CompletionHandler
import kotlinx.coroutines.Job

interface BottomSheetStateController {
    val dispatch: (BottomSheetInteraction) -> Unit
}

fun Activity.hideAndFinish(hideSheet: () -> Job) {
    val job = hideSheet()
    val onCompletion: CompletionHandler? = { finish() }
    if (onCompletion != null) {
        job.invokeOnCompletion(onCompletion)
    }
}

class DefaultBottomSheetStateController(
    override val dispatch: (BottomSheetInteraction) -> Unit,
) : BottomSheetStateController
