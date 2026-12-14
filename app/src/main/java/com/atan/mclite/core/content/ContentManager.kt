package com.atan.mclite.core.content

import java.io.File

enum class ContentType(val key: String, val folder: String, val extensions: List<String>) {
    MOD("mods", "mods", listOf(".jar", ".zip")),
    RESOURCE_PACK("resourcepacks", "resourcepacks", listOf(".zip")),
    SHADER_PACK("shaderpacks", "shaderpacks", listOf(".zip"));

    companion object {
        fun fromKey(value: String?): ContentType? =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) }
    }
}

data class ContentEntry(
    val key: String,
    val displayName: String,
    val sizeBytes: Long,
    val enabled: Boolean
)

class ContentManager(private val instanceRoot: File) {
    fun directory(instanceId: String, type: ContentType): File =
        File(File(instanceRoot, instanceId), type.folder).apply { mkdirs() }

    fun list(instanceId: String, type: ContentType): List<ContentEntry> {
        val dir = directory(instanceId, type)
        return (dir.listFiles() ?: emptyArray())
            .filter { it.isFile }
            .mapNotNull { file ->
                val disabled = file.name.endsWith(DISABLED_SUFFIX)
                val rawName = if (disabled) file.name.removeSuffix(DISABLED_SUFFIX) else file.name
                if (type.extensions.none { rawName.endsWith(it, ignoreCase = true) }) return@mapNotNull null
                ContentEntry(
                    key = rawName,
                    displayName = rawName,
                    sizeBytes = file.length(),
                    enabled = !disabled
                )
            }
            .sortedBy { it.displayName.lowercase() }
    }

    fun setEnabled(instanceId: String, type: ContentType, key: String, enabled: Boolean): Boolean {
        val dir = directory(instanceId, type)
        val active = File(dir, key)
        val disabledFile = File(dir, key + DISABLED_SUFFIX)
        return when {
            enabled && disabledFile.exists() -> disabledFile.renameTo(active)
            !enabled && active.exists() -> active.renameTo(disabledFile)
            enabled && active.exists() -> true
            !enabled && disabledFile.exists() -> true
            else -> false
        }
    }

    fun delete(instanceId: String, type: ContentType, key: String): Boolean {
        val dir = directory(instanceId, type)
        return File(dir, key).takeIf { it.exists() }?.delete()
            ?: File(dir, key + DISABLED_SUFFIX).takeIf { it.exists() }?.delete()
            ?: false
    }

    companion object {
        private const val DISABLED_SUFFIX = ".disabled"
    }
}
