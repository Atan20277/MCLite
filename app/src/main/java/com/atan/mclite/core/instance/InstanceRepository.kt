package com.atan.mclite.core.instance

import android.content.Context
import com.atan.mclite.core.model.InstanceConfig
import com.atan.mclite.core.model.InstanceStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class InstanceRepository(context: Context) {
    private val root = File(context.filesDir, "instances").apply { mkdirs() }
    private val file = File(root, "instances.json")

    fun load(): List<InstanceConfig> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                InstanceConfig(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "instance-$i"),
                    minecraftVersion = obj.optString("minecraftVersion", "unselected"),
                    modLoader = obj.optString("modLoader", "vanilla"),
                    javaRuntime = obj.optString("javaRuntime", "auto-detect"),
                    renderer = obj.optString("renderer", "auto"),
                    memoryMb = obj.optInt("memoryMb", 1024),
                    jvmArgs = obj.optString("jvmArgs", ""),
                    status = runCatching { InstanceStatus.valueOf(obj.optString("status", InstanceStatus.NOT_INSTALLED.name)) }
                        .getOrDefault(InstanceStatus.NOT_INSTALLED),
                    notes = obj.optString("notes", "")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(list: List<InstanceConfig>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("minecraftVersion", c.minecraftVersion)
                put("modLoader", c.modLoader)
                put("javaRuntime", c.javaRuntime)
                put("renderer", c.renderer)
                put("memoryMb", c.memoryMb)
                put("jvmArgs", c.jvmArgs)
                put("status", c.status.name)
                put("notes", c.notes)
            })
        }
        file.writeText(arr.toString())
    }

    fun create(name: String): InstanceConfig {
        val safeName = name.trim().ifBlank { "instance-${System.currentTimeMillis()}" }
        val instance = InstanceConfig(id = UUID.randomUUID().toString(), name = safeName)
        val list = load().toMutableList()
        list.add(instance)
        save(list)
        return instance
    }

    fun delete(id: String) {
        save(load().filterNot { it.id == id })
        File(root, id).deleteRecursively()
    }

    fun duplicate(id: String): InstanceConfig? {
        val source = load().firstOrNull { it.id == id } ?: return null
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name}-copy",
            notes = "Duplicated from ${source.name}. No files copied."
        )
        val list = load().toMutableList()
        list.add(copy)
        save(list)
        return copy
    }

    fun update(config: InstanceConfig) {
        val list = load().toMutableList()
        val index = list.indexOfFirst { it.id == config.id }
        if (index >= 0) list[index] = config else list.add(config)
        save(list)
    }

    fun instanceDir(id: String): File = File(root, id).apply { mkdirs() }
}
