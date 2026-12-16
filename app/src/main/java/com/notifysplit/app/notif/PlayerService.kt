package com.notifysplit.app.notif

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.notifysplit.app.data.HistoryStore
import com.notifysplit.app.data.PlayerState
import com.notifysplit.app.data.SendLogEntry
import com.notifysplit.app.data.renderBody
import com.notifysplit.app.data.renderTitle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class PlayerService : Service() {

    companion object {
        const val ACTION_START_PLAYER = "com.notifysplit.app.action.PLAYER_START"
        const val ACTION_STOP_PLAYER = "com.notifysplit.app.action.PLAYER_STOP"
        const val ACTION_PREVIOUS = "com.notifysplit.app.action.PLAYER_PREVIOUS"
        const val ACTION_NEXT = "com.notifysplit.app.action.PLAYER_NEXT"
        const val ACTION_PLAY = "com.notifysplit.app.action.PLAYER_PLAY"
        const val ACTION_PAUSE = "com.notifysplit.app.action.PLAYER_PAUSE"

        private const val TAG = "PlayerService"
        private const val STATE_FILE = "player_state.json"

        private val _state = MutableStateFlow(PlayerState())
        val state: StateFlow<PlayerState> = _state.asStateFlow()

        fun isActive(): Boolean = _state.value.isActive

        fun start(
            context: Context,
            chunks: List<String>,
            titleTemplate: String,
            bodyPrefix: String,
            bodySuffix: String,
            selectedIndex: Int = 0
        ) {
            saveState(
                context = context,
                state = PlayerState(
                    chunks = chunks,
                    total = chunks.size,
                    selectedIndex = selectedIndex.coerceIn(0, (chunks.size - 1).coerceAtLeast(0)),
                    titleTemplate = titleTemplate,
                    bodyPrefix = bodyPrefix,
                    bodySuffix = bodySuffix,
                    isActive = true
                )
            )
            val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_START_PLAYER }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_STOP_PLAYER }
            context.startService(intent)
        }

        fun previous(context: Context) {
            val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_PREVIOUS }
            context.startService(intent)
        }

        fun next(context: Context) {
            val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_NEXT }
            context.startService(intent)
        }

        fun play(context: Context) {
            val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_PLAY }
            context.startService(intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun updateChunks(
            context: Context,
            chunks: List<String>,
            titleTemplate: String,
            bodyPrefix: String,
            bodySuffix: String
        ) {
            val current = _state.value
            val newIndex = if (current.isActive) {
                current.selectedIndex.coerceIn(0, (chunks.size - 1).coerceAtLeast(0))
            } else 0
            val newState = current.copy(
                chunks = chunks,
                total = chunks.size,
                selectedIndex = newIndex,
                titleTemplate = titleTemplate,
                bodyPrefix = bodyPrefix,
                bodySuffix = bodySuffix
            )
            _state.value = newState
            if (newState.isActive) {
                saveState(context, newState)
                // Refresh notification if running.
                val intent = Intent(context, PlayerService::class.java).apply { action = ACTION_REFRESH }
                context.startService(intent)
            }
        }

        const val ACTION_REFRESH = "com.notifysplit.app.action.PLAYER_REFRESH"

        private fun saveState(context: Context, state: PlayerState) {
            val dir = File(context.filesDir, "state").apply { mkdirs() }
            val file = File(dir, STATE_FILE)
            val obj = JSONObject().apply {
                put("chunks", JSONArray(state.chunks))
                put("total", state.total)
                put("selectedIndex", state.selectedIndex)
                put("titleTemplate", state.titleTemplate)
                put("bodyPrefix", state.bodyPrefix)
                put("bodySuffix", state.bodySuffix)
                put("isActive", state.isActive)
                put("lastSentIndex", state.lastSentIndex)
            }
            file.writeText(obj.toString())
        }

        private fun loadState(context: Context): PlayerState? {
            val file = File(File(context.filesDir, "state"), STATE_FILE)
            if (!file.exists()) return null
            return try {
                val obj = JSONObject(file.readText())
                val chunksArr = obj.optJSONArray("chunks") ?: JSONArray()
                val chunks = mutableListOf<String>()
                for (i in 0 until chunksArr.length()) chunks.add(chunksArr.optString(i, ""))
                PlayerState(
                    chunks = chunks,
                    total = obj.optInt("total", chunks.size),
                    selectedIndex = obj.optInt("selectedIndex", 0),
                    titleTemplate = obj.optString("titleTemplate", "Part {n}/{total}"),
                    bodyPrefix = obj.optString("bodyPrefix", ""),
                    bodySuffix = obj.optString("bodySuffix", ""),
                    isActive = obj.optBoolean("isActive", false),
                    lastSentIndex = obj.optInt("lastSentIndex", -1)
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load player state", e)
                null
            }
        }

        private fun clearState(context: Context) {
            val file = File(File(context.filesDir, "state"), STATE_FILE)
            if (file.exists()) file.delete()
        }
    }

    private var mediaSession: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        initMediaSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START_PLAYER -> handleStart()
            ACTION_STOP_PLAYER -> handleStop()
            ACTION_PREVIOUS -> handlePrevious()
            ACTION_NEXT -> handleNext()
            ACTION_PLAY -> handleSendCurrent() // per user spec: play sends chunk
            ACTION_PAUSE -> handleSendCurrent() // per user spec: pause sends chunk
            ACTION_REFRESH -> handleRefresh()
            else -> handleStart() // restore if restarted
        }
        return START_STICKY
    }

    private fun handleStart() {
        val loaded = loadState(this)
        if (loaded == null || loaded.chunks.isEmpty()) {
            // Must call startForeground before stopping when started via startForegroundService.
            showMinimalForeground()
            stopSelfCleanly()
            return
        }
        val safeIndex = loaded.selectedIndex.coerceIn(0, (loaded.chunks.size - 1).coerceAtLeast(0))
        val active = loaded.copy(isActive = true, selectedIndex = safeIndex, total = loaded.chunks.size)
        _state.value = active
        saveState(this, active)
        startForegroundWithPlayer(active)
        updatePlaybackState(active)
    }

    private fun handleRefresh() {
        val s = _state.value
        if (!s.isActive) {
            // try load
            val loaded = loadState(this)
            if (loaded == null || !loaded.isActive || loaded.chunks.isEmpty()) {
                return
            }
            _state.value = loaded
            startForegroundWithPlayer(loaded)
            updatePlaybackState(loaded)
            return
        }
        if (s.chunks.isEmpty()) {
            stopSelfCleanly()
            return
        }
        startForegroundWithPlayer(s)
        updatePlaybackState(s)
    }

    private fun handlePrevious() {
        val s = ensureLoaded() ?: return
        if (s.chunks.isEmpty()) return
        val newIndex = (s.selectedIndex - 1).coerceIn(0, s.chunks.lastIndex)
        val next = s.copy(selectedIndex = newIndex)
        _state.value = next
        saveState(this, next)
        startForegroundWithPlayer(next)
        updatePlaybackState(next)
    }

    private fun handleNext() {
        val s = ensureLoaded() ?: return
        if (s.chunks.isEmpty()) return
        val newIndex = (s.selectedIndex + 1).coerceIn(0, s.chunks.lastIndex)
        val next = s.copy(selectedIndex = newIndex)
        _state.value = next
        saveState(this, next)
        startForegroundWithPlayer(next)
        updatePlaybackState(next)
    }

    private fun handleSendCurrent() {
        val s = ensureLoaded() ?: return
        if (s.chunks.isEmpty()) return
        val idx = s.selectedIndex.coerceIn(0, s.chunks.lastIndex)
        val chunk = s.chunks[idx]
        val number = idx + 1
        val total = s.total.coerceAtLeast(s.chunks.size)
        val title = renderTitle(s.titleTemplate, number, total)
        val body = renderBody(chunk, s.bodyPrefix, s.bodySuffix)

        NotificationHelper.postChunkNotification(
            context = this,
            index = number,
            total = total,
            title = title,
            body = body
        )

        try {
            HistoryStore(this).append(
                SendLogEntry(
                    timestamp = System.currentTimeMillis(),
                    title = title,
                    body = body,
                    index = number,
                    total = total,
                    mode = "player"
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to write history", e)
        }

        val updated = s.copy(lastSentIndex = idx)
        _state.value = updated
        saveState(this, updated)
        startForegroundWithPlayer(updated)
        updatePlaybackState(updated, sentFlash = true)
    }

    private fun handleStop() {
        stopSelfCleanly()
    }

    private fun showMinimalForeground() {
        try {
            val session = mediaSession ?: return
            val notification = NotificationHelper.buildPlayerNotification(
                context = this,
                chunkNumber = 0,
                total = 0,
                chunkPreview = "No chunks",
                isPlayingState = false,
                mediaSessionToken = session.sessionToken
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationHelper.PLAYER_NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
                )
            } else {
                startForeground(NotificationHelper.PLAYER_NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
        }
    }

    private fun ensureLoaded(): PlayerState? {
        val current = _state.value
        if (current.isActive && current.chunks.isNotEmpty()) return current
        val loaded = loadState(this)
        if (loaded != null && loaded.chunks.isNotEmpty()) {
            val active = loaded.copy(isActive = true)
            _state.value = active
            return active
        }
        showMinimalForeground()
        stopSelfCleanly()
        return null
    }

    private fun initMediaSession() {
        val session = MediaSession(this, "NotifySplitPlayer")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                handleSendCurrent()
            }

            override fun onPause() {
                handleSendCurrent()
            }

            override fun onSkipToNext() {
                handleNext()
            }

            override fun onSkipToPrevious() {
                handlePrevious()
            }

            override fun onStop() {
                handleStop()
            }
        })
        session.isActive = true
        mediaSession = session
    }

    private fun updatePlaybackState(state: PlayerState, sentFlash: Boolean = false) {
        val session = mediaSession ?: return
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_STOP

        // We use STATE_PLAYING/STATE_PAUSED just to make controls look "alive" on devices.
        // Both play and pause send the current chunk by user request.
        val playbackState = if (sentFlash) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val builder = PlaybackState.Builder()
            .setActions(actions)
            .setState(playbackState, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 0f)

        session.setPlaybackState(builder.build())

        val metadata = android.media.MediaMetadata.Builder()
            .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, "${state.selectedIndex + 1} / ${state.total.coerceAtLeast(state.chunks.size)}")
            .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, currentChunkPreview(state))
            .putString(android.media.MediaMetadata.METADATA_KEY_ALBUM, "Notify Split")
            .putLong(android.media.MediaMetadata.METADATA_KEY_TRACK_NUMBER, (state.selectedIndex + 1).toLong())
            .putLong(android.media.MediaMetadata.METADATA_KEY_NUM_TRACKS, state.total.coerceAtLeast(state.chunks.size).toLong())
            .build()
        session.setMetadata(metadata)
    }

    private fun currentChunkPreview(state: PlayerState): String {
        val chunk = state.chunks.getOrNull(state.selectedIndex) ?: return "No chunk"
        val oneLine = chunk.replace("\n", " ").trim()
        return if (oneLine.length > 80) oneLine.take(77) + "..." else oneLine
    }

    private fun startForegroundWithPlayer(state: PlayerState) {
        val session = mediaSession ?: return
        val chunkNumber = state.selectedIndex + 1
        val total = state.total.coerceAtLeast(state.chunks.size)
        val notification = NotificationHelper.buildPlayerNotification(
            context = this,
            chunkNumber = chunkNumber,
            total = total,
            chunkPreview = currentChunkPreview(state),
            isPlayingState = false,
            mediaSessionToken = session.sessionToken
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Use specialUse FGS (declared in manifest) - no mediaPlayback type needed since we don't play audio.
            startForeground(
                NotificationHelper.PLAYER_NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
            )
        } else {
            startForeground(NotificationHelper.PLAYER_NOTIFICATION_ID, notification)
        }
    }

    private fun stopSelfCleanly() {
        val current = _state.value
        _state.value = current.copy(isActive = false)
        clearState(this)
        try {
            mediaSession?.isActive = false
            mediaSession?.release()
        } catch (_: Exception) {
        }
        mediaSession = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        NotificationHelper.cancelPlayerNotification(this)
        stopSelf()
    }

    override fun onDestroy() {
        try {
            mediaSession?.release()
        } catch (_: Exception) {
        }
        mediaSession = null
        super.onDestroy()
    }
}
