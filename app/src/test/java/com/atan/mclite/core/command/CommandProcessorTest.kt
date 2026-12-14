package com.atan.mclite.core.command

import com.atan.mclite.core.model.AppSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandProcessorTest {
    private val processor = CommandProcessor(appVersion = "0.2.0-m1", appId = "com.atan.mclite")

    @Test
    fun help_returnsCommandList() {
        val result = processor.execute("help", emptyList())
        assertTrue(result.ok)
        assertTrue(result.lines.any { it.contains("open <section>") })
    }

    @Test
    fun open_validSection_returnsAction() {
        val result = processor.execute("open settings", emptyList())
        assertTrue(result.ok)
        assertEquals(CommandActionType.OPEN_SECTION, result.action.type)
        assertEquals(AppSection.SETTINGS, result.action.section)
    }

    @Test
    fun open_invalidSection_returnsError() {
        val result = processor.execute("open nope", emptyList())
        assertFalse(result.ok)
        assertTrue(result.lines.first().contains("Usage: open <section>"))
    }

    @Test
    fun select_knownInstance_isCaseInsensitive() {
        val result = processor.execute("select fabric-1.21.11", listOf("Fabric-1.21.11"))
        assertTrue(result.ok)
        assertEquals(CommandActionType.SELECT_INSTANCE, result.action.type)
        assertEquals("Fabric-1.21.11", result.action.target)
    }

    @Test
    fun launch_isBlocked() {
        val result = processor.execute("launch", emptyList())
        assertFalse(result.ok)
        assertTrue(result.lines.first().contains("NOT IMPLEMENTED"))
    }

    @Test
    fun unknownCommand_returnsError() {
        val result = processor.execute("whatever", emptyList())
        assertFalse(result.ok)
        assertTrue(result.lines.first().contains("Unknown command"))
    }
}
