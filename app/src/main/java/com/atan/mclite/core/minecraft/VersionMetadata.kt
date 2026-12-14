package com.atan.mclite.core.minecraft

import org.json.JSONObject

data class ArtifactRef(
    val path: String,
    val url: String,
    val sha1: String,
    val size: Long
)

data class OsRule(val name: String?, val arch: String?, val version: String?) {
    fun matches(platform: PlatformProfile): Boolean {
        val archPattern = arch
        val versionPattern = version
        val nameOk = name.isNullOrBlank() || name.equals(platform.osName, ignoreCase = true)
        val archOk = archPattern.isNullOrBlank() ||
            runCatching { Regex(archPattern).containsMatchIn(platform.arch) }.getOrDefault(false)
        val versionOk = versionPattern.isNullOrBlank() ||
            runCatching { Regex(versionPattern).containsMatchIn(platform.osVersion) }.getOrDefault(false)
        return nameOk && archOk && versionOk
    }
}

data class LibraryRule(val action: String, val os: OsRule?)

data class Library(val name: String, val artifact: ArtifactRef?, val rules: List<LibraryRule>) {
    fun allowedFor(platform: PlatformProfile): Boolean {
        if (rules.isEmpty()) return true
        // With explicit allow rules, unmatched platforms are disallowed.
        // With only disallow rules, unmatched platforms are allowed.
        var allowed = rules.none { it.action.equals("allow", ignoreCase = true) }
        rules.forEach { rule ->
            if (rule.os == null || rule.os.matches(platform)) {
                allowed = rule.action.equals("allow", ignoreCase = true)
            }
        }
        return allowed
    }
}

data class AssetObject(val hash: String, val size: Long)

data class AssetIndex(
    val id: String,
    val url: String,
    val sha1: String,
    val size: Long,
    val objects: Map<String, AssetObject>
)

data class VersionMetadata(
    val id: String,
    val type: String,
    val mainClass: String,
    val javaMajor: Int,
    val assets: String,
    val assetIndex: AssetIndex?,
    val client: ArtifactRef?,
    val libraries: List<Library>
)

class VersionMetadataParser {
    fun parse(raw: String): VersionMetadata {
        val obj = JSONObject(raw)
        val downloads = obj.optJSONObject("downloads")
        val clientObj = downloads?.optJSONObject("client")
        val client = clientObj?.let {
            ArtifactRef(
                path = it.optString("path", "${obj.getString("id")}.jar"),
                url = it.getString("url"),
                sha1 = it.optString("sha1", ""),
                size = it.optLong("size", 0L)
            )
        }
        val assetIndexObj = downloads?.optJSONObject("assetIndex")
        val assetIndex = assetIndexObj?.let {
            AssetIndex(
                id = it.optString("id", obj.optString("assets", "legacy")),
                url = it.getString("url"),
                sha1 = it.optString("sha1", ""),
                size = it.optLong("size", 0L),
                objects = emptyMap()
            )
        }
        val libraries = mutableListOf<Library>()
        val librariesArray = obj.optJSONArray("libraries")
        if (librariesArray != null) {
            for (i in 0 until librariesArray.length()) {
                val lib = librariesArray.getJSONObject(i)
                val artifactObj = lib.optJSONObject("downloads")?.optJSONObject("artifact")
                val artifact = artifactObj?.let {
                    ArtifactRef(
                        path = it.getString("path"),
                        url = it.getString("url"),
                        sha1 = it.optString("sha1", ""),
                        size = it.optLong("size", 0L)
                    )
                }
                val rules = mutableListOf<LibraryRule>()
                val rulesArray = lib.optJSONArray("rules")
                if (rulesArray != null) {
                    for (j in 0 until rulesArray.length()) {
                        val rule = rulesArray.getJSONObject(j)
                        val ruleOs = rule.optJSONObject("os")
                        rules += LibraryRule(
                            action = rule.optString("action", "allow"),
                            os = ruleOs?.let {
                                OsRule(
                                    name = it.optString("name", "").ifBlank { null },
                                    arch = it.optString("arch", "").ifBlank { null },
                                    version = it.optString("version", "").ifBlank { null }
                                )
                            }
                        )
                    }
                }
                libraries += Library(lib.optString("name", "unknown"), artifact, rules)
            }
        }
        return VersionMetadata(
            id = obj.getString("id"),
            type = obj.optString("type", "release"),
            mainClass = obj.optString("mainClass", ""),
            javaMajor = obj.optJSONObject("javaVersion")?.optInt("major", 8) ?: 8,
            assets = obj.optString("assets", "legacy"),
            assetIndex = assetIndex,
            client = client,
            libraries = libraries
        )
    }
}

class AssetIndexParser {
    // The reference from version metadata supplies id/url/sha1/size; the downloaded
    // index itself contains the objects map.
    fun parse(raw: String, ref: AssetIndex? = null): AssetIndex {
        val obj = JSONObject(raw)
        val objectsObj = obj.optJSONObject("objects")
        val objects = mutableMapOf<String, AssetObject>()
        if (objectsObj != null) {
            val keys = objectsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = objectsObj.getJSONObject(key)
                objects[key] = AssetObject(value.getString("hash"), value.optLong("size", 0L))
            }
        }
        return AssetIndex(
            id = ref?.id ?: obj.optString("id", "legacy"),
            url = ref?.url ?: obj.optString("url", ""),
            sha1 = ref?.sha1 ?: obj.optString("sha1", ""),
            size = ref?.size ?: obj.optLong("size", 0L),
            objects = objects
        )
    }
}
