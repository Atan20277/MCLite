package com.atan.mclite.core.runtime

import com.atan.mclite.core.model.StatusField

enum class RuntimeSource {
    ANDROID_ART,
    PROVISIONED_JAVA,
    NONE
}

data class RuntimeInfo(
    val source: RuntimeSource,
    val version: String,
    val abi: String,
    val canRunMinecraftJava: Boolean,
    val reason: String
)

class RuntimeManager(private val supportedAbis: List<String>, private val runtimeDirExists: Boolean) {
    fun detect(): RuntimeInfo {
        val primaryAbi = supportedAbis.firstOrNull().orEmpty()
        // Android ART is the app VM; it is not a drop-in desktop JVM/Minecraft Java runtime.
        return if (runtimeDirExists) {
            RuntimeInfo(
                source = RuntimeSource.PROVISIONED_JAVA,
                version = "UNVERIFIED",
                abi = primaryAbi,
                canRunMinecraftJava = false,
                reason = "Runtime directory exists but no verified Android-compatible Java runtime is bundled in M2."
            )
        } else {
            RuntimeInfo(
                source = RuntimeSource.ANDROID_ART,
                version = System.getProperty("java.version") ?: "UNKNOWN",
                abi = primaryAbi,
                canRunMinecraftJava = false,
                reason = "Android ART/app VM detected. Not a verified Minecraft Java runtime."
            )
        }
    }

    fun statusFields(info: RuntimeInfo): List<StatusField> = listOf(
        StatusField("Runtime source", info.source.name, "RuntimeManager.detect()"),
        StatusField("Reported version", info.version, "Android system properties / local runtime metadata"),
        StatusField("ABI", info.abi, "Build.SUPPORTED_ABIS"),
        StatusField("Can run Minecraft Java", info.canRunMinecraftJava.toString(), "Compatibility validation"),
        StatusField("Reason", info.reason, "RuntimeManager.detect()")
    )
}
