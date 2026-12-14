package com.atan.mclite.core.minecraft

import com.atan.mclite.core.network.HttpFetcher
import java.io.File
import java.io.IOException

class MinecraftInstallService(
    private val fetcher: HttpFetcher,
    private val instanceRoot: File,
    private val manifestCacheFile: File
) {
    fun fetchManifest(): VersionManifest {
        val bytes = fetcher.fetchBytes(MANIFEST_URL)
        val parsed = MinecraftManifestParser().parse(String(bytes, Charsets.UTF_8))
        manifestCacheFile.parentFile?.mkdirs()
        manifestCacheFile.writeBytes(bytes)
        return parsed
    }

    fun cachedManifest(): VersionManifest? {
        if (!manifestCacheFile.exists()) return null
        return runCatching {
            MinecraftManifestParser().parse(manifestCacheFile.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    fun fetchVersionMetadata(version: VersionSummary): VersionMetadata {
        val bytes = fetcher.fetchBytes(version.url)
        if (version.sha1.isNotBlank() && !HashUtil.verifySha1(bytes, version.sha1)) {
            throw IOException("Version metadata SHA-1 mismatch for ${version.id}")
        }
        return VersionMetadataParser().parse(String(bytes, Charsets.UTF_8))
    }

    fun fetchAssetIndex(meta: VersionMetadata): AssetIndex {
        val indexRef = meta.assetIndex ?: throw IOException("No asset index declared for ${meta.id}")
        val bytes = fetcher.fetchBytes(indexRef.url)
        if (indexRef.sha1.isNotBlank() && !HashUtil.verifySha1(bytes, indexRef.sha1)) {
            throw IOException("Asset index SHA-1 mismatch for ${meta.id}")
        }
        return AssetIndexParser().parse(String(bytes, Charsets.UTF_8), indexRef)
    }

    fun install(
        meta: VersionMetadata,
        platform: PlatformProfile,
        includeAssets: Boolean = true,
        onProgress: (DownloadTask, Long, Long) -> Unit = { _, _, _ -> Unit },
        isCancelled: () -> Boolean = { false }
    ): InstallReport {
        val target = File(instanceRoot, "minecraft")
        target.mkdirs()
        val tasks = InstallPlanner().planVersion(meta, platform).toMutableList()
        if (includeAssets) {
            tasks += InstallPlanner().planAssets(fetchAssetIndex(meta))
        }
        return InstallExecutor(fetcher).execute(tasks, target, onProgress, isCancelled)
    }

    companion object {
        const val MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    }
}
