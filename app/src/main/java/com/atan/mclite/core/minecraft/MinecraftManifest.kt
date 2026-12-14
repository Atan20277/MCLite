package com.atan.mclite.core.minecraft

import org.json.JSONObject

data class VersionSummary(
    val id: String,
    val type: String,
    val url: String,
    val time: String,
    val releaseTime: String,
    val sha1: String,
    val complianceLevel: Int
)

data class VersionManifest(
    val latestRelease: String,
    val latestSnapshot: String,
    val versions: List<VersionSummary>
)

class MinecraftManifestParser {
    fun parse(raw: String): VersionManifest {
        val obj = JSONObject(raw)
        val latest = obj.getJSONObject("latest")
        val arr = obj.getJSONArray("versions")
        val versions = (0 until arr.length()).map { i ->
            val v = arr.getJSONObject(i)
            VersionSummary(
                id = v.getString("id"),
                type = v.getString("type"),
                url = v.getString("url"),
                time = v.getString("time"),
                releaseTime = v.getString("releaseTime"),
                sha1 = v.optString("sha1", ""),
                complianceLevel = v.optInt("complianceLevel", 0)
            )
        }
        return VersionManifest(
            latestRelease = latest.getString("release"),
            latestSnapshot = latest.getString("snapshot"),
            versions = versions
        )
    }
}

object HashUtil {
    fun sha1(bytes: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-1").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifySha1(bytes: ByteArray, expected: String): Boolean {
        if (expected.isBlank()) return false
        return sha1(bytes).equals(expected.trim(), ignoreCase = true)
    }
}
