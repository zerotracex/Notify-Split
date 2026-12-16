package com.notifysplit.app.data

import java.util.UUID

enum class SplitMode(val label: String) {
    PARAGRAPH("Paragraph (blank line)"),
    LINE("Line break"),
    CUSTOM_SEPARATOR("Custom separator"),
    CHARACTER_LIMIT("Character limit"),
    WORD_COUNT("Word count"),
    SENTENCE("Sentence");

    companion object {
        fun fromName(name: String?): SplitMode =
            entries.firstOrNull { it.name == name } ?: PARAGRAPH
    }
}

enum class DeliveryMode(val label: String) {
    ALL_AT_ONCE("All at once"),
    DRIP("Drip (interval)"),
    MANUAL_NEXT("Manual (tap Next)"),
    AUTO_DISMISS("Auto (on dismiss)");

    companion object {
        fun fromName(name: String?): DeliveryMode =
            entries.firstOrNull { it.name == name } ?: DRIP
    }
}

enum class IntervalUnit(val label: String, val multiplierMs: Long) {
    SECONDS("seconds", 1_000L),
    MINUTES("minutes", 60_000L);

    companion object {
        fun fromName(name: String?): IntervalUnit =
            entries.firstOrNull { it.name == name } ?: SECONDS
    }
}

enum class DripStartMode(val label: String) {
    NOW("Start now"),
    AFTER_DELAY("Start after delay"),
    AT_TIME("Start at time");

    companion object {
        fun fromName(name: String?): DripStartMode =
            entries.firstOrNull { it.name == name } ?: NOW
    }
}

enum class DarkModeSetting(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): DarkModeSetting =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

data class Chunk(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val enabled: Boolean = true
)

data class Draft(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SettingsPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val settings: AppSettings = AppSettings(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SendLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val title: String,
    val body: String,
    val index: Int,
    val total: Int,
    val mode: String
)

data class AppSettings(
    val splitMode: SplitMode = SplitMode.PARAGRAPH,
    val customSeparator: String = "---",
    val charLimit: Int = 200,
    val wordCount: Int = 50,
    val deliveryMode: DeliveryMode = DeliveryMode.DRIP,
    val intervalValue: Int = 30,
    val intervalUnit: IntervalUnit = IntervalUnit.SECONDS,
    val titleTemplate: String = "Part {n}/{total}",
    val bodyPrefix: String = "",
    val bodySuffix: String = "",
    val darkMode: DarkModeSetting = DarkModeSetting.SYSTEM,
    val collapseWhitespace: Boolean = false,
    val removeEmptyLines: Boolean = false,
    val joinLines: Boolean = false,
    val joinSeparator: String = " ",
    val trimChunkEdges: Boolean = true,
    val removeBulletMarkers: Boolean = false,
    val showCompletionNotification: Boolean = false,
    val dripStartMode: DripStartMode = DripStartMode.NOW,
    val dripStartDelayValue: Int = 5,
    val dripStartDelayUnit: IntervalUnit = IntervalUnit.MINUTES,
    val dripStartHour: Int = 9,
    val dripStartMinute: Int = 0,
    // Auto (on dismiss) delivery
    val autoBatchSize: Int = 1,
    val autoStartMode: DripStartMode = DripStartMode.NOW,
    val autoStartDelayValue: Int = 5,
    val autoStartDelayUnit: IntervalUnit = IntervalUnit.MINUTES,
    val autoStartHour: Int = 9,
    val autoStartMinute: Int = 0
)

data class PlayerState(
    val chunks: List<String> = emptyList(),
    val total: Int = 0,
    val selectedIndex: Int = 0, // 0-based index of the currently selected chunk
    val titleTemplate: String = "Part {n}/{total}",
    val bodyPrefix: String = "",
    val bodySuffix: String = "",
    val isActive: Boolean = false,
    val lastSentIndex: Int = -1
)

data class DripState(
    val chunks: List<String> = emptyList(),
    val nextIndex: Int = 0,
    val total: Int = 0,
    val titleTemplate: String = "Part {n}/{total}",
    val bodyPrefix: String = "",
    val bodySuffix: String = "",
    val intervalMs: Long = 30_000L,
    val isPaused: Boolean = false,
    val isRunning: Boolean = false,
    val isWaitingToStart: Boolean = false,
    val startAtEpochMs: Long = 0L,
    val waitRemainingMs: Long = 0L,
    val showCompletionNotification: Boolean = false,
    // Auto-dismiss delivery
    val deliveryMode: String = "DRIP", // DRIP | AUTO_DISMISS
    val batchSize: Int = 1,
    val outstandingIndices: Set<Int> = emptySet() // chunk indices (0-based) currently posted & awaiting dismissal
)

fun renderTitle(template: String, index: Int, total: Int): String {
    return template
        .replace("{n}", index.toString())
        .replace("{total}", total.toString())
        .ifBlank { "Notification $index/$total" }
}

fun renderBody(chunk: String, prefix: String, suffix: String): String {
    val p = prefix.trimEnd()
    val s = suffix.trimStart()
    return buildString {
        if (p.isNotEmpty()) {
            append(p)
            append("\n")
        }
        append(chunk)
        if (s.isNotEmpty()) {
            append("\n")
            append(s)
        }
    }.trim()
}
