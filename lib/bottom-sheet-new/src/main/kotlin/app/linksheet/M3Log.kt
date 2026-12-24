package app.linksheet

import fe.composekit.mozilla.components.support.base.log.logger.Logger

object M3Log {
    private val logger = Logger("M3Log")
    private var enabled = false

    fun d(throwable: Throwable? = null, block: () -> String) {
        if (!enabled) return
        logger.debug(throwable =throwable, block= block)
    }

    fun setEnabled(it: Boolean) {
        this.enabled = it
    }
}
