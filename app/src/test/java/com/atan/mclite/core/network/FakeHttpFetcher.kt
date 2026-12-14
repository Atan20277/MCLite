package com.atan.mclite.core.network

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class FakeHttpFetcher : HttpFetcher {
    val responses = mutableMapOf<String, ByteArray>()
    val requested = mutableListOf<String>()

    override fun fetchBytes(url: String): ByteArray {
        requested += url
        return responses[url] ?: throw IOException("No fake response for $url")
    }

    override fun downloadToFile(url: String, target: File, onProgress: (Long, Long) -> Unit): File {
        val bytes = fetchBytes(url)
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { it.write(bytes) }
        onProgress(bytes.size.toLong(), bytes.size.toLong())
        return target
    }
}
