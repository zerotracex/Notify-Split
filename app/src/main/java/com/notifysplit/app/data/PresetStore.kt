package com.notifysplit.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class PresetStore(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "presets").apply { mkdirs() }

    private val file: File
        get() = File(dir, "presets.json")

    fun list(): List<SettingsPreset> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            val items = mutableListOf<SettingsPreset>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val settingsObj = o.optJSONObject("settings") ?: JSONObject()
                items.add(
                    SettingsPreset(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        name = o.optString("name", "Preset"),
                        settings = settingsFromJson(settingsObj),
                        createdAt = o.optLong("createdAt", 0L),
                        updatedAt = o.optLong("updatedAt", 0L)
                    )
                )
            }
            items.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(name: String, settings: AppSettings, existingId: String? = null): SettingsPreset {
        val items = list().toMutableList()
        val now = System.currentTimeMillis()
        val preset = if (existingId != null) {
            val existing = items.firstOrNull { it.id == existingId }
            val updated = SettingsPreset(
                id = existingId,
                name = name.ifBlank { "Preset" },
                settings = settings,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            val idx = items.indexOfFirst { it.id == existingId }
            if (idx >= 0) items[idx] = updated else items.add(0, updated)
            updated
        } else {
            val created = SettingsPreset(
                id = UUID.randomUUID().toString(),
                name = name.ifBlank { "Preset" },
                settings = settings,
                createdAt = now,
                updatedAt = now
            )
            items.add(0, created)
            created
        }
        persist(items)
        return preset
    }

    fun delete(id: String) {
        persist(list().filterNot { it.id == id })
    }

    private fun persist(items: List<SettingsPreset>) {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
                put("settings", settingsToJson(p.settings))
            })
        }
        file.writeText(arr.toString())
    }

    companion object {
        fun settingsToJson(settings: AppSettings): JSONObject {
            return JSONObject().apply {
                put("splitMode", settings.splitMode.name)
                put("customSeparator", settings.customSeparator)
                put("charLimit", settings.charLimit)
                put("wordCount", settings.wordCount)
                put("deliveryMode", settings.deliveryMode.name)
                put("intervalValue", settings.intervalValue)
                put("intervalUnit", settings.intervalUnit.name)
                put("titleTemplate", settings.titleTemplate)
                put("bodyPrefix", settings.bodyPrefix)
                put("bodySuffix", settings.bodySuffix)
                put("darkMode", settings.darkMode.name)
                put("collapseWhitespace", settings.collapseWhitespace)
                put("removeEmptyLines", settings.removeEmptyLines)
                put("joinLines", settings.joinLines)
                put("joinSeparator", settings.joinSeparator)
                put("trimChunkEdges", settings.trimChunkEdges)
                put("removeBulletMarkers", settings.removeBulletMarkers)
                put("showCompletionNotification", settings.showCompletionNotification)
                put("dripStartMode", settings.dripStartMode.name)
                put("dripStartDelayValue", settings.dripStartDelayValue)
                put("dripStartDelayUnit", settings.dripStartDelayUnit.name)
                put("dripStartHour", settings.dripStartHour)
                put("dripStartMinute", settings.dripStartMinute)
            }
        }

        fun settingsFromJson(o: JSONObject): AppSettings {
            return AppSettings(
                splitMode = SplitMode.fromName(o.optString("splitMode")),
                customSeparator = o.optString("customSeparator", "---"),
                charLimit = o.optInt("charLimit", 200),
                wordCount = o.optInt("wordCount", 50),
                deliveryMode = DeliveryMode.fromName(o.optString("deliveryMode")),
                intervalValue = o.optInt("intervalValue", 30),
                intervalUnit = IntervalUnit.fromName(o.optString("intervalUnit")),
                titleTemplate = o.optString("titleTemplate", "Part {n}/{total}"),
                bodyPrefix = o.optString("bodyPrefix", ""),
                bodySuffix = o.optString("bodySuffix", ""),
                darkMode = DarkModeSetting.fromName(o.optString("darkMode")),
                collapseWhitespace = o.optBoolean("collapseWhitespace", false),
                removeEmptyLines = o.optBoolean("removeEmptyLines", false),
                joinLines = o.optBoolean("joinLines", false),
                joinSeparator = if (o.has("joinSeparator")) o.optString("joinSeparator", " ") else " ",
                trimChunkEdges = o.optBoolean("trimChunkEdges", true),
                removeBulletMarkers = o.optBoolean("removeBulletMarkers", false),
                showCompletionNotification = o.optBoolean("showCompletionNotification", false),
                dripStartMode = DripStartMode.fromName(o.optString("dripStartMode")),
                dripStartDelayValue = o.optInt("dripStartDelayValue", 5),
                dripStartDelayUnit = IntervalUnit.fromName(o.optString("dripStartDelayUnit")),
                dripStartHour = o.optInt("dripStartHour", 9),
                dripStartMinute = o.optInt("dripStartMinute", 0)
            )
        }
    }
}
