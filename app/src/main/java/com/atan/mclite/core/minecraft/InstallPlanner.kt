package com.atan.mclite.core.minecraft

data class PlatformProfile(val osName: String, val arch: String, val osVersion: String)

data class DownloadTask(val relativePath: String, val url: String, val sha1: String, val size: Long)

class InstallPlanner {
    fun planVersion(meta: VersionMetadata, platform: PlatformProfile): List<DownloadTask> {
        val tasks = mutableListOf<DownloadTask>()
        meta.client?.let { tasks += task("versions/${meta.id}/${meta.id}.jar", it) }
        meta.libraries.filter { it.allowedFor(platform) }.forEach { lib ->
            lib.artifact?.let { tasks += task("libraries/${it.path}", it) }
        }
        return tasks.distinctBy { it.relativePath }
    }

    fun planAssets(index: AssetIndex): List<DownloadTask> {
        val tasks = index.objects.values.map { asset ->
            DownloadTask(
                relativePath = "assets/objects/${asset.hash.take(2)}/${asset.hash}",
                url = "https://objects.minecraft.net/${asset.hash.take(2)}/${asset.hash}",
                sha1 = asset.hash,
                size = asset.size
            )
        }.toMutableList()
        index.url.takeIf { it.isNotBlank() }?.let {
            tasks += DownloadTask(
                relativePath = "assets/indexes/${index.id}.json",
                url = it,
                sha1 = index.sha1,
                size = index.size
            )
        }
        return tasks.distinctBy { it.relativePath }
    }

    private fun task(path: String, ref: ArtifactRef) =
        DownloadTask(path, ref.url, ref.sha1, ref.size)
}
