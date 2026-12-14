package com.atan.mclite.core.launch

import com.atan.mclite.core.auth.AuthState
import com.atan.mclite.core.auth.AuthStatus
import com.atan.mclite.core.instance.InstanceConfig
import com.atan.mclite.core.instance.InstanceStatus
import com.atan.mclite.core.runtime.RuntimeInfo

enum class LaunchCheckState {
    PASS,
    FAIL
}

data class LaunchCheck(val name: String, val state: LaunchCheckState, val detail: String)

data class LaunchValidation(val canLaunch: Boolean, val checks: List<LaunchCheck>)

class LaunchValidator {
    fun validate(instance: InstanceConfig?, auth: AuthStatus, runtime: RuntimeInfo): LaunchValidation {
        val checks = listOf(
            LaunchCheck(
                "Instance selected",
                if (instance != null) LaunchCheckState.PASS else LaunchCheckState.FAIL,
                if (instance != null) "Selected: ${instance.name}" else "No instance selected."
            ),
            LaunchCheck(
                "Instance installed",
                if (instance?.status == InstanceStatus.READY) LaunchCheckState.PASS else LaunchCheckState.FAIL,
                "Installation status: ${instance?.status ?: InstanceStatus.NOT_INSTALLED}"
            ),
            LaunchCheck(
                "Authentication",
                if (auth.state == AuthState.AUTHENTICATED) LaunchCheckState.PASS else LaunchCheckState.FAIL,
                auth.detail
            ),
            LaunchCheck(
                "Java runtime",
                if (runtime.canRunMinecraftJava) LaunchCheckState.PASS else LaunchCheckState.FAIL,
                runtime.reason
            ),
            LaunchCheck(
                "Launch implementation",
                LaunchCheckState.FAIL,
                "Real Android Minecraft Java launch pipeline is NOT IMPLEMENTED in M2."
            )
        )
        return LaunchValidation(canLaunch = checks.all { it.state == LaunchCheckState.PASS }, checks = checks)
    }
}
