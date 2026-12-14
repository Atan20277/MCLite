package com.atan.mclite.core.command

import com.atan.mclite.core.model.AppSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandProcessorTest {
    private val processor = CommandProcessor(appVersion = "0.2.1-m1.1", appId = "com.atan.mclite")

    @Test
    fun help_returnsCommandList() {
        val result = processor.execute("help", emptyList())
        assertEquals(CommandStatus.SUCCESS, result.status)
        assertTrue(result.isSuccess)
        assertTrue(result.lines.any { it.contains("open <section>") })
    }

    @Test
    fun version_returnsVersion() {
        val result = processor.execute("version", emptyList())
        assertEquals(CommandStatus.SUCCESS, result.status)
        assertTrue(result.lines.first().contains("0.2.1-m1.1"))
    }

    @Test
    fun open_validSection_returnsAction() {
        val result = processor.execute("open settings", emptyList())
        assertEquals(CommandStatus.SUCCESS, result.status)
        assertEquals(CommandActionType.OPEN_SECTION, result.action.type)
        assertEquals(AppSection.SETTINGS, result.action.section)
    }

    @Test
    fun open_invalidSection_returnsError() {
        val result = processor.execute("open nope", emptyList())
        assertEquals(CommandStatus.ERROR, result.status)
        assertFalse(result.isSuccess)
        assertTrue(result.lines.first().contains("Usage: open <section>"))
    }

    @Test
    fun select_knownInstance_isCaseInsensitive() {
        val result = processor.execute("select fabric-1.21.11", listOf("Fabric-1.21.11"))
        assertEquals(CommandStatus.SUCCESS, result.status)
        assertEquals(CommandActionType.SELECT_INSTANCE, result.action.type)
        assertEquals("Fabric-1.21.11", result.action.target)
    }

    @Test
    fun select_missingInstance_returnsError() {
        val result = processor.execute("select vanilla", emptyList())
        assertEquals(CommandStatus.ERROR, result.status)
        assertTrue(result.lines.any { it.contains("No instances available") })
    }

    @Test
    fun launch_isBlockedNotSuccess() {
        val result = processor.execute("launch", emptyList())
        assertEquals(CommandStatus.BLOCKED, result.status)
        assertFalse(result.isSuccess)
        assertTrue(result.lines.first().contains("BLOCKED/NOT IMPLEMENTED"))
    }

    @Test
    fun install_withVersion_returnsInstallAction() {
        val result = processor.execute("install 1.21.11", emptyList())
        assertEquals(CommandStatus.SUCCESS, result.status)
        assertEquals(CommandActionType.INSTALL_VERSION, result.action.type)
        assertEquals("1.21.11", result.action.target)
        assertTrue(result.lines.any { it.contains("SHA-1 verification") })
    }

    @Test
    fun install_withoutVersion_returnsError() {
        val result = processor.execute("install", emptyList())
        assertEquals(CommandStatus.ERROR, result.status)
        assertTrue(result.lines.first().contains("Usage"))
    }

    @Test
    fun content_enable_returnsManageAction() {
        val result = processor.execute("content mods enable fabric.jar", emptyList())
        assertEquals(CommandStatus.SUCCESS, result.status)
        assertEquals(CommandActionType.MANAGE_CONTENT, result.action.type)
        assertEquals("mods|enable|fabric.jar", result.action.target)
    }

    @Test
    fun content_invalidType_returnsError() {
        val result = processor.execute("content unknown list", emptyList())
        assertEquals(CommandStatus.ERROR, result.status)
        assertTrue(result.lines.first().contains("Usage"))
    }

    @Test
    fun unknownCommand_returnsError() {
        val result = processor.execute("whatever", emptyList())
        assertEquals(CommandStatus.ERROR, result.status)
        assertTrue(result.lines.first().contains("Unknown command"))
    }

    @Test
    fun suggestions_forOpen_includeSections() {
        val suggestions = processor.suggestions("open se", emptyList())
        assertTrue(suggestions.contains("open settings"))
    }
}
