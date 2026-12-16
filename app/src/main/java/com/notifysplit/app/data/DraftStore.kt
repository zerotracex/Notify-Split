package com.notifysplit.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class DraftStore(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "drafts").apply { mkdirs() }

    private val indexFile: File
        get() = File(dir, "index.json")

    fun listDrafts(): List<Draft> {
        val file = indexFile
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            val drafts = mutableListOf<Draft>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                drafts.add(
                    Draft(
                        id = o.getString("id"),
                        name = o.optString("name", "Untitled"),
                        text = o.optString("text", ""),
                        createdAt = o.optLong("createdAt", 0L),
                        updatedAt = o.optLong("updatedAt", 0L)
                    )
                )
            }
            drafts.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDraft(name: String, text: String, existingId: String? = null): Draft {
        val drafts = listDrafts().toMutableList()
        val now = System.currentTimeMillis()
        val draft = if (existingId != null) {
            val existing = drafts.firstOrNull { it.id == existingId }
            val updated = Draft(
                id = existingId,
                name = name.ifBlank { "Untitled draft" },
                text = text,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            val idx = drafts.indexOfFirst { it.id == existingId }
            if (idx >= 0) drafts[idx] = updated else drafts.add(0, updated)
            updated
        } else {
            val created = Draft(
                id = UUID.randomUUID().toString(),
                name = name.ifBlank { defaultName(text) },
                text = text,
                createdAt = now,
                updatedAt = now
            )
            drafts.add(0, created)
            created
        }
        persist(drafts)
        return draft
    }

    fun deleteDraft(id: String) {
        val drafts = listDrafts().filterNot { it.id == id }
        persist(drafts)
    }

    fun getDraft(id: String): Draft? = listDrafts().firstOrNull { it.id == id }

    private fun persist(drafts: List<Draft>) {
        val arr = JSONArray()
        drafts.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("name", d.name)
                put("text", d.text)
                put("createdAt", d.createdAt)
                put("updatedAt", d.updatedAt)
            })
        }
        indexFile.writeText(arr.toString())
    }

    private fun defaultName(text: String): String {
        val first = text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: "Untitled draft"
        return if (first.length > 40) first.take(40).trimEnd() + "…" else first
    }
}
