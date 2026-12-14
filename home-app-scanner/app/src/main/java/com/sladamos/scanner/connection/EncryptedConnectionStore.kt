package com.sladamos.scanner.connection

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class EncryptedConnectionStore(
    context: Context,
    private val savedConnectionText: SavedConnectionText,
) : ConnectionStore {

    private val preferences = context.getSharedPreferences("connection", Context.MODE_PRIVATE)
    private val contentName = "content"
    private val vectorName = "vector"
    private val keyStoreType = "AndroidKeyStore"
    private val keyAlias = "homeapp-connection"
    private val transformation = "AES/GCM/NoPadding"
    private val keyBits = 256
    private val tagBits = 128

    override fun read(): SavedConnection? {
        val content = preferences.getString(contentName, null) ?: return null
        val vector = preferences.getString(vectorName, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(transformation)
            val parameters = GCMParameterSpec(tagBits, Base64.getDecoder().decode(vector))
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), parameters)
            val text = cipher.doFinal(Base64.getDecoder().decode(content)).toString(Charsets.UTF_8)
            savedConnectionText.read(text)
        } catch (unreadable: GeneralSecurityException) {
            null
        }
    }

    override fun save(savedConnection: SavedConnection) {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val content = cipher.doFinal(savedConnectionText.textOf(savedConnection).toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString(contentName, Base64.getEncoder().encodeToString(content))
            .putString(vectorName, Base64.getEncoder().encodeToString(cipher.iv))
            .apply()
    }

    override fun forget() {
        preferences.edit().clear().apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(keyStoreType).apply { load(null) }
        val existingKey = keyStore.getKey(keyAlias, null) as SecretKey?
        return existingKey ?: newSecretKey()
    }

    private fun newSecretKey(): SecretKey {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, keyStoreType)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(keyAlias, purposes)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(keyBits)
                .build(),
        )
        return keyGenerator.generateKey()
    }
}
