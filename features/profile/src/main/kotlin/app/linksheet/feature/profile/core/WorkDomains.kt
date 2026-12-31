package app.linksheet.feature.profile.core

import java.net.URI
import java.net.URISyntaxException

internal object WorkDomains {
    private val label = Regex("[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?")

    private fun rules(text: String) = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }

    fun isValid(text: String) = rules(text).all { rule ->
        val host = rule.removePrefix(".")
        host.length <= 253 && host.split('.').all { label.matches(it) }
    }

    fun matches(text: String, url: String): Boolean {
        if (text.isBlank()) return false
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return false
        }
        if (!uri.scheme.equals("https", true) && !uri.scheme.equals("http", true)) return false
        if (uri.rawUserInfo != null || uri.port !in -1..65535) return false
        val host = uri.host?.removeSuffix(".") ?: return false
        return rules(text).any { rule ->
            if (rule.startsWith('.')) host.endsWith(rule, ignoreCase = true)
            else host.equals(rule, ignoreCase = true)
        }
    }
}
