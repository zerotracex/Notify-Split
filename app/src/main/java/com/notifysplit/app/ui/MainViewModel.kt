package com.notifysplit.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.notifysplit.app.data.AppSettings
import com.notifysplit.app.data.Chunk
import com.notifysplit.app.data.DarkModeSetting
import com.notifysplit.app.data.DeliveryMode
import com.notifysplit.app.data.Draft
import com.notifysplit.app.data.DraftStore
import com.notifysplit.app.data.DripStartMode
import com.notifysplit.app.data.DripState
import com.notifysplit.app.data.HistoryStore
import com.notifysplit.app.data.IntervalUnit
import com.notifysplit.app.data.PlayerState
import com.notifysplit.app.data.PreferencesStore
import com.notifysplit.app.data.PresetStore
import com.notifysplit.app.data.SendLogEntry
import com.notifysplit.app.data.SettingsPreset
import com.notifysplit.app.data.SplitMode
import com.notifysplit.app.data.renderBody
import com.notifysplit.app.data.renderTitle
import com.notifysplit.app.notif.DripService
import com.notifysplit.app.notif.NotificationHelper
import com.notifysplit.app.notif.PlayerService
import com.notifysplit.app.split.TextSplitter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class UiState(
    val inputText: String = "",
    val settings: AppSettings = AppSettings(),
    val draftSettings: AppSettings = AppSettings(),
    val showSettingsDialog: Boolean = false,

    val chunks: List<Chunk> = emptyList(),
    val drafts: List<Draft> = emptyList(),
    val presets: List<SettingsPreset> = emptyList(),
    val history: List<SendLogEntry> = emptyList(),

    val manualNextIndex: Int = 0,
    val isSendingAll: Boolean = false,
    val sendAllProgress: Int = 0,
    val sendAllTotal: Int = 0,

    val lastMessage: String? = null,
    val showDraftsSheet: Boolean = false,
    val showSaveDraftDialog: Boolean = false,
    val draftNameInput: String = "",
    val showHistorySheet: Boolean = false,
    val showPresetSaveDialog: Boolean = false,
    val presetNameInput: String = "",

    val editingChunkId: String? = null,
    val editingChunkText: String = "",
    val hasNotificationPermission: Boolean = true,
    val dripState: DripState = DripState(),
    val playerState: PlayerState = PlayerState(),
    val settingsOnboardingSeen: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesStore(application)
    private val draftStore = DraftStore(application)
    private val historyStore = HistoryStore(application)
    private val presetStore = PresetStore(application)

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var sendAllJob: Job? = null

    init {
        val settings = prefs.loadSettings()
        val text = prefs.loadLastText()
        val manualNext = prefs.loadManualNextIndex()
        val chunks = TextSplitter.split(text, settings)
        _ui.value = UiState(
            inputText = text,
            settings = settings,
            draftSettings = settings,
            chunks = chunks,
            drafts = draftStore.listDrafts(),
            presets = presetStore.list(),
            history = historyStore.list(),
            manualNextIndex = manualNext.coerceIn(0, chunks.size),
            hasNotificationPermission = NotificationHelper.hasPermission(application),
            settingsOnboardingSeen = prefs.loadSettingsOnboardingSeen()
        )

        viewModelScope.launch {
            DripService.state.collect { drip ->
                _ui.update { it.copy(dripState = drip) }
            }
        }
        viewModelScope.launch {
            PlayerService.state.collect { player ->
                _ui.update { it.copy(playerState = player) }
            }
        }
    }

    // ---- Text ----

    fun onInputTextChange(value: String) {
        _ui.update { state ->
            val newChunks = TextSplitter.split(value, state.settings)
            state.copy(
                inputText = value,
                chunks = newChunks,
                manualNextIndex = 0
            )
        }
        prefs.saveLastText(value)
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun replaceFromClipboard(text: String) {
        onInputTextChange(text)
    }

    fun clearInput() {
        onInputTextChange("")
        _ui.update { it.copy(lastMessage = "Cleared.") }
    }

    fun importText(text: String, sourceName: String? = null) {
        onInputTextChange(text)
        _ui.update {
            it.copy(lastMessage = if (sourceName.isNullOrBlank()) "Text imported." else "Imported $sourceName.")
        }
    }

    fun handleSharedText(text: String?) {
        if (text.isNullOrBlank()) return
        onInputTextChange(text)
        _ui.update { it.copy(lastMessage = "Shared text loaded.") }
    }

    // ---- Settings dialog ----

    fun openSettings() {
        _ui.update { it.copy(showSettingsDialog = true, draftSettings = it.settings) }
    }

    fun closeSettings() {
        _ui.update { it.copy(showSettingsDialog = false, draftSettings = it.settings) }
    }

    fun dismissSettingsOnboarding() {
        prefs.saveSettingsOnboardingSeen(true)
        _ui.update { it.copy(settingsOnboardingSeen = true) }
    }

    fun saveSettings() {
        val newSettings = _ui.value.draftSettings
        _ui.update { state ->
            val newChunks = TextSplitter.split(state.inputText, newSettings)
            state.copy(
                settings = newSettings,
                chunks = newChunks,
                manualNextIndex = 0,
                showSettingsDialog = false
            )
        }
        prefs.saveSettings(newSettings)
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun resetDraftSettingsToDefaults() {
        _ui.update { it.copy(draftSettings = AppSettings()) }
    }

    fun updateDraftSettings(transform: (AppSettings) -> AppSettings) {
        _ui.update { it.copy(draftSettings = transform(it.draftSettings)) }
    }

    // Draft settings setters
    fun setDraftSplitMode(mode: SplitMode) = updateDraftSettings { it.copy(splitMode = mode) }
    fun setDraftCustomSeparator(value: String) = updateDraftSettings { it.copy(customSeparator = value) }
    fun setDraftCharLimit(value: Int) = updateDraftSettings { it.copy(charLimit = value.coerceIn(20, 5000)) }
    fun setDraftWordCount(value: Int) = updateDraftSettings { it.copy(wordCount = value.coerceIn(1, 2000)) }
    fun setDraftDeliveryMode(mode: DeliveryMode) = updateDraftSettings { it.copy(deliveryMode = mode) }
    fun setDraftIntervalValue(value: Int) = updateDraftSettings { it.copy(intervalValue = value.coerceIn(1, 100000)) }
    fun setDraftIntervalUnit(unit: IntervalUnit) = updateDraftSettings { it.copy(intervalUnit = unit) }
    fun setDraftTitleTemplate(value: String) = updateDraftSettings { it.copy(titleTemplate = value) }
    fun setDraftBodyPrefix(value: String) = updateDraftSettings { it.copy(bodyPrefix = value) }
    fun setDraftBodySuffix(value: String) = updateDraftSettings { it.copy(bodySuffix = value) }
    fun setDraftDarkMode(mode: DarkModeSetting) = updateDraftSettings { it.copy(darkMode = mode) }
    fun setDraftCollapseWhitespace(value: Boolean) = updateDraftSettings { it.copy(collapseWhitespace = value) }
    fun setDraftRemoveEmptyLines(value: Boolean) = updateDraftSettings { it.copy(removeEmptyLines = value) }
    fun setDraftJoinLines(value: Boolean) = updateDraftSettings { it.copy(joinLines = value) }
    fun setDraftJoinSeparator(value: String) = updateDraftSettings { it.copy(joinSeparator = value) }
    fun setDraftTrimChunkEdges(value: Boolean) = updateDraftSettings { it.copy(trimChunkEdges = value) }
    fun setDraftRemoveBulletMarkers(value: Boolean) = updateDraftSettings { it.copy(removeBulletMarkers = value) }
    fun setDraftShowCompletionNotification(value: Boolean) = updateDraftSettings { it.copy(showCompletionNotification = value) }
    fun setDraftDripStartMode(mode: DripStartMode) = updateDraftSettings { it.copy(dripStartMode = mode) }
    fun setDraftDripStartDelayValue(value: Int) = updateDraftSettings { it.copy(dripStartDelayValue = value.coerceIn(1, 100000)) }
    fun setDraftDripStartDelayUnit(unit: IntervalUnit) = updateDraftSettings { it.copy(dripStartDelayUnit = unit) }
    fun setDraftDripStartHour(value: Int) = updateDraftSettings { it.copy(dripStartHour = value.coerceIn(0, 23)) }
    fun setDraftDripStartMinute(value: Int) = updateDraftSettings { it.copy(dripStartMinute = value.coerceIn(0, 59)) }

    fun setDraftAutoBatchSize(value: Int) = updateDraftSettings { it.copy(autoBatchSize = value.coerceIn(1, 500)) }
    fun setDraftAutoStartMode(mode: DripStartMode) = updateDraftSettings { it.copy(autoStartMode = mode) }
    fun setDraftAutoStartDelayValue(value: Int) = updateDraftSettings { it.copy(autoStartDelayValue = value.coerceIn(1, 100000)) }
    fun setDraftAutoStartDelayUnit(unit: IntervalUnit) = updateDraftSettings { it.copy(autoStartDelayUnit = unit) }
    fun setDraftAutoStartHour(value: Int) = updateDraftSettings { it.copy(autoStartHour = value.coerceIn(0, 23)) }
    fun setDraftAutoStartMinute(value: Int) = updateDraftSettings { it.copy(autoStartMinute = value.coerceIn(0, 59)) }

    // ---- Chunk editing ----

    fun deleteChunk(chunkId: String) {
        _ui.update { state ->
            val newChunks = state.chunks.filterNot { it.id == chunkId }
            state.copy(chunks = newChunks, manualNextIndex = 0)
        }
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun toggleChunkEnabled(chunkId: String) {
        _ui.update { state ->
            state.copy(
                chunks = state.chunks.map { if (it.id == chunkId) it.copy(enabled = !it.enabled) else it },
                manualNextIndex = 0
            )
        }
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun moveChunkUp(chunkId: String) {
        _ui.update { state ->
            val list = state.chunks.toMutableList()
            val idx = list.indexOfFirst { it.id == chunkId }
            if (idx > 0) {
                val tmp = list[idx - 1]
                list[idx - 1] = list[idx]
                list[idx] = tmp
            }
            state.copy(chunks = list, manualNextIndex = 0)
        }
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun moveChunkDown(chunkId: String) {
        _ui.update { state ->
            val list = state.chunks.toMutableList()
            val idx = list.indexOfFirst { it.id == chunkId }
            if (idx >= 0 && idx < list.lastIndex) {
                val tmp = list[idx + 1]
                list[idx + 1] = list[idx]
                list[idx] = tmp
            }
            state.copy(chunks = list, manualNextIndex = 0)
        }
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun startEditChunk(chunkId: String) {
        val chunk = _ui.value.chunks.firstOrNull { it.id == chunkId } ?: return
        _ui.update { it.copy(editingChunkId = chunkId, editingChunkText = chunk.text) }
    }

    fun updateEditingChunkText(value: String) {
        _ui.update { it.copy(editingChunkText = value) }
    }

    fun cancelEditChunk() {
        _ui.update { it.copy(editingChunkId = null, editingChunkText = "") }
    }

    fun saveEditChunk() {
        val state = _ui.value
        val id = state.editingChunkId ?: return
        val newText = state.editingChunkText.trim()
        if (newText.isEmpty()) {
            _ui.update {
                it.copy(
                    chunks = it.chunks.filterNot { c -> c.id == id },
                    editingChunkId = null,
                    editingChunkText = "",
                    manualNextIndex = 0
                )
            }
            prefs.saveManualNextIndex(0)
            syncPlayerIfActive()
            return
        }
        _ui.update {
            it.copy(
                chunks = it.chunks.map { c -> if (c.id == id) c.copy(text = newText) else c },
                editingChunkId = null,
                editingChunkText = "",
                manualNextIndex = 0
            )
        }
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    // ---- Permission ----

    fun refreshPermission() {
        val has = NotificationHelper.hasPermission(getApplication())
        _ui.update { it.copy(hasNotificationPermission = has) }
    }

    // ---- Actions ----

    fun sendTestNotification() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        val ok = NotificationHelper.postTestNotification(ctx)
        if (ok) {
            historyStore.append(
                SendLogEntry(
                    title = "Test notification",
                    body = "Notifications are working. Your split text will appear like this.",
                    index = 0,
                    total = 0,
                    mode = "test"
                )
            )
            _ui.update { it.copy(history = historyStore.list(), lastMessage = "Test notification sent.") }
        }
    }

    fun sendAllNow() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        val state = _ui.value
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }
        if (enabled.isEmpty()) {
            _ui.update { it.copy(lastMessage = "No chunks to send. Paste text and check your split settings.") }
            return
        }

        sendAllJob?.cancel()
        sendAllJob = viewModelScope.launch {
            _ui.update { it.copy(isSendingAll = true, sendAllProgress = 0, sendAllTotal = enabled.size) }
            val sentEntries = mutableListOf<SendLogEntry>()
            enabled.forEachIndexed { i, chunk ->
                val number = i + 1
                val title = renderTitle(state.settings.titleTemplate, number, enabled.size)
                val body = renderBody(chunk.text, state.settings.bodyPrefix, state.settings.bodySuffix)
                NotificationHelper.postChunkNotification(ctx, number, enabled.size, title, body)
                sentEntries.add(
                    SendLogEntry(
                        timestamp = System.currentTimeMillis(),
                        title = title,
                        body = body,
                        index = number,
                        total = enabled.size,
                        mode = "all"
                    )
                )
                _ui.update { it.copy(sendAllProgress = number) }
                if (i < enabled.lastIndex) delay(250)
            }
            if (state.settings.showCompletionNotification) {
                NotificationHelper.postCompletionNotification(ctx, enabled.size)
            }
            historyStore.appendAll(sentEntries)
            _ui.update {
                it.copy(
                    isSendingAll = false,
                    history = historyStore.list(),
                    lastMessage = "Sent ${enabled.size} notification${if (enabled.size == 1) "" else "s"}."
                )
            }
        }
    }

    fun cancelSendAll() {
        sendAllJob?.cancel()
        sendAllJob = null
        _ui.update { it.copy(isSendingAll = false, lastMessage = "Stopped sending.") }
    }

    fun startDrip() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        val state = _ui.value
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }.map { it.text }
        if (enabled.isEmpty()) {
            _ui.update { it.copy(lastMessage = "No chunks to send. Paste text and check your split settings.") }
            return
        }

        val intervalMs = (state.settings.intervalValue.coerceAtLeast(1).toLong()) * state.settings.intervalUnit.multiplierMs
        val startDelayMs = computeDripStartDelayMs(state.settings)
        DripService.saveJob(
            context = ctx,
            chunks = enabled,
            titleTemplate = state.settings.titleTemplate,
            bodyPrefix = state.settings.bodyPrefix,
            bodySuffix = state.settings.bodySuffix,
            intervalMs = intervalMs,
            startDelayMs = startDelayMs,
            showCompletionNotification = state.settings.showCompletionNotification
        )
        DripService.start(ctx)

        val msg = when {
            startDelayMs > 0L -> "Drip scheduled: ${enabled.size} chunks, starts in ${formatDurationShort(startDelayMs)}."
            else -> "Drip started: ${enabled.size} chunks, every ${formatDurationShort(intervalMs)}."
        }
        _ui.update { it.copy(lastMessage = msg) }
    }

    fun pauseDrip() {
        DripService.pause(getApplication())
    }

    fun resumeDrip() {
        DripService.resume(getApplication())
    }

    fun stopDrip() {
        DripService.stop(getApplication())
        _ui.update { it.copy(lastMessage = "Drip stopped.") }
    }

    fun skipNextDrip() {
        DripService.skipNext(getApplication())
    }

    fun sendNextManual() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        val state = _ui.value
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }
        if (enabled.isEmpty()) {
            _ui.update { it.copy(lastMessage = "No chunks to send.") }
            return
        }
        val next = state.manualNextIndex
        if (next >= enabled.size) {
            _ui.update { it.copy(lastMessage = "All chunks already sent. Reset to start over.") }
            return
        }
        val chunk = enabled[next]
        val number = next + 1
        val title = renderTitle(state.settings.titleTemplate, number, enabled.size)
        val body = renderBody(chunk.text, state.settings.bodyPrefix, state.settings.bodySuffix)
        NotificationHelper.postChunkNotification(ctx, number, enabled.size, title, body)
        historyStore.append(
            SendLogEntry(
                title = title,
                body = body,
                index = number,
                total = enabled.size,
                mode = "manual"
            )
        )
        val newIndex = next + 1
        _ui.update {
            it.copy(
                manualNextIndex = newIndex,
                history = historyStore.list(),
                lastMessage = "Sent $number/${enabled.size}."
            )
        }
        prefs.saveManualNextIndex(newIndex)
        if (newIndex >= enabled.size && state.settings.showCompletionNotification) {
            NotificationHelper.postCompletionNotification(ctx, enabled.size)
        }
    }

    fun resetManualProgress() {
        _ui.update { it.copy(manualNextIndex = 0, lastMessage = "Manual progress reset.") }
        prefs.saveManualNextIndex(0)
    }

    // ---- Auto (on dismiss) ----

    fun startAuto() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        val state = _ui.value
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }.map { it.text }
        if (enabled.isEmpty()) {
            _ui.update { it.copy(lastMessage = "No chunks to send. Paste text and check your split settings.") }
            return
        }

        val batchSize = state.settings.autoBatchSize.coerceAtLeast(1)
        val startDelayMs = computeAutoStartDelayMs(state.settings)
        DripService.saveJob(
            context = ctx,
            chunks = enabled,
            titleTemplate = state.settings.titleTemplate,
            bodyPrefix = state.settings.bodyPrefix,
            bodySuffix = state.settings.bodySuffix,
            intervalMs = 0L,
            startDelayMs = startDelayMs,
            showCompletionNotification = state.settings.showCompletionNotification,
            deliveryMode = DripService.MODE_AUTO_DISMISS,
            batchSize = batchSize
        )
        DripService.start(ctx)

        val msg = when {
            startDelayMs > 0L -> "Auto notify scheduled: ${enabled.size} chunks, batch of $batchSize, starts in ${formatDurationShort(startDelayMs)}."
            else -> "Auto notify started: ${enabled.size} chunks, batch of $batchSize."
        }
        _ui.update { it.copy(lastMessage = msg) }
    }

    fun pauseAuto() {
        DripService.pause(getApplication())
    }

    fun resumeAuto() {
        DripService.resume(getApplication())
    }

    fun stopAuto() {
        DripService.stop(getApplication())
        _ui.update { it.copy(lastMessage = "Auto notify stopped.") }
    }

    fun skipNextAutoBatch() {
        DripService.skipNext(getApplication())
    }

    // ---- Player ----

    fun startPlayer() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        val state = _ui.value
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }.map { it.text }
        if (enabled.isEmpty()) {
            _ui.update { it.copy(lastMessage = "No chunks to play. Paste text and check your split settings.") }
            return
        }
        val selectedIndex = state.playerState.selectedIndex.coerceIn(0, (enabled.size - 1).coerceAtLeast(0))
        PlayerService.start(
            context = ctx,
            chunks = enabled,
            titleTemplate = state.settings.titleTemplate,
            bodyPrefix = state.settings.bodyPrefix,
            bodySuffix = state.settings.bodySuffix,
            selectedIndex = selectedIndex
        )
        _ui.update { it.copy(lastMessage = "Player started. Use notification controls to send chunks.") }
    }

    fun stopPlayer() {
        PlayerService.stop(getApplication())
        _ui.update { it.copy(lastMessage = "Player stopped.") }
    }

    fun playerPrevious() {
        val ctx = getApplication<Application>()
        if (!PlayerService.isActive()) {
            // allow selection change locally even if not active
            _ui.update { s ->
                val max = (s.chunks.count { it.enabled && it.text.isNotBlank() } - 1).coerceAtLeast(0)
                s.copy(playerState = s.playerState.copy(selectedIndex = (s.playerState.selectedIndex - 1).coerceIn(0, max)))
            }
            return
        }
        PlayerService.previous(ctx)
    }

    fun playerNext() {
        val ctx = getApplication<Application>()
        if (!PlayerService.isActive()) {
            _ui.update { s ->
                val max = (s.chunks.count { it.enabled && it.text.isNotBlank() } - 1).coerceAtLeast(0)
                s.copy(playerState = s.playerState.copy(selectedIndex = (s.playerState.selectedIndex + 1).coerceIn(0, max)))
            }
            return
        }
        PlayerService.next(ctx)
    }

    fun playerSendCurrent() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasPermission(ctx)) {
            _ui.update { it.copy(lastMessage = "Notification permission is required. Please allow it first.") }
            return
        }
        if (PlayerService.isActive()) {
            PlayerService.play(ctx) // play sends current chunk per user spec
            return
        }
        // Not active: send directly from local state.
        val state = _ui.value
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }
        if (enabled.isEmpty()) {
            _ui.update { it.copy(lastMessage = "No chunks to send.") }
            return
        }
        val idx = state.playerState.selectedIndex.coerceIn(0, enabled.lastIndex)
        val chunk = enabled[idx]
        val number = idx + 1
        val title = renderTitle(state.settings.titleTemplate, number, enabled.size)
        val body = renderBody(chunk.text, state.settings.bodyPrefix, state.settings.bodySuffix)
        NotificationHelper.postChunkNotification(ctx, number, enabled.size, title, body)
        historyStore.append(
            SendLogEntry(
                title = title,
                body = body,
                index = number,
                total = enabled.size,
                mode = "player"
            )
        )
        _ui.update {
            it.copy(
                playerState = it.playerState.copy(selectedIndex = idx, lastSentIndex = idx, total = enabled.size),
                history = historyStore.list(),
                lastMessage = "Sent $number/${enabled.size}."
            )
        }
    }

    fun playerSelectIndex(index: Int) {
        _ui.update { s ->
            val max = (s.chunks.count { it.enabled && it.text.isNotBlank() } - 1).coerceAtLeast(0)
            s.copy(playerState = s.playerState.copy(selectedIndex = index.coerceIn(0, max)))
        }
        // If active, restart/update with new index - simplest is to restart.
        val state = _ui.value
        if (state.playerState.isActive) {
            val ctx = getApplication<Application>()
            val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }.map { it.text }
            if (enabled.isNotEmpty()) {
                PlayerService.start(
                    context = ctx,
                    chunks = enabled,
                    titleTemplate = state.settings.titleTemplate,
                    bodyPrefix = state.settings.bodyPrefix,
                    bodySuffix = state.settings.bodySuffix,
                    selectedIndex = state.playerState.selectedIndex.coerceIn(0, enabled.lastIndex)
                )
            }
        }
    }

    private fun syncPlayerIfActive() {
        val state = _ui.value
        if (!PlayerService.isActive()) return
        val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }.map { it.text }
        if (enabled.isEmpty()) {
            PlayerService.stop(getApplication())
            return
        }
        PlayerService.updateChunks(
            context = getApplication(),
            chunks = enabled,
            titleTemplate = state.settings.titleTemplate,
            bodyPrefix = state.settings.bodyPrefix,
            bodySuffix = state.settings.bodySuffix
        )
    }

    // ---- Drafts ----

    fun openDrafts() {
        _ui.update { it.copy(showDraftsSheet = true, drafts = draftStore.listDrafts()) }
    }

    fun closeDrafts() {
        _ui.update { it.copy(showDraftsSheet = false) }
    }

    fun openSaveDraftDialog() {
        val defaultName = _ui.value.inputText.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(40) ?: ""
        _ui.update { it.copy(showSaveDraftDialog = true, draftNameInput = defaultName) }
    }

    fun closeSaveDraftDialog() {
        _ui.update { it.copy(showSaveDraftDialog = false, draftNameInput = "") }
    }

    fun updateDraftNameInput(value: String) {
        _ui.update { it.copy(draftNameInput = value) }
    }

    fun saveDraft() {
        val state = _ui.value
        val name = state.draftNameInput.ifBlank { "Untitled draft" }
        draftStore.saveDraft(name = name, text = state.inputText)
        _ui.update {
            it.copy(
                drafts = draftStore.listDrafts(),
                showSaveDraftDialog = false,
                draftNameInput = "",
                lastMessage = "Draft saved."
            )
        }
    }

    fun loadDraft(draft: Draft) {
        _ui.update { state ->
            val newChunks = TextSplitter.split(draft.text, state.settings)
            state.copy(
                inputText = draft.text,
                chunks = newChunks,
                manualNextIndex = 0,
                showDraftsSheet = false,
                lastMessage = "Draft loaded."
            )
        }
        prefs.saveLastText(draft.text)
        prefs.saveManualNextIndex(0)
        syncPlayerIfActive()
    }

    fun deleteDraft(draftId: String) {
        draftStore.deleteDraft(draftId)
        _ui.update { it.copy(drafts = draftStore.listDrafts(), lastMessage = "Draft deleted.") }
    }

    // ---- Presets ----

    fun openPresetSaveDialog() {
        _ui.update { it.copy(showPresetSaveDialog = true, presetNameInput = "") }
    }

    fun closePresetSaveDialog() {
        _ui.update { it.copy(showPresetSaveDialog = false, presetNameInput = "") }
    }

    fun updatePresetNameInput(value: String) {
        _ui.update { it.copy(presetNameInput = value) }
    }

    fun savePreset() {
        val state = _ui.value
        val name = state.presetNameInput.ifBlank { "Preset" }
        presetStore.save(name = name, settings = state.draftSettings)
        _ui.update {
            it.copy(
                presets = presetStore.list(),
                showPresetSaveDialog = false,
                presetNameInput = "",
                lastMessage = "Preset saved."
            )
        }
    }

    fun loadPreset(preset: SettingsPreset) {
        _ui.update { it.copy(draftSettings = preset.settings, lastMessage = "Preset loaded into settings. Tap Save to apply.") }
    }

    fun deletePreset(presetId: String) {
        presetStore.delete(presetId)
        _ui.update { it.copy(presets = presetStore.list(), lastMessage = "Preset deleted.") }
    }

    // ---- History ----

    fun openHistory() {
        _ui.update { it.copy(showHistorySheet = true, history = historyStore.list()) }
    }

    fun closeHistory() {
        _ui.update { it.copy(showHistorySheet = false) }
    }

    fun clearHistory() {
        historyStore.clear()
        _ui.update { it.copy(history = emptyList(), lastMessage = "History cleared.") }
    }

    // ---- Misc ----

    fun clearMessage() {
        _ui.update { it.copy(lastMessage = null) }
    }

    fun computeDripStartDelayMs(settings: AppSettings): Long {
        return when (settings.dripStartMode) {
            DripStartMode.NOW -> 0L
            DripStartMode.AFTER_DELAY -> {
                (settings.dripStartDelayValue.coerceAtLeast(1).toLong()) * settings.dripStartDelayUnit.multiplierMs
            }
            DripStartMode.AT_TIME -> {
                val now = Calendar.getInstance()
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, settings.dripStartHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, settings.dripStartMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now.timeInMillis) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
            }
        }
    }

    fun computeAutoStartDelayMs(settings: AppSettings): Long {
        return when (settings.autoStartMode) {
            DripStartMode.NOW -> 0L
            DripStartMode.AFTER_DELAY -> {
                (settings.autoStartDelayValue.coerceAtLeast(1).toLong()) * settings.autoStartDelayUnit.multiplierMs
            }
            DripStartMode.AT_TIME -> {
                val now = Calendar.getInstance()
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, settings.autoStartHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, settings.autoStartMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now.timeInMillis) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
            }
        }
    }

    fun estimateDripTotalMs(settings: AppSettings, chunkCount: Int): Long {
        if (chunkCount <= 0) return 0L
        val intervalMs = (settings.intervalValue.coerceAtLeast(1).toLong()) * settings.intervalUnit.multiplierMs
        val startDelayMs = computeDripStartDelayMs(settings)
        return startDelayMs + ((chunkCount - 1).coerceAtLeast(0) * intervalMs)
    }

    fun formatDurationShort(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val hours = minutes / 60
        val remMinutes = minutes % 60
        return when {
            hours > 0 && remMinutes > 0 -> "${hours}h ${remMinutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 && seconds > 0 -> "${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m"
            else -> "${seconds}s"
        }
    }
}
