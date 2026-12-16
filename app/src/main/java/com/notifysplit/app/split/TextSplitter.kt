package com.notifysplit.app.split

import com.notifysplit.app.data.AppSettings
import com.notifysplit.app.data.Chunk
import com.notifysplit.app.data.SplitMode

object TextSplitter {

    fun split(text: String, settings: AppSettings): List<Chunk> {
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        if (normalized.isBlank()) return emptyList()

        val preprocessed = preprocess(normalized, settings)
        if (preprocessed.isBlank()) return emptyList()

        val raw: List<String> = when (settings.splitMode) {
            SplitMode.PARAGRAPH -> splitParagraphs(preprocessed)
            SplitMode.LINE -> splitLines(preprocessed)
            SplitMode.CUSTOM_SEPARATOR -> splitBySeparator(preprocessed, settings.customSeparator)
            SplitMode.CHARACTER_LIMIT -> splitByCharLimit(preprocessed, settings.charLimit.coerceAtLeast(20))
            SplitMode.WORD_COUNT -> splitByWordCount(preprocessed, settings.wordCount.coerceAtLeast(1))
            SplitMode.SENTENCE -> splitBySentence(preprocessed)
        }

        return raw
            .map { chunk -> postprocessChunk(chunk, settings) }
            .filter { it.isNotBlank() }
            .map { Chunk(text = it) }
    }

    private fun preprocess(text: String, settings: AppSettings): String {
        var lines = text.split("\n")

        if (settings.removeEmptyLines) {
            lines = lines.filter { it.isNotBlank() }
        }

        var result = if (settings.joinLines) {
            lines.joinToString(settings.joinSeparator)
        } else {
            lines.joinToString("\n")
        }

        if (settings.collapseWhitespace) {
            // Collapse repeated spaces/tabs but preserve intentional newlines when not joining.
            result = result.replace(Regex("[ \\t]+"), " ")
            if (!settings.joinLines) {
                result = result.replace(Regex("\\n{3,}"), "\n\n")
            }
        }

        return result
    }

    private fun postprocessChunk(text: String, settings: AppSettings): String {
        var value = text

        if (settings.removeBulletMarkers) {
            value = value.lines().joinToString("\n") { line ->
                line.replaceFirst(BULLET_PREFIX, "")
            }
        }

        if (settings.trimChunkEdges) {
            value = value.trim()
        }

        if (settings.collapseWhitespace) {
            value = value.replace(Regex("[ \\t]+"), " ")
            value = value.replace(Regex("\\n{3,}"), "\n\n")
            if (settings.trimChunkEdges) value = value.trim()
        }

        return value
    }

    private val BULLET_PREFIX = Regex("""^\s*(?:[-*•▪–—]\s+|\d+[.)]\s+|\(\d+\)\s+)\s*""")

    private fun splitParagraphs(text: String): List<String> {
        return text.split(Regex("\\n\\s*\\n+"))
    }

    private fun splitLines(text: String): List<String> {
        return text.split("\n")
    }

    private fun splitBySeparator(text: String, separator: String): List<String> {
        val sep = separator.ifEmpty { "---" }
        return text.split(sep)
    }

    private fun splitByCharLimit(text: String, limit: Int): List<String> {
        val cleaned = text.trim()
        if (cleaned.length <= limit) return listOf(cleaned)

        val chunks = mutableListOf<String>()
        var remaining = cleaned

        while (remaining.isNotEmpty()) {
            if (remaining.length <= limit) {
                chunks.add(remaining)
                break
            }

            var breakIndex = -1

            val newlineIndex = remaining.lastIndexOf('\n', limit)
            if (newlineIndex >= limit / 3) {
                breakIndex = newlineIndex
            }

            if (breakIndex < 0) {
                val spaceIndex = remaining.lastIndexOf(' ', limit)
                if (spaceIndex >= limit / 3) {
                    breakIndex = spaceIndex
                }
            }

            if (breakIndex < 0) {
                val punctIndex = findLastPunctuation(remaining, limit)
                if (punctIndex >= limit / 3) {
                    breakIndex = punctIndex + 1
                }
            }

            if (breakIndex <= 0) {
                breakIndex = limit
            }

            val piece = remaining.substring(0, breakIndex).trim()
            if (piece.isNotEmpty()) {
                chunks.add(piece)
            }
            remaining = remaining.substring(breakIndex).trimStart()
        }

        return chunks
    }

    private fun findLastPunctuation(text: String, limit: Int): Int {
        val upper = minOf(limit, text.length - 1)
        for (i in upper downTo 0) {
            val c = text[i]
            if (c == '.' || c == '!' || c == '?' || c == ',' || c == ';' || c == ':' || c == ')') {
                return i
            }
        }
        return -1
    }

    private fun splitByWordCount(text: String, wordsPerChunk: Int): List<String> {
        val tokens = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        if (tokens.size <= wordsPerChunk) return listOf(tokens.joinToString(" "))

        val chunks = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val end = minOf(i + wordsPerChunk, tokens.size)
            chunks.add(tokens.subList(i, end).joinToString(" "))
            i = end
        }
        return chunks
    }

    private fun splitBySentence(text: String): List<String> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return emptyList()

        val pattern = Regex("(?<=[.!?])(?=\\s+|$)|(?<=\\n)")
        val parts = cleaned.split(pattern)

        val merged = mutableListOf<String>()
        val abbrevs = setOf(
            "mr", "mrs", "ms", "dr", "prof", "sr", "jr", "st", "vs", "etc",
            "e.g", "i.e", "no", "vol", "fig", "al"
        )

        var buffer = ""
        for (part in parts) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue

            buffer = if (buffer.isEmpty()) {
                trimmed
            } else {
                "$buffer $trimmed"
            }

            val lower = buffer.lowercase().trimEnd('.', '!', '?', ' ')
            val lastWord = lower.split(Regex("\\s+")).lastOrNull() ?: ""
            val isAbbrev = lastWord in abbrevs
            val endsWithSentencePunct = buffer.endsWith(".") || buffer.endsWith("!") || buffer.endsWith("?")
            val isTooShort = buffer.length < 12

            if (endsWithSentencePunct && !isAbbrev && !isTooShort) {
                merged.add(buffer.trim())
                buffer = ""
            } else if (!endsWithSentencePunct && buffer.endsWith("\n")) {
                merged.add(buffer.trim())
                buffer = ""
            }
        }

        if (buffer.isNotBlank()) {
            merged.add(buffer.trim())
        }

        if (merged.isEmpty()) return listOf(cleaned)
        if (merged.size == 1 && !cleaned.any { it == '.' || it == '!' || it == '?' }) {
            val lines = cleaned.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            return if (lines.size > 1) lines else listOf(cleaned)
        }

        return merged
    }
}
