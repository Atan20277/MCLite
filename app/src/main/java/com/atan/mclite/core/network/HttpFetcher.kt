package com.atan.mclite.core.network

import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

interface HttpFetcher {
    fun fetchBytes(url: String): ByteArray
    fun downloadToFile(url: String, target: File, onProgress: (bytes: Long, total: Long) -> Unit = { _, _ -> Unit }): File
}

class UrlConnectionFetcher : HttpFetcher {
    override fun fetchBytes(url: String): ByteArray {
        val connection = open(url)
        return try {
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    override fun downloadToFile(url: String, target: File, onProgress: (Long, Long) -> Unit): File {
        val connection = open(url)
        val total = connection.contentLengthLong
        target.parentFile?.mkdirs()
        val buffer = ByteArray(16 * 1024)
        var copied = 0L
        try {
            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(target).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        onProgress(copied, total)
                    }
                }
            }
        } catch (e: IOException) {
            target.delete()
            throw e
        } finally {
            connection.disconnect()
        }
        return target
    }

    private fun open(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "MCLite/0.3 (+https://github.com/Atan20277/MCLite)")
        val code = connection.responseCode
        if (code !in 200..299) {
            connection.disconnect()
            throw IOException("HTTP $code while fetching $url")
        }
        return connection
    }
}
