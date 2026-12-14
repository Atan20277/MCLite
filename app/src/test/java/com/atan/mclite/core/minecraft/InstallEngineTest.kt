package com.atan.mclite.core.minecraft

import com.atan.mclite.core.network.FakeHttpFetcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class InstallEngineTest {
    @get:Rule val temp = TemporaryFolder()

    private val platform = PlatformProfile("linux", "aarch64", "6.1")

    private val versionJson = """
    {
      "id":"1.21.11",
      "type":"release",
      "mainClass":"net.minecraft.client.main.Main",
      "javaVersion":{"major":21},
      "assets":"1.21",
      "downloads":{
        "client":{"url":"https://example/client.jar","sha1":${'"'}${HashUtil.sha1("client".toByteArray())}${'"'},"size":6},
        "assetIndex":{"id":"1.21","url":"https://example/index.json","sha1":${'"'}${HashUtil.sha1("index".toByteArray())}${'"'},"size":5}
      },
      "libraries":[
        {"name":"linux-lib","downloads":{"artifact":{"path":"org/x/linux.jar","url":"https://example/linux.jar","sha1":"${HashUtil.sha1("linux".toByteArray())}","size":5}}},
        {"name":"windows-only","rules":[{"action":"allow","os":{"name":"windows"}}],"downloads":{"artifact":{"path":"org/x/windows.jar","url":"https://example/windows.jar","sha1":"${HashUtil.sha1("windows".toByteArray())}","size":7}}},
        {"name":"osx-disallowed","rules":[{"action":"disallow","os":{"name":"osx"}}],"downloads":{"artifact":{"path":"org/x/osx.jar","url":"https://example/osx.jar","sha1":"${HashUtil.sha1("osx".toByteArray())}","size":3}}}
      ]
    }
    """.trimIndent()

    @Test
    fun metadataParser_readsLibrariesAndRules() {
        val meta = VersionMetadataParser().parse(versionJson)
        assertEquals("1.21.11", meta.id)
        assertEquals(21, meta.javaMajor)
        assertEquals(3, meta.libraries.size)
        assertFalse(meta.libraries[1].allowedFor(platform))
        assertTrue(meta.libraries[2].allowedFor(platform))
    }

    @Test
    fun planner_filtersLibrariesAndAddsAssets() {
        val meta = VersionMetadataParser().parse(versionJson)
        val tasks = InstallPlanner().planVersion(meta, platform)
        assertTrue(tasks.any { it.relativePath == "versions/1.21.11/1.21.11.jar" })
        assertTrue(tasks.any { it.relativePath == "libraries/org/x/linux.jar" })
        assertFalse(tasks.any { it.relativePath.contains("windows.jar") })

        val indexRef = AssetIndex("1.21", "https://example/index.json", HashUtil.sha1("index".toByteArray()), 5, emptyMap())
        val index = AssetIndexParser().parse(
            """{"objects":{"block":{"hash":"${HashUtil.sha1("asset".toByteArray())}","size":5}}}""",
            indexRef
        )
        val assetTasks = InstallPlanner().planAssets(index)
        assertEquals(2, assetTasks.size)
        assertTrue(assetTasks.any { it.relativePath.startsWith("assets/objects/") })
        assertTrue(assetTasks.any { it.relativePath == "assets/indexes/1.21.json" })
    }

    @Test
    fun executor_verifiesHashesSkipsVerifiedFilesAndReportsFailures() {
        val fetcher = FakeHttpFetcher()
        fetcher.responses["https://example/client.jar"] = "client".toByteArray()
        fetcher.responses["https://example/bad.jar"] = "wrong".toByteArray()
        val base = temp.newFolder("install")
        val good = DownloadTask("versions/good.jar", "https://example/client.jar", HashUtil.sha1("client".toByteArray()), 6)
        val bad = DownloadTask("versions/bad.jar", "https://example/bad.jar", HashUtil.sha1("expected".toByteArray()), 8)

        val first = InstallExecutor(fetcher).execute(listOf(good, bad), base)
        assertEquals(1, first.installed)
        assertEquals(1, first.failures.size)
        assertFalse(first.success)

        val second = InstallExecutor(fetcher).execute(listOf(good), base)
        assertEquals(0, second.installed)
        assertEquals(1, second.skippedVerified)
        assertTrue(second.success)
        assertTrue(File(base, "versions/good.jar").exists())
        assertFalse(File(base, "versions/bad.jar.part").exists())
    }
}
