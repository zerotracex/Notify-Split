package com.notifysplit.app.notif

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.notifysplit.app.data.DripState
import com.notifysplit.app.data.HistoryStore
import com.notifysplit.app.data.SendLogEntry
import com.notifysplit.app.data.renderBody
import com.notifysplit.app.data.renderTitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DripService : Service() {

    companion object {
        const val ACTION_START = "com.notifysplit.app.action.DRIP_START"
        const val ACTION_PAUSE = "com.notifysplit.app.action.DRIP_PAUSE"
        const val ACTION_RESUME = "com.notifysplit.app.action.DRIP_RESUME"
        const val ACTION_STOP = "com.notifysplit.app.action.DRIP_STOP"
        const val ACTION_SKIP_NEXT = "com.notifysplit.app.action.DRIP_SKIP_NEXT"
        const val ACTION_CHUNK_DISMISSED = "com.notifysplit.app.action.CHUNK_DISMISSED"
        const val EXTRA_CHUNK_INDEX = "extra_chunk_index"

        private const val TAG = "DripService"
        private const val JOB_FILE = "drip_job.json"

        const val MODE_DRIP = "DRIP"
        const val MODE_AUTO_DISMISS = "AUTO_DISMISS"

        private val _state = MutableStateFlow(DripState())
        val state: StateFlow<DripState> = _state.asStateFlow()

        fun isRunning(): Boolean = _state.value.isRunning

        fun start(context: Context) {
            val intent = Intent(context, DripService::class.java).apply { action = ACTION_START }
            context.startForegroundService(intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, DripService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, DripService::class.java).apply { action = ACTION_RESUME }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, DripService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun skipNext(context: Context) {
            val intent = Intent(context, DripService::class.java).apply { action = ACTION_SKIP_NEXT }
            context.startService(intent)
        }

        fun saveJob(
            context: Context,
            chunks: List<String>,
            titleTemplate: String,
            bodyPrefix: String,
            bodySuffix: String,
            intervalMs: Long,
            startDelayMs: Long = 0L,
            showCompletionNotification: Boolean = false,
            deliveryMode: String = MODE_DRIP,
            batchSize: Int = 1
        ) {
            val dir = File(context.filesDir, "state").apply { mkdirs() }
            val file = File(dir, JOB_FILE)
            val obj = JSONObject().apply {
                put("chunks", JSONArray(chunks))
                put("titleTemplate", titleTemplate)
                put("bodyPrefix", bodyPrefix)
                put("bodySuffix", bodySuffix)
                put("intervalMs", intervalMs)
                put("nextIndex", 0)
                put("startDelayMs", startDelayMs)
                put("waitRemainingMs", startDelayMs)
                put("showCompletionNotification", showCompletionNotification)
                put("deliveryMode", deliveryMode)
                put("batchSize", batchSize.coerceAtLeast(1))
                put("outstandingIndices", JSONArray())
            }
            file.writeText(obj.toString())
        }

        private fun loadJob(context: Context): DripState? {
            val file = File(File(context.filesDir, "state"), JOB_FILE)
            if (!file.exists()) return null
            return try {
                val obj = JSONObject(file.readText())
                val chunksArr = obj.getJSONArray("chunks")
                val chunks = mutableListOf<String>()
                for (i in 0 until chunksArr.length()) {
                    chunks.add(chunksArr.getString(i))
                }
                val waitRemainingMs = obj.optLong("waitRemainingMs", 0L).coerceAtLeast(0L)
                val outArr = obj.optJSONArray("outstandingIndices") ?: JSONArray()
                val outstanding = mutableSetOf<Int>()
                for (i in 0 until outArr.length()) outstanding.add(outArr.optInt(i, -1))
                outstanding.remove(-1)
                DripState(
                    chunks = chunks,
                    nextIndex = obj.optInt("nextIndex", 0),
                    total = chunks.size,
                    titleTemplate = obj.optString("titleTemplate", "Part {n}/{total}"),
                    bodyPrefix = obj.optString("bodyPrefix", ""),
                    bodySuffix = obj.optString("bodySuffix", ""),
                    intervalMs = obj.optLong("intervalMs", 30_000L),
                    isPaused = false,
                    isRunning = false,
                    isWaitingToStart = waitRemainingMs > 0L,
                    startAtEpochMs = 0L,
                    waitRemainingMs = waitRemainingMs,
                    showCompletionNotification = obj.optBoolean("showCompletionNotification", false),
                    deliveryMode = obj.optString("deliveryMode", MODE_DRIP),
                    batchSize = obj.optInt("batchSize", 1).coerceAtLeast(1),
                    outstandingIndices = outstanding
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load drip job", e)
                null
            }
        }

        private fun saveProgress(context: Context, state: DripState) {
            val dir = File(context.filesDir, "state").apply { mkdirs() }
            val file = File(dir, JOB_FILE)
            val obj = JSONObject().apply {
                put("chunks", JSONArray(state.chunks))
                put("titleTemplate", state.titleTemplate)
                put("bodyPrefix", state.bodyPrefix)
                put("bodySuffix", state.bodySuffix)
                put("intervalMs", state.intervalMs)
                put("nextIndex", state.nextIndex)
                put("startDelayMs", state.waitRemainingMs)
                put("waitRemainingMs", state.waitRemainingMs)
                put("showCompletionNotification", state.showCompletionNotification)
                put("deliveryMode", state.deliveryMode)
                put("batchSize", state.batchSize)
                put("outstandingIndices", JSONArray(state.outstandingIndices.toList()))
            }
            file.writeText(obj.toString())
        }

        fun clearJob(context: Context) {
            val file = File(File(context.filesDir, "state"), JOB_FILE)
            if (file.exists()) file.delete()
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private val deliveryMutex = Mutex()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForeground()

        when (intent?.action) {
            ACTION_START -> handleStart()
            ACTION_PAUSE -> handlePause()
            ACTION_RESUME -> handleResume()
            ACTION_STOP -> handleStop()
            ACTION_SKIP_NEXT -> handleSkipNext()
            ACTION_CHUNK_DISMISSED -> {
                val idx = intent.getIntExtra(EXTRA_CHUNK_INDEX, -1)
                if (idx >= 0) handleChunkDismissed(idx)
            }
            else -> {
                val job = loadJob(this)
                if (job != null && (job.nextIndex < job.total || (job.deliveryMode == MODE_AUTO_DISMISS && job.outstandingIndices.isNotEmpty()))) {
                    val waitMs = job.waitRemainingMs.coerceAtLeast(0L)
                    _state.value = job.copy(
                        isRunning = true,
                        isPaused = false,
                        isWaitingToStart = waitMs > 0L,
                        waitRemainingMs = waitMs,
                        startAtEpochMs = if (waitMs > 0L) System.currentTimeMillis() + waitMs else 0L
                    )
                    reconcileOutstandingIfNeeded()
                    startForegroundWithStatus()
                    if (_state.value.deliveryMode == MODE_AUTO_DISMISS) {
                        startAutoModeIfReady()
                    } else {
                        startTicker()
                    }
                } else {
                    stopSelfCleanly()
                }
            }
        }
        return START_STICKY
    }

    private fun handleStart() {
        val job = loadJob(this)
        if (job == null || job.chunks.isEmpty()) {
            stopSelfCleanly()
            return
        }
        val startIndex = job.nextIndex.coerceIn(0, job.chunks.size)
        if (startIndex >= job.chunks.size) {
            stopSelfCleanly()
            return
        }
        val waitMs = job.waitRemainingMs.coerceAtLeast(0L)
        _state.value = job.copy(
            nextIndex = startIndex,
            total = job.chunks.size,
            isRunning = true,
            isPaused = false,
            isWaitingToStart = waitMs > 0L,
            startAtEpochMs = if (waitMs > 0L) System.currentTimeMillis() + waitMs else 0L,
            waitRemainingMs = waitMs
        )
        startForegroundWithStatus()
        if (_state.value.deliveryMode == MODE_AUTO_DISMISS) {
            startAutoModeIfReady()
        } else {
            startTicker()
        }
    }

    private fun handlePause() {
        val current = _state.value
        if (!current.isRunning || current.isPaused) return
        tickerJob?.cancel()
        tickerJob = null
        val remainingWait = if (current.isWaitingToStart && current.startAtEpochMs > 0L) {
            (current.startAtEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
        } else {
            0L
        }
        val paused = current.copy(
            isPaused = true,
            waitRemainingMs = if (current.isWaitingToStart) remainingWait else 0L,
            startAtEpochMs = 0L
        )
        _state.value = paused
        saveProgress(this, paused)
        updateForegroundStatus()
    }

    private fun handleResume() {
        val current = _state.value
        if (!current.isRunning || !current.isPaused) return
        val resumed = if (current.isWaitingToStart && current.waitRemainingMs > 0L) {
            current.copy(
                isPaused = false,
                startAtEpochMs = System.currentTimeMillis() + current.waitRemainingMs
            )
        } else {
            current.copy(isPaused = false, isWaitingToStart = false, startAtEpochMs = 0L, waitRemainingMs = 0L)
        }
        _state.value = resumed
        saveProgress(this, resumed)
        updateForegroundStatus()
        if (resumed.deliveryMode == MODE_AUTO_DISMISS) {
            startAutoModeIfReady()
        } else {
            startTicker()
        }
    }

    private fun handleStop() {
        stopSelfCleanly()
    }

    private fun handleSkipNext() {
        val current = _state.value
        if (!current.isRunning) return
        if (current.isWaitingToStart) {
            // Skip the wait and start delivering now.
            tickerJob?.cancel()
            tickerJob = null
            val next = current.copy(
                isWaitingToStart = false,
                waitRemainingMs = 0L,
                startAtEpochMs = 0L,
                isPaused = false
            )
            _state.value = next
            saveProgress(this, next)
            updateForegroundStatus()
            if (next.deliveryMode == MODE_AUTO_DISMISS) {
                startAutoModeIfReady()
            } else {
                startTicker()
            }
            return
        }
        scope.launch {
            if (_state.value.deliveryMode == MODE_AUTO_DISMISS) {
                // Send next batch now (ignore remaining outstanding for trigger purposes).
                val s = _state.value
                _state.value = s.copy(outstandingIndices = emptySet(), isPaused = false)
                saveProgress(this@DripService, _state.value)
                deliverAutoBatch()
            } else {
                deliverNext()
                val after = _state.value
                if (after.isRunning && !after.isPaused && tickerJob?.isActive != true) {
                    startTicker()
                }
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            val initial = _state.value
            if (!initial.isRunning || initial.isPaused) return@launch

            // Waiting phase (start delay / scheduled start)
            if (initial.isWaitingToStart) {
                var remaining = initial.waitRemainingMs.coerceAtLeast(0L)
                while (remaining > 0L) {
                    val s = _state.value
                    if (!s.isRunning || s.isPaused) return@launch
                    val step = minOf(1000L, remaining)
                    delay(step)
                    remaining -= step
                    val tickState = _state.value
                    if (!tickState.isRunning || tickState.isPaused) return@launch
                    val waitingState = tickState.copy(
                        waitRemainingMs = remaining,
                        startAtEpochMs = System.currentTimeMillis() + remaining
                    )
                    _state.value = waitingState
                    if (remaining % 5000L < 1000L || remaining <= 0L) {
                        saveProgress(this@DripService, waitingState)
                    }
                    updateForegroundStatus()
                }
                val afterWait = _state.value
                if (!afterWait.isRunning || afterWait.isPaused) return@launch
                _state.value = afterWait.copy(
                    isWaitingToStart = false,
                    waitRemainingMs = 0L,
                    startAtEpochMs = 0L
                )
                saveProgress(this@DripService, _state.value)
                updateForegroundStatus()
                deliverNext()
            } else if (initial.nextIndex == 0) {
                // Fresh start: send first immediately.
                deliverNext()
            } else {
                // Resume mid-run: wait one interval before next delivery.
            }

            while (true) {
                val s = _state.value
                if (!s.isRunning || s.isPaused) break
                if (s.nextIndex >= s.total) {
                    finishDeliveryInternal()
                    break
                }
                delay(s.intervalMs.coerceAtLeast(1_000L))
                val afterDelay = _state.value
                if (!afterDelay.isRunning || afterDelay.isPaused) break
                if (afterDelay.nextIndex >= afterDelay.total) {
                    finishDeliveryInternal()
                    break
                }
                deliverNext()
            }
        }
    }

    private fun startAutoModeIfReady() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            val initial = _state.value
            if (!initial.isRunning || initial.isPaused) return@launch
            if (initial.deliveryMode != MODE_AUTO_DISMISS) return@launch

            // Waiting phase (start delay / scheduled start)
            if (initial.isWaitingToStart) {
                var remaining = initial.waitRemainingMs.coerceAtLeast(0L)
                while (remaining > 0L) {
                    val s = _state.value
                    if (!s.isRunning || s.isPaused) return@launch
                    val step = minOf(1000L, remaining)
                    delay(step)
                    remaining -= step
                    val tickState = _state.value
                    if (!tickState.isRunning || tickState.isPaused) return@launch
                    val waitingState = tickState.copy(
                        waitRemainingMs = remaining,
                        startAtEpochMs = System.currentTimeMillis() + remaining
                    )
                    _state.value = waitingState
                    if (remaining % 5000L < 1000L || remaining <= 0L) {
                        saveProgress(this@DripService, waitingState)
                    }
                    updateForegroundStatus()
                }
                val afterWait = _state.value
                if (!afterWait.isRunning || afterWait.isPaused) return@launch
                _state.value = afterWait.copy(
                    isWaitingToStart = false,
                    waitRemainingMs = 0L,
                    startAtEpochMs = 0L
                )
                saveProgress(this@DripService, _state.value)
                updateForegroundStatus()
            }

            val s = _state.value
            if (!s.isRunning || s.isPaused) return@launch

            // If there are no outstanding notifications (fresh start or all cleared), send next batch.
            if (s.outstandingIndices.isEmpty()) {
                if (s.nextIndex >= s.total) {
                    finishDeliveryInternal()
                } else {
                    deliverAutoBatch()
                }
            } else {
                // There are outstanding notifications; wait for dismiss callbacks.
                // Reconcile in case some were dismissed while service was dead.
                reconcileOutstandingIfNeeded()
                val after = _state.value
                if (after.isRunning && !after.isPaused && after.outstandingIndices.isEmpty()) {
                    if (after.nextIndex >= after.total) {
                        finishDeliveryInternal()
                    } else {
                        deliverAutoBatch()
                    }
                } else {
                    updateForegroundStatus()
                }
            }
        }
    }

    private fun handleChunkDismissed(chunkIndex: Int) {
        scope.launch {
            deliveryMutex.withLock {
                val current = _state.value
                if (!current.isRunning || current.deliveryMode != MODE_AUTO_DISMISS) return@withLock
                if (!current.outstandingIndices.contains(chunkIndex)) return@withLock

                val newOutstanding = current.outstandingIndices - chunkIndex
                val newState = current.copy(outstandingIndices = newOutstanding)
                _state.value = newState
                saveProgress(this@DripService, newState)
                updateForegroundStatus()

                if (newOutstanding.isEmpty() && !newState.isPaused && !newState.isWaitingToStart) {
                    if (newState.nextIndex >= newState.total) {
                        finishDeliveryInternal()
                    } else {
                        // Trigger next batch (outside lock would be nicer, but we call deliverAutoBatch which locks).
                        // We'll schedule it.
                        scope.launch { deliverAutoBatch() }
                    }
                }
            }
        }
    }

    private fun reconcileOutstandingIfNeeded() {
        val current = _state.value
        if (!current.isRunning || current.deliveryMode != MODE_AUTO_DISMISS) return
        if (current.outstandingIndices.isEmpty()) return
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val activeIds = manager.activeNotifications
                .map { it.id }
                .toSet()
            val stillOutstanding = current.outstandingIndices.filter { idx ->
                activeIds.contains(NotificationHelper.chunkNotificationId(idx + 1))
            }.toSet()
            if (stillOutstanding.size != current.outstandingIndices.size) {
                val newState = current.copy(outstandingIndices = stillOutstanding)
                _state.value = newState
                saveProgress(this, newState)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to reconcile outstanding notifications", e)
        }
    }

    private suspend fun deliverAutoBatch() {
        deliveryMutex.withLock {
            val current = _state.value
            if (!current.isRunning || current.isPaused) return
            if (current.deliveryMode != MODE_AUTO_DISMISS) return
            if (current.isWaitingToStart) return
            if (current.nextIndex >= current.total) {
                finishDeliveryInternal()
                return
            }
            // If there is still an outstanding batch, don't send another.
            if (current.outstandingIndices.isNotEmpty()) return

            val batchSize = current.batchSize.coerceAtLeast(1)
            val endExclusive = minOf(current.nextIndex + batchSize, current.total)
            val batchIndices = (current.nextIndex until endExclusive).toSet()

            // Mark outstanding up front so dismiss callbacks during posting are not lost.
            val preState = current.copy(
                outstandingIndices = batchIndices,
                nextIndex = endExclusive,
                isWaitingToStart = false,
                waitRemainingMs = 0L,
                startAtEpochMs = 0L
            )
            _state.value = preState
            saveProgress(this@DripService, preState)
            updateForegroundStatus()

            for (i in current.nextIndex until endExclusive) {
                // If stopped/paused mid-batch, still leave outstanding tracking consistent.
                val live = _state.value
                if (!live.isRunning) return

                val chunk = live.chunks[i]
                val number = i + 1
                val title = renderTitle(live.titleTemplate, number, live.total)
                val body = renderBody(chunk, live.bodyPrefix, live.bodySuffix)
                val deleteIntent = NotificationHelper.deleteIntentForChunk(this@DripService, i)

                NotificationHelper.postChunkNotification(
                    context = this@DripService,
                    index = number,
                    total = live.total,
                    title = title,
                    body = body,
                    deleteIntent = deleteIntent
                )

                try {
                    HistoryStore(this@DripService).append(
                        SendLogEntry(
                            timestamp = System.currentTimeMillis(),
                            title = title,
                            body = body,
                            index = number,
                            total = live.total,
                            mode = "auto"
                        )
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to write history", e)
                }

                if (i < endExclusive - 1) {
                    delay(250) // small spacing between batch notifications
                }
            }

            // Reconcile in case some were dismissed while we were posting.
            val afterPost = _state.value
            if (!afterPost.isRunning || afterPost.deliveryMode != MODE_AUTO_DISMISS) return
            reconcileOutstandingIfNeeded()
            val reconciled = _state.value
            if (reconciled.isRunning && !reconciled.isPaused && reconciled.outstandingIndices.isEmpty()) {
                if (reconciled.nextIndex >= reconciled.total) {
                    finishDeliveryInternal()
                } else {
                    // Next batch will be triggered by a follow-up call; schedule it.
                    scope.launch { deliverAutoBatch() }
                }
            }
        }
    }

    private suspend fun deliverNext() {
        deliveryMutex.withLock {
            val current = _state.value
            if (!current.isRunning) return
            if (current.nextIndex >= current.total) {
                finishDeliveryInternal()
                return
            }

            val index = current.nextIndex
            val chunk = current.chunks[index]
            val number = index + 1
            val title = renderTitle(current.titleTemplate, number, current.total)
            val body = renderBody(chunk, current.bodyPrefix, current.bodySuffix)

            NotificationHelper.postChunkNotification(
                context = this@DripService,
                index = number,
                total = current.total,
                title = title,
                body = body
            )

            try {
                HistoryStore(this@DripService).append(
                    SendLogEntry(
                        timestamp = System.currentTimeMillis(),
                        title = title,
                        body = body,
                        index = number,
                        total = current.total,
                        mode = "drip"
                    )
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to write history", e)
            }

            val newIndex = index + 1
            val newState = current.copy(
                nextIndex = newIndex,
                isWaitingToStart = false,
                waitRemainingMs = 0L,
                startAtEpochMs = 0L
            )
            _state.value = newState
            saveProgress(this@DripService, newState)

            if (newIndex >= newState.total) {
                finishDeliveryInternal()
            } else {
                updateForegroundStatus()
            }
        }
    }

    private fun finishDeliveryInternal() {
        val current = _state.value
        val total = current.total
        val showCompletion = current.showCompletionNotification
        clearJob(this)
        _state.value = DripState(isRunning = false, isPaused = false, nextIndex = total, total = total)
        tickerJob?.cancel()
        tickerJob = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        if (showCompletion) {
            NotificationHelper.postCompletionNotification(this, total)
        }
    }

    private fun stopSelfCleanly() {
        tickerJob?.cancel()
        tickerJob = null
        _state.value = DripState()
        clearJob(this)
        NotificationHelper.cancelDripStatus(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureForeground() {
        try {
            val s = _state.value
            val notification = NotificationHelper.buildDripStatusNotification(
                context = this,
                title = if (s.isRunning) statusTitle(s) else "Notify Split",
                text = if (s.isRunning) statusText(s) else "Preparing…",
                isPaused = s.isPaused,
                withActions = s.isRunning
            )
            startForegroundCompat(notification)
        } catch (e: Exception) {
            Log.e(TAG, "ensureForeground failed", e)
        }
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.DRIP_STATUS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.DRIP_STATUS_NOTIFICATION_ID, notification)
        }
    }

    private fun startForegroundWithStatus() {
        val s = _state.value
        val notification = NotificationHelper.buildDripStatusNotification(
            context = this,
            title = statusTitle(s),
            text = statusText(s),
            isPaused = s.isPaused
        )
        startForegroundCompat(notification)
    }

    private fun updateForegroundStatus() {
        val s = _state.value
        val notification = NotificationHelper.buildDripStatusNotification(
            context = this,
            title = statusTitle(s),
            text = statusText(s),
            isPaused = s.isPaused
        )
        startForegroundCompat(notification)
    }

    private fun statusTitle(state: DripState): String {
        val isAuto = state.deliveryMode == MODE_AUTO_DISMISS
        return when {
            state.isWaitingToStart && state.isPaused -> if (isAuto) "Auto paused (waiting to start)" else "Drip paused (waiting to start)"
            state.isWaitingToStart -> if (isAuto) "Auto starting soon" else "Drip starting soon"
            state.isPaused -> if (isAuto) "Auto paused" else "Drip paused"
            else -> if (isAuto) "Auto notify running" else "Drip running"
        }
    }

    private fun statusText(state: DripState): String {
        val sent = state.nextIndex.coerceAtMost(state.total)
        val remaining = (state.total - sent).coerceAtLeast(0)
        val intervalLabel = formatInterval(state.intervalMs)
        val isAuto = state.deliveryMode == MODE_AUTO_DISMISS
        return when {
            state.isWaitingToStart && state.isPaused -> {
                "Starts in ${formatDurationShort(state.waitRemainingMs)} · $remaining chunk${if (remaining == 1) "" else "s"} queued"
            }
            state.isWaitingToStart -> {
                if (isAuto) {
                    "Starts in ${formatDurationShort(state.waitRemainingMs)} · $remaining chunk${if (remaining == 1) "" else "s"} queued · batch ${state.batchSize}"
                } else {
                    "Starts in ${formatDurationShort(state.waitRemainingMs)} · $remaining chunk${if (remaining == 1) "" else "s"} queued · every $intervalLabel"
                }
            }
            state.isPaused -> {
                if (isAuto) {
                    "$sent/${state.total} sent · $remaining left · paused (batch ${state.batchSize})"
                } else {
                    "$sent/${state.total} sent · $remaining left · paused"
                }
            }
            else -> {
                if (isAuto) {
                    val waitingFor = state.outstandingIndices.size
                    val batchInfo = if (waitingFor > 0) "waiting for $waitingFor to be cleared" else "sending next batch"
                    "$sent/${state.total} sent · $remaining left · $batchInfo"
                } else {
                    "$sent/${state.total} sent · $remaining left · every $intervalLabel"
                }
            }
        }
    }

    private fun formatInterval(ms: Long): String {
        return formatDurationShort(ms)
    }

    private fun formatDurationShort(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return when {
            minutes <= 0 -> if (seconds == 1L) "1 second" else "$seconds seconds"
            seconds == 0L -> if (minutes == 1L) "1 minute" else "$minutes minutes"
            else -> "${minutes}m ${seconds}s"
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
