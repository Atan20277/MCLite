package com.atan.mclite.core.minecraft

import com.atan.mclite.core.network.HttpFetcher
import java.io.File

data class InstallFailure(val task: DownloadTask, val reason: String)

data class InstallReport(
    val installed: Int,
    val skippedVerified: Int,
    val failures: List<InstallFailure>
) {
    val success: Boolean get() = failures.isEmpty()
}

class InstallExecutor(private val fetcher: HttpFetcher) {
    fun execute(
        tasks: List<DownloadTask>,
        baseDir: File,
        onProgress: (DownloadTask, Long, Long) -> Unit = { _, _, _ -> Unit },
        isCancelled: () -> Boolean = { false }
    ): InstallReport {
        var installed = 0
        var skipped = 0
        val failures = mutableListOf<InstallFailure>()
        for (task in tasks) {
            if (isCancelled()) {
                failures += InstallFailure(task, "Cancelled")
                continue
            }
            val target = File(baseDir, task.relativePath)
            if (target.exists() && HashUtil.verifySha1(target, task.sha1)) {
                skipped++
                continue
            }
            target.parentFile?.mkdirs()
            val part = File(target.absolutePath + ".part")
            try {
                fetcher.downloadToFile(task.url, part) { bytes, total -> onProgress(task, bytes, total) }
                if (!HashUtil.verifySha1(part, task.sha1)) {
                    throw IllegalStateException("SHA-1 mismatch for ${task.relativePath}")
                }
                if (target.exists() && !target.delete()) {
                    throw IllegalStateException("Cannot replace existing file: ${task.relativePath}")
                }
                if (!part.renameTo(target)) {
                    throw IllegalStateException("Cannot finalize file: ${task.relativePath}")
                }
                installed++
            } catch (e: Exception) {
                part.delete()
                failures += InstallFailure(task, e.message ?: e::class.java.simpleName)
            }
        }
        return InstallReport(installed, skipped, failures)
    }
}
