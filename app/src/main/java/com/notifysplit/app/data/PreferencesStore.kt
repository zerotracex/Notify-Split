package com.notifysplit.app.data

import android.content.Context
import org.json.JSONObject

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("notify_split_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            val o = JSONObject(raw)
            AppSettings(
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
                dripStartMinute = o.optInt("dripStartMinute", 0),
                autoBatchSize = o.optInt("autoBatchSize", 1),
                autoStartMode = DripStartMode.fromName(o.optString("autoStartMode")),
                autoStartDelayValue = o.optInt("autoStartDelayValue", 5),
                autoStartDelayUnit = IntervalUnit.fromName(o.optString("autoStartDelayUnit")),
                autoStartHour = o.optInt("autoStartHour", 9),
                autoStartMinute = o.optInt("autoStartMinute", 0)
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        val o = JSONObject().apply {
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
            put("autoBatchSize", settings.autoBatchSize)
            put("autoStartMode", settings.autoStartMode.name)
            put("autoStartDelayValue", settings.autoStartDelayValue)
            put("autoStartDelayUnit", settings.autoStartDelayUnit.name)
            put("autoStartHour", settings.autoStartHour)
            put("autoStartMinute", settings.autoStartMinute)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadLastText(): String = prefs.getString(KEY_LAST_TEXT, "") ?: ""

    fun saveLastText(text: String) {
        prefs.edit().putString(KEY_LAST_TEXT, text).apply()
    }

    fun loadManualNextIndex(): Int = prefs.getInt(KEY_MANUAL_NEXT, 0)

    fun saveManualNextIndex(index: Int) {
        prefs.edit().putInt(KEY_MANUAL_NEXT, index).apply()
    }

    fun loadSettingsOnboardingSeen(): Boolean = prefs.getBoolean(KEY_SETTINGS_ONBOARDING_SEEN, false)

    fun saveSettingsOnboardingSeen(seen: Boolean) {
        prefs.edit().putBoolean(KEY_SETTINGS_ONBOARDING_SEEN, seen).apply()
    }

    companion object {
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_LAST_TEXT = "last_text"
        private const val KEY_MANUAL_NEXT = "manual_next_index"
        private const val KEY_SETTINGS_ONBOARDING_SEEN = "settings_onboarding_seen"
    }
}
