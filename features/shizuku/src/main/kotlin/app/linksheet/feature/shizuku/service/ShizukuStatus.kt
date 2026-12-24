package app.linksheet.feature.shizuku.service

sealed interface ShizukuStatus {
    data object Unknown : ShizukuStatus
    data object NoManagerSelected : ShizukuStatus
    data object SelectedManagerNotInstalled : ShizukuStatus
    data object SelectedHasIncorrectSignature : ShizukuStatus

    data class RuntimeStatus(val running: Boolean, val permission: Boolean?) : ShizukuStatus
}

val ShizukuStatus.allOk: Boolean
    get() = this is ShizukuStatus.RuntimeStatus && permission == true && running
