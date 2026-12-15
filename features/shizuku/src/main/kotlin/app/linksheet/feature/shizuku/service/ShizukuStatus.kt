package app.linksheet.feature.shizuku.service


data class ShizukuStatus(
    val installed: Boolean,
    val validSignature: Boolean,
    val running: Boolean,
    val permission: Boolean
) {
    companion object {
        val Unknown = ShizukuStatus(
            installed = false,
            validSignature = false,
            running = false,
            permission = false
        )
    }

    val allOk = installed && validSignature && permission && running
}
