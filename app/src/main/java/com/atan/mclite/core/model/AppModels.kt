package com.atan.mclite.core.model

enum class AppSection(val key: String, val label: String) {
    HOME("home", "HOME"),
    INSTANCES("instances", "INSTANCES"),
    VERSIONS("versions", "VERSIONS"),
    RUNTIME("runtime", "RUNTIME"),
    GRAPHICS("graphics", "GRAPHICS"),
    LOADERS("loaders", "LOADERS"),
    MODS("mods", "MODS"),
    RESOURCEPACKS("resourcepacks", "RESOURCE PACKS"),
    SHADERPACKS("shaderpacks", "SHADER PACKS"),
    CONTROLS("controls", "CONTROLS"),
    EXTENSIONS("extensions", "EXTENSIONS"),
    DIAGNOSTICS("diagnostics", "DIAGNOSTICS"),
    SETTINGS("settings", "SETTINGS"),
    ABOUT("about", "ABOUT");

    companion object {
        fun fromKey(value: String): AppSection? =
            entries.firstOrNull { it.key == value.lowercase() }

        fun fromLabel(value: String): AppSection? =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) }
    }
}

enum class SectionStatus {
    READY,
    DEVELOPMENT,
    NOT_IMPLEMENTED
}

data class StatusField(
    val label: String,
    val value: String,
    val source: String
)

data class ConsoleLine(
    val prefix: String,
    val message: String
)

enum class InstanceStatus {
    NOT_INSTALLED,
    INCOMPLETE,
    READY
}

data class InstanceConfig(
    val id: String,
    val name: String,
    val minecraftVersion: String = "unselected",
    val modLoader: String = "vanilla",
    val javaRuntime: String = "auto-detect",
    val renderer: String = "auto",
    val memoryMb: Int = 1024,
    val jvmArgs: String = "",
    val status: InstanceStatus = InstanceStatus.NOT_INSTALLED,
    val notes: String = "Created locally. No Minecraft files installed."
)

enum class RendererMode(val key: String, val label: String) {
    AUTO("auto", "Auto (not selected)"),
    GL4ES("gl4es", "GL4ES"),
    MOBILE_GLUES("mobileglues", "MobileGlues"),
    ZINK("zink", "Zink"),
    VIRGL("virgl", "VirGL");

    companion object {
        fun fromKey(value: String?): RendererMode =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) } ?: AUTO
    }
}
