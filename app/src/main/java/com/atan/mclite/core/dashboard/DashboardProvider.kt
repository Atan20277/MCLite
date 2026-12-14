package com.atan.mclite.core.dashboard

import android.os.Build
import com.atan.mclite.BuildConfig
import com.atan.mclite.core.model.InstanceConfig
import com.atan.mclite.core.model.StatusField

class DashboardProvider {
    fun statusFields(selectedInstance: InstanceConfig?): List<StatusField> = listOf(
        StatusField(
            label = "App",
            value = "RUNNING (${BuildConfig.VERSION_NAME})",
            source = "BuildConfig/App runtime"
        ),
        StatusField(
            label = "Java Runtime",
            value = "NOT AVAILABLE (no runtime bundled/detected)",
            source = "Runtime probe: not implemented in M1.x"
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
            label = "App Heap",
            value = heapSnapshot(),
            source = "Android Runtime.getRuntime() (app heap, sampled on refresh/event)"
        ),
        StatusField(
            label = "CPU Usage",
            value = "NOT AVAILABLE (no reliable app CPU% method enabled in M1.1)",
            source = "Not measured; would require sampled proc/stat delta to be trustworthy"
        ),
        StatusField(
            label = "Device ABI",
            value = Build.SUPPORTED_ABIS.firstOrNull() ?: "UNKNOWN",
            source = "Android Build.SUPPORTED_ABIS"
        )
    )

    fun heapSnapshot(): String {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        return "${usedMb}MB used / ${maxMb}MB max"
    }
}
