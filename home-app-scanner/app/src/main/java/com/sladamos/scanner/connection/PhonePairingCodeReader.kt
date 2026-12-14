package com.sladamos.scanner.connection

import java.net.URLDecoder
import java.util.UUID

class PhonePairingCodeReader {

    private val prefix = "homeapp-phone:1?"
    private val olderPrefix = "homeapp-scan:"
    private val secureScheme = "https://"

    fun isFromOlderHomeApp(text: String): Boolean = text.startsWith(olderPrefix)

    fun read(text: String): PhonePairingCode? {
        if (!text.startsWith(prefix)) {
            return null
        }
        val values = runCatching { valuesOf(text.removePrefix(prefix)) }.getOrDefault(emptyMap())
        val projectUrl = values["url"] ?: return null
        val publishableKey = values["key"] ?: return null
        val pairingId = values["pairing"] ?: return null
        val pairingSecret = values["secret"] ?: return null
        if (!projectUrl.startsWith(secureScheme) || !isUuid(pairingId) || pairingSecret.isBlank()) {
            return null
        }
        return PhonePairingCode(projectUrl.trimEnd('/'), publishableKey, pairingId, pairingSecret)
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
