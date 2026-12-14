package com.sladamos.scanner.connection

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

class PhoneKeys {

    private val secureRandom = SecureRandom()
    private val keyBytes = 32

    fun newKey(): String {
        val bytes = ByteArray(keyBytes)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun hashOf(phoneKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(phoneKey.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
