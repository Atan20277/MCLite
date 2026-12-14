package com.atan.mclite.core.model

enum class AppSection(val key: String, val label: String) {
    HOME("home", "HOME"),
    INSTANCES("instances", "INSTANCES"),
    GRAPHICS("graphics", "GRAPHICS"),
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

data class InstanceEntry(
    val name: String,
    val minecraftVersion: String,
    val source: String,
    val isPreview: Boolean = false
)

data class ConsoleLine(
    val prefix: String,
    val message: String
)
