package com.atan.mclite.core.instance

import com.atan.mclite.core.model.InstanceConfig
import com.atan.mclite.core.model.InstanceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class InstanceRepositoryModelTest {
    @Test
    fun instanceConfig_defaultsAreSafe() {
        val config = InstanceConfig(id = "id", name = "test")
        assertEquals("vanilla", config.modLoader)
        assertEquals(InstanceStatus.NOT_INSTALLED, config.status)
        assertEquals("auto", config.renderer)
    }

    @Test
    fun duplicateModel_changesIdAndName() {
        val original = InstanceConfig(id = "id", name = "test", minecraftVersion = "1.21.11")
        val copy = original.copy(id = "id2", name = "test-copy", notes = "copy")
        assertNotEquals(original.id, copy.id)
        assertEquals("1.21.11", copy.minecraftVersion)
    }
}
