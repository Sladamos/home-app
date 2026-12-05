package com.sladamos.scanner

import java.net.URLDecoder
import java.util.UUID

class PairingCodeReader {

    private val prefix = "homeapp-scan:1?"
    private val secureScheme = "https://"

    fun read(text: String): PairingCode? {
        if (!text.startsWith(prefix)) {
            return null
        }
        val values = valuesOf(text.removePrefix(prefix))
        val projectUrl = values["url"] ?: return null
        val publishableKey = values["key"] ?: return null
        val sessionId = values["session"] ?: return null
        val sessionSecret = values["secret"] ?: return null
        if (!projectUrl.startsWith(secureScheme) || !isUuid(sessionId) || sessionSecret.isBlank()) {
            return null
        }
        val coverFor = values["cover"]?.takeIf { title -> title.isNotBlank() }
        return PairingCode(projectUrl.trimEnd('/'), publishableKey, sessionId, sessionSecret, coverFor)
    }

    private fun valuesOf(query: String): Map<String, String> {
        return query.split("&")
            .map { part -> part.split("=", limit = 2) }
            .filter { pair -> pair.size == 2 }
            .associate { pair -> pair[0] to URLDecoder.decode(pair[1], "UTF-8") }
    }

    private fun isUuid(text: String): Boolean {
        return runCatching { UUID.fromString(text) }
            .map { uuid -> uuid.toString() == text.lowercase() }
            .getOrDefault(false)
    }
}
