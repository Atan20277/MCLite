package com.atan.mclite.core.launch

import com.atan.mclite.core.auth.AuthState
import com.atan.mclite.core.auth.AuthStatus
import com.atan.mclite.core.instance.InstanceConfig
import com.atan.mclite.core.instance.InstanceStatus
import com.atan.mclite.core.runtime.RuntimeInfo
import com.atan.mclite.core.runtime.RuntimeSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchValidatorTest {
    @Test
    fun validation_neverPassesInM2() {
        val result = LaunchValidator().validate(
            instance = InstanceConfig(id = "1", name = "test", status = InstanceStatus.READY),
            auth = AuthStatus(AuthState.AUTHENTICATED, "account", "ok"),
            runtime = RuntimeInfo(RuntimeSource.PROVISIONED_JAVA, "21", "arm64-v8a", true, "ok")
        )
        assertFalse(result.canLaunch)
        assertTrue(result.checks.any { it.name == "Launch implementation" && it.state == LaunchCheckState.FAIL })
    }
}
