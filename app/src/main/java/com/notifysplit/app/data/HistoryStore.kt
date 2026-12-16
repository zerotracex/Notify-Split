package com.notifysplit.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class HistoryStore(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "history").apply { mkdirs() }

    private val file: File
        get() = File(dir, "send_log.json")

    fun list(limit: Int = 200): List<SendLogEntry> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            val items = mutableListOf<SendLogEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(
                    SendLogEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        timestamp = o.optLong("timestamp", 0L),
                        title = o.optString("title", ""),
                        body = o.optString("body", ""),
                        index = o.optInt("index", 0),
                        total = o.optInt("total", 0),
                        mode = o.optString("mode", "")
                    )
                )
            }
            items.sortedByDescending { it.timestamp }.take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun append(entry: SendLogEntry, maxItems: Int = 200) {
        val current = list(limit = maxItems + 50).toMutableList()
        current.add(0, entry)
        val trimmed = current.sortedByDescending { it.timestamp }.take(maxItems)
        persist(trimmed)
    }

    fun appendAll(entries: List<SendLogEntry>, maxItems: Int = 200) {
        if (entries.isEmpty()) return
        val current = list(limit = maxItems + 50).toMutableList()
        current.addAll(0, entries)
        val trimmed = current.sortedByDescending { it.timestamp }.take(maxItems)
        persist(trimmed)
    }

    fun clear() {
        if (file.exists()) file.delete()
    }

    private fun persist(items: List<SendLogEntry>) {
        val arr = JSONArray()
        items.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("timestamp", e.timestamp)
                put("title", e.title)
                put("body", e.body)
                put("index", e.index)
                put("total", e.total)
                put("mode", e.mode)
            })
        }
        file.writeText(arr.toString())
    }
}
