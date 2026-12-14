package com.atan.mclite.core.dashboard

import android.os.Build
import com.atan.mclite.BuildConfig
import com.atan.mclite.core.model.InstanceEntry
import com.atan.mclite.core.model.StatusField

class DashboardProvider {
    fun statusFields(selectedInstance: InstanceEntry?): List<StatusField> = listOf(
        StatusField(
            label = "App",
            value = "RUNNING (${BuildConfig.VERSION_NAME})",
            source = "BuildConfig/App runtime"
        ),
        StatusField(
            label = "Java Runtime",
            value = "NOT AVAILABLE (no runtime bundled/detected)",
            source = "Runtime probe: not implemented in M1"
        ),
        StatusField(
            label = "Minecraft Version",
            value = selectedInstance?.minecraftVersion ?: "NOT SELECTED",
            source = if (selectedInstance == null) "Instance config: none" else "Selected instance metadata"
        ),
        StatusField(
            label = "Selected Instance",
            value = selectedInstance?.name ?: "NONE",
            source = "Instance manager"
        ),
        StatusField(
            label = "Renderer",
            value = "NOT IMPLEMENTED",
            source = "Renderer manager (planned M4)"
        ),
        StatusField(
            label = "Memory",
            value = memorySnapshot(),
            source = "Android Runtime.getRuntime() (app heap)"
        ),
        StatusField(
            label = "Device ABI",
            value = Build.SUPPORTED_ABIS.firstOrNull() ?: "UNKNOWN",
            source = "Android Build.SUPPORTED_ABIS"
        )
    )

    fun memorySnapshot(): String {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        return "${usedMb}MB used / ${maxMb}MB max"
    }
}
