package com.sladamos.scanner

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class ApkDownload {

    private val userAgent = "HomeApp-updater"
    private val timeoutMillis = 30_000
    private val bufferSize = 64 * 1024
    private val ok = 200
    private val fullPercent = 100

    fun download(phoneRelease: PhoneRelease, target: File, progress: (Int) -> Unit): Boolean {
        val connection = URL(phoneRelease.apkUrl).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", userAgent)
            if (connection.responseCode != ok) {
                return false
            }
            val sha256 = copy(connection, target, progress)
            val matches = sha256 == phoneRelease.sha256
            if (!matches) {
                target.delete()
            }
            matches
        } catch (exception: IOException) {
            target.delete()
            false
        } finally {
            connection.disconnect()
        }
    }

    fun isAlreadyDownloaded(phoneRelease: PhoneRelease, apk: File): Boolean {
        if (!apk.isFile) {
            return false
        }
        val messageDigest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(bufferSize)
        apk.inputStream().use { input ->
            var read = input.read(buffer)
            while (read >= 0) {
                messageDigest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return hexOf(messageDigest) == phoneRelease.sha256
    }

    private fun hexOf(messageDigest: MessageDigest): String {
        return messageDigest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun copy(connection: HttpURLConnection, target: File, progress: (Int) -> Unit): String {
        val messageDigest = MessageDigest.getInstance("SHA-256")
        val totalBytes = connection.contentLengthLong
        var copiedBytes = 0L
        val buffer = ByteArray(bufferSize)
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                var read = input.read(buffer)
                while (read >= 0) {
                    output.write(buffer, 0, read)
                    messageDigest.update(buffer, 0, read)
                    copiedBytes += read
                    if (totalBytes > 0) {
                        progress((copiedBytes * fullPercent / totalBytes).toInt())
                    }
                    read = input.read(buffer)
                }
            }
        }
        return hexOf(messageDigest)
    }
}
