package com.atan.mclite.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ContentManagerTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun list_findsOnlySupportedFilesAndTracksDisabledState() {
        val root = temp.newFolder("instances")
        val manager = ContentManager(root)
        val dir = manager.directory("i1", ContentType.MOD)
        File(dir, "a.jar").writeBytes("a".toByteArray())
        File(dir, "b.jar.disabled").writeBytes("bb".toByteArray())
        File(dir, "notes.txt").writeBytes("x".toByteArray())

        val entries = manager.list("i1", ContentType.MOD)
        assertEquals(2, entries.size)
        assertTrue(entries.first { it.key == "a.jar" }.enabled)
        assertFalse(entries.first { it.key == "b.jar" }.enabled)
    }

    @Test
    fun setEnabledAndDeleteUseRealFiles() {
        val root = temp.newFolder("instances")
        val manager = ContentManager(root)
        val dir = manager.directory("i1", ContentType.RESOURCE_PACK)
        File(dir, "pack.zip").writeBytes("p".toByteArray())

        assertTrue(manager.setEnabled("i1", ContentType.RESOURCE_PACK, "pack.zip", false))
        assertFalse(manager.list("i1", ContentType.RESOURCE_PACK).first().enabled)
        assertTrue(manager.setEnabled("i1", ContentType.RESOURCE_PACK, "pack.zip", true))
        assertTrue(manager.list("i1", ContentType.RESOURCE_PACK).first().enabled)
        assertTrue(manager.delete("i1", ContentType.RESOURCE_PACK, "pack.zip"))
        assertTrue(manager.list("i1", ContentType.RESOURCE_PACK).isEmpty())
    }
}
