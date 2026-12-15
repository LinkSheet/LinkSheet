package app.linksheet.feature.shizuku.preference

import app.linksheet.api.PreferenceRegistry
import app.linksheet.util.jsonMapped
import fe.android.preference.helper.Preference
import fe.gson.context.GlobalGsonContext
import rikka.shizuku.ShizukuProvider

interface ShizukuPreferences {
    val enable: Preference.Boolean
    val autoDisableLinkHandling: Preference.Boolean
    val manager: Preference.Mapped<ShizukuManager, String>
}

fun shizukuPreferences(registry: PreferenceRegistry): ShizukuPreferences {
    return object : ShizukuPreferences {
        override val enable = registry.boolean("enable_shizuku", false)
        override val autoDisableLinkHandling = registry.boolean("auto_disable_link_handling", false)
        override val manager = registry.jsonMapped<ShizukuManager>(
            key = "shizuku__manager",
            default = ShizukuManager(
                ShizukuProvider.MANAGER_APPLICATION_ID,
                listOf("268b5590e868fb08bae7e0ac413564cd1ff88f5ccff74af9dbd0dc918e30db30")
            ),
            gson = GlobalGsonContext.compactGson
        )
    }
}

data class ShizukuManager(
    val packageName: String,
    val certs: List<String>,
    val multipleSigners: Boolean = false,
)
