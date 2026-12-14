package com.atan.mclite.core.minecraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinecraftManifestTest {
    private val sample = """
        {
          "latest": {"release":"1.21.11","snapshot":"26w01a"},
          "versions": [
            {"id":"1.21.11","type":"release","url":"https://example/1.21.11.json","time":"2026-01-01T00:00:00+00:00","releaseTime":"2026-01-01T00:00:00+00:00","sha1":"abc","complianceLevel":1},
            {"id":"26w01a","type":"snapshot","url":"https://example/26w01a.json","time":"2026-01-02T00:00:00+00:00","releaseTime":"2026-01-02T00:00:00+00:00"}
          ]
        }
    """.trimIndent()

    @Test
    fun parseManifest_readsVersionsAndOptionalFields() {
        val manifest = MinecraftManifestParser().parse(sample)
        assertEquals("1.21.11", manifest.latestRelease)
        assertEquals(2, manifest.versions.size)
        assertEquals("abc", manifest.versions.first().sha1)
        assertEquals(0, manifest.versions.last().complianceLevel)
    }

    @Test
    fun hashUtil_verifiesSha1() {
        val bytes = "abc".toByteArray()
        val hash = HashUtil.sha1(bytes)
        assertTrue(HashUtil.verifySha1(bytes, hash))
        assertFalse(HashUtil.verifySha1(bytes, "deadbeef"))
    }
}
