package com.notifysplit.app.ui

import android.Manifest
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.notifysplit.app.data.AppSettings
import com.notifysplit.app.data.Chunk
import com.notifysplit.app.data.DarkModeSetting
import com.notifysplit.app.data.DeliveryMode
import com.notifysplit.app.data.Draft
import com.notifysplit.app.data.DripStartMode
import com.notifysplit.app.data.IntervalUnit
import com.notifysplit.app.data.SendLogEntry
import com.notifysplit.app.data.SettingsPreset
import com.notifysplit.app.data.SplitMode
import com.notifysplit.app.ui.theme.MonoFont
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: UiState,
    onInputTextChange: (String) -> Unit,
    onReplaceFromClipboard: (String) -> Unit,
    onClearInput: () -> Unit,
    onImportText: (String, String?) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSaveSettings: () -> Unit,
    onResetDraftSettings: () -> Unit,
    onDismissSettingsOnboarding: () -> Unit,
    onDraftSplitMode: (SplitMode) -> Unit,
    onDraftCustomSeparator: (String) -> Unit,
    onDraftCharLimit: (Int) -> Unit,
    onDraftWordCount: (Int) -> Unit,
    onDraftDeliveryMode: (DeliveryMode) -> Unit,
    onDraftIntervalValue: (Int) -> Unit,
    onDraftIntervalUnit: (IntervalUnit) -> Unit,
    onDraftTitleTemplate: (String) -> Unit,
    onDraftBodyPrefix: (String) -> Unit,
    onDraftBodySuffix: (String) -> Unit,
    onDraftDarkMode: (DarkModeSetting) -> Unit,
    onDraftCollapseWhitespace: (Boolean) -> Unit,
    onDraftRemoveEmptyLines: (Boolean) -> Unit,
    onDraftJoinLines: (Boolean) -> Unit,
    onDraftJoinSeparator: (String) -> Unit,
    onDraftTrimChunkEdges: (Boolean) -> Unit,
    onDraftRemoveBulletMarkers: (Boolean) -> Unit,
    onDraftShowCompletionNotification: (Boolean) -> Unit,
    onDraftDripStartMode: (DripStartMode) -> Unit,
    onDraftDripStartDelayValue: (Int) -> Unit,
    onDraftDripStartDelayUnit: (IntervalUnit) -> Unit,
    onDraftDripStartHour: (Int) -> Unit,
    onDraftDripStartMinute: (Int) -> Unit,
    onDraftAutoBatchSize: (Int) -> Unit,
    onDraftAutoStartMode: (DripStartMode) -> Unit,
    onDraftAutoStartDelayValue: (Int) -> Unit,
    onDraftAutoStartDelayUnit: (IntervalUnit) -> Unit,
    onDraftAutoStartHour: (Int) -> Unit,
    onDraftAutoStartMinute: (Int) -> Unit,
    onDeleteChunk: (String) -> Unit,
    onToggleChunkEnabled: (String) -> Unit,
    onMoveChunkUp: (String) -> Unit,
    onMoveChunkDown: (String) -> Unit,
    onStartEditChunk: (String) -> Unit,
    onEditChunkTextChange: (String) -> Unit,
    onSaveEditChunk: () -> Unit,
    onCancelEditChunk: () -> Unit,
    onSendTest: () -> Unit,
    onSendAllNow: () -> Unit,
    onCancelSendAll: () -> Unit,
    onStartDrip: () -> Unit,
    onPauseDrip: () -> Unit,
    onResumeDrip: () -> Unit,
    onStopDrip: () -> Unit,
    onSkipNextDrip: () -> Unit,
    onStartAuto: () -> Unit,
    onPauseAuto: () -> Unit,
    onResumeAuto: () -> Unit,
    onStopAuto: () -> Unit,
    onSkipNextAutoBatch: () -> Unit,
    onSendNextManual: () -> Unit,
    onResetManual: () -> Unit,
    onStartPlayer: () -> Unit,
    onStopPlayer: () -> Unit,
    onPlayerPrevious: () -> Unit,
    onPlayerNext: () -> Unit,
    onPlayerSendCurrent: () -> Unit,
    onRefreshPermission: () -> Unit,
    onOpenDrafts: () -> Unit,
    onCloseDrafts: () -> Unit,
    onOpenSaveDraftDialog: () -> Unit,
    onCloseSaveDraftDialog: () -> Unit,
    onDraftNameChange: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onLoadDraft: (Draft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onCloseHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenPresetSaveDialog: () -> Unit,
    onClosePresetSaveDialog: () -> Unit,
    onPresetNameChange: (String) -> Unit,
    onSavePreset: () -> Unit,
    onLoadPreset: (SettingsPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onRefreshPermission()
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
                }
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrEmpty()) {
                    onImportText(text, name)
                }
            }.onFailure {
                // ignore; user can retry
            }
        }
    }

    LaunchedEffect(state.lastMessage) {
        val msg = state.lastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onMessageShown()
        }
    }

    LaunchedEffect(Unit) {
        onRefreshPermission()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Notify Split",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Split text into notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = "History",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (!state.hasNotificationPermission) {
                PermissionBanner(
                    onGrant = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onRefreshPermission()
                        }
                    }
                )
            }

            InputSection(
                text = state.inputText,
                onTextChange = onInputTextChange,
                onPaste = {
                    val clip = clipboard.getText()?.text
                    if (!clip.isNullOrEmpty()) {
                        onReplaceFromClipboard(clip)
                    }
                },
                onImport = { importLauncher.launch(arrayOf("text/plain", "text/*", "*/*")) },
                onClear = onClearInput,
                onSaveDraft = onOpenSaveDraftDialog,
                onOpenDrafts = onOpenDrafts
            )

            EstimateCard(
                state = state,
                onOpenSettings = onOpenSettings
            )

            SendSection(
                state = state,
                onSendTest = onSendTest,
                onSendAllNow = onSendAllNow,
                onCancelSendAll = onCancelSendAll,
                onStartDrip = onStartDrip,
                onPauseDrip = onPauseDrip,
                onResumeDrip = onResumeDrip,
                onStopDrip = onStopDrip,
                onSkipNextDrip = onSkipNextDrip,
                onStartAuto = onStartAuto,
                onPauseAuto = onPauseAuto,
                onResumeAuto = onResumeAuto,
                onStopAuto = onStopAuto,
                onSkipNextAutoBatch = onSkipNextAutoBatch,
                onSendNextManual = onSendNextManual,
                onResetManual = onResetManual
            )

            PlayerSection(
                state = state,
                onStartPlayer = onStartPlayer,
                onStopPlayer = onStopPlayer,
                onPrevious = onPlayerPrevious,
                onNext = onPlayerNext,
                onSendCurrent = onPlayerSendCurrent
            )

            ChunksSection(
                chunks = state.chunks,
                manualNextIndex = state.manualNextIndex,
                deliveryMode = state.settings.deliveryMode,
                onDeleteChunk = onDeleteChunk,
                onToggleChunkEnabled = onToggleChunkEnabled,
                onMoveChunkUp = onMoveChunkUp,
                onMoveChunkDown = onMoveChunkDown,
                onStartEditChunk = onStartEditChunk
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showSettingsDialog) {
        SettingsDialog(
            settings = state.draftSettings,
            presets = state.presets,
            onboardingSeen = state.settingsOnboardingSeen,
            onDismiss = onCloseSettings,
            onSave = onSaveSettings,
            onResetDefaults = onResetDraftSettings,
            onDismissOnboarding = onDismissSettingsOnboarding,
            onSplitMode = onDraftSplitMode,
            onCustomSeparator = onDraftCustomSeparator,
            onCharLimit = onDraftCharLimit,
            onWordCount = onDraftWordCount,
            onDeliveryMode = onDraftDeliveryMode,
            onIntervalValue = onDraftIntervalValue,
            onIntervalUnit = onDraftIntervalUnit,
            onTitleTemplate = onDraftTitleTemplate,
            onBodyPrefix = onDraftBodyPrefix,
            onBodySuffix = onDraftBodySuffix,
            onDarkMode = onDraftDarkMode,
            onCollapseWhitespace = onDraftCollapseWhitespace,
            onRemoveEmptyLines = onDraftRemoveEmptyLines,
            onJoinLines = onDraftJoinLines,
            onJoinSeparator = onDraftJoinSeparator,
            onTrimChunkEdges = onDraftTrimChunkEdges,
            onRemoveBulletMarkers = onDraftRemoveBulletMarkers,
            onShowCompletionNotification = onDraftShowCompletionNotification,
            onDripStartMode = onDraftDripStartMode,
            onDripStartDelayValue = onDraftDripStartDelayValue,
            onDripStartDelayUnit = onDraftDripStartDelayUnit,
            onDripStartHour = onDraftDripStartHour,
            onDripStartMinute = onDraftDripStartMinute,
            onAutoBatchSize = onDraftAutoBatchSize,
            onAutoStartMode = onDraftAutoStartMode,
            onAutoStartDelayValue = onDraftAutoStartDelayValue,
            onAutoStartDelayUnit = onDraftAutoStartDelayUnit,
            onAutoStartHour = onDraftAutoStartHour,
            onAutoStartMinute = onDraftAutoStartMinute,
            onOpenPresetSaveDialog = onOpenPresetSaveDialog,
            onLoadPreset = onLoadPreset,
            onDeletePreset = onDeletePreset
        )
    }

    if (state.editingChunkId != null) {
        EditChunkDialog(
            text = state.editingChunkText,
            onTextChange = onEditChunkTextChange,
            onDismiss = onCancelEditChunk,
            onSave = onSaveEditChunk
        )
    }

    if (state.showSaveDraftDialog) {
        SaveDraftDialog(
            name = state.draftNameInput,
            onNameChange = onDraftNameChange,
            onDismiss = onCloseSaveDraftDialog,
            onSave = onSaveDraft
        )
    }

    if (state.showDraftsSheet) {
        DraftsDialog(
            drafts = state.drafts,
            onDismiss = onCloseDrafts,
            onLoad = onLoadDraft,
            onDelete = onDeleteDraft
        )
    }

    if (state.showHistorySheet) {
        HistoryDialog(
            history = state.history,
            onDismiss = onCloseHistory,
            onClear = onClearHistory
        )
    }

    if (state.showPresetSaveDialog) {
        SavePresetDialog(
            name = state.presetNameInput,
            onNameChange = onPresetNameChange,
            onDismiss = onClosePresetSaveDialog,
            onSave = onSavePreset
        )
    }
}

@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    detail: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionBanner(onGrant: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Notifications are off",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Allow notifications so the chunks can be delivered.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onGrant,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Allow notifications")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InputSection(
    text: String,
    onTextChange: (String) -> Unit,
    onPaste: () -> Unit,
    onImport: () -> Unit,
    onClear: () -> Unit,
    onSaveDraft: () -> Unit,
    onOpenDrafts: () -> Unit
) {
    SectionCard {
        SectionLabel(
            title = "Text",
            detail = "Paste, type, or import the text you want to split."
        )

        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            placeholder = {
                Text(
                    "Paste text here",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            },
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions.Default
        )

        val chars = text.length
        val words = if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).size
        Text(
            text = "$chars characters · $words words",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(onClick = onPaste) {
                Icon(
                    Icons.Default.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Paste")
            }
            OutlinedButton(onClick = onImport) {
                Icon(
                    Icons.Default.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Import file")
            }
            OutlinedButton(onClick = onClear) {
                Text("Clear")
            }
            OutlinedButton(onClick = onSaveDraft) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Save draft")
            }
            TextButton(onClick = onOpenDrafts) {
                Text("Drafts")
            }
        }
    }
}

@Composable
private fun EstimateCard(
    state: UiState,
    onOpenSettings: () -> Unit
) {
    val settings = state.settings
    val total = state.chunks.size
    val enabled = state.chunks.count { it.enabled && it.text.isNotBlank() }
    val intervalMs = (settings.intervalValue.coerceAtLeast(1).toLong()) * settings.intervalUnit.multiplierMs
    val startDelayMs = computeDripStartDelayMs(settings)
    val dripTotalMs = if (enabled > 0) startDelayMs + ((enabled - 1).coerceAtLeast(0) * intervalMs) else 0L

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$enabled chunk${if (enabled == 1) "" else "s"} ready" +
                            if (total != enabled) " ($total total)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FilledTonalButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Settings")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SummaryLine(label = "Split", value = settings.splitMode.label)
            SummaryLine(label = "Delivery", value = deliverySummary(settings))
            if (settings.deliveryMode == DeliveryMode.DRIP && enabled > 0) {
                SummaryLine(label = "Estimate", value = formatDurationShort(dripTotalMs) + " total")
            }
            if (settings.deliveryMode == DeliveryMode.AUTO_DISMISS && enabled > 0) {
                val batchSize = settings.autoBatchSize.coerceAtLeast(1)
                val batches = ((enabled + batchSize - 1) / batchSize)
                SummaryLine(label = "Batches", value = "$batches batch${if (batches == 1) "" else "es"} of $batchSize")
            }
            if (settings.removeEmptyLines || settings.joinLines || settings.removeBulletMarkers || settings.collapseWhitespace) {
                SummaryLine(label = "Cleanup", value = cleanupSummary(settings))
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun deliverySummary(settings: AppSettings): String {
    return when (settings.deliveryMode) {
        DeliveryMode.ALL_AT_ONCE -> "All at once"
        DeliveryMode.MANUAL_NEXT -> "Manual (tap next)"
        DeliveryMode.DRIP -> {
            val interval = formatDurationShort((settings.intervalValue.coerceAtLeast(1).toLong()) * settings.intervalUnit.multiplierMs)
            val start = when (settings.dripStartMode) {
                DripStartMode.NOW -> "start now"
                DripStartMode.AFTER_DELAY -> "start after ${formatDurationShort((settings.dripStartDelayValue.coerceAtLeast(1).toLong()) * settings.dripStartDelayUnit.multiplierMs)}"
                DripStartMode.AT_TIME -> "start at %02d:%02d".format(settings.dripStartHour.coerceIn(0, 23), settings.dripStartMinute.coerceIn(0, 59))
            }
            "Drip every $interval · $start"
        }
        DeliveryMode.AUTO_DISMISS -> {
            val start = when (settings.autoStartMode) {
                DripStartMode.NOW -> "start now"
                DripStartMode.AFTER_DELAY -> "start after ${formatDurationShort((settings.autoStartDelayValue.coerceAtLeast(1).toLong()) * settings.autoStartDelayUnit.multiplierMs)}"
                DripStartMode.AT_TIME -> "start at %02d:%02d".format(settings.autoStartHour.coerceIn(0, 23), settings.autoStartMinute.coerceIn(0, 59))
            }
            "Auto on dismiss · batch of ${settings.autoBatchSize.coerceAtLeast(1)} · $start"
        }
    }
}

private fun cleanupSummary(settings: AppSettings): String {
    val parts = mutableListOf<String>()
    if (settings.removeEmptyLines) parts.add("remove empty lines")
    if (settings.joinLines) {
        val sep = when (settings.joinSeparator) {
            " " -> "space"
            "" -> "empty"
            "\n" -> "newline"
            else -> "\"${settings.joinSeparator}\""
        }
        parts.add("join lines ($sep)")
    }
    if (settings.collapseWhitespace) parts.add("collapse spaces")
    if (settings.removeBulletMarkers) parts.add("remove bullets")
    if (settings.trimChunkEdges) parts.add("trim edges")
    return parts.joinToString(" · ")
}

private fun computeDripStartDelayMs(settings: AppSettings): Long {
    return when (settings.dripStartMode) {
        DripStartMode.NOW -> 0L
        DripStartMode.AFTER_DELAY -> {
            (settings.dripStartDelayValue.coerceAtLeast(1).toLong()) * settings.dripStartDelayUnit.multiplierMs
        }
        DripStartMode.AT_TIME -> {
            val now = java.util.Calendar.getInstance()
            val target = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, settings.dripStartHour.coerceIn(0, 23))
                set(java.util.Calendar.MINUTE, settings.dripStartMinute.coerceIn(0, 59))
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) {
                    add(java.util.Calendar.DAY_OF_YEAR, 1)
                }
            }
            (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        }
    }
}

private fun computeAutoStartDelayMs(settings: AppSettings): Long {
    return when (settings.autoStartMode) {
        DripStartMode.NOW -> 0L
        DripStartMode.AFTER_DELAY -> {
            (settings.autoStartDelayValue.coerceAtLeast(1).toLong()) * settings.autoStartDelayUnit.multiplierMs
        }
        DripStartMode.AT_TIME -> {
            val now = java.util.Calendar.getInstance()
            val target = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, settings.autoStartHour.coerceIn(0, 23))
                set(java.util.Calendar.MINUTE, settings.autoStartMinute.coerceIn(0, 59))
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) {
                    add(java.util.Calendar.DAY_OF_YEAR, 1)
                }
            }
            (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        }
    }
}

private fun formatDurationShort(ms: Long): String {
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

@Composable
private fun SendSection(
    state: UiState,
    onSendTest: () -> Unit,
    onSendAllNow: () -> Unit,
    onCancelSendAll: () -> Unit,
    onStartDrip: () -> Unit,
    onPauseDrip: () -> Unit,
    onResumeDrip: () -> Unit,
    onStopDrip: () -> Unit,
    onSkipNextDrip: () -> Unit,
    onStartAuto: () -> Unit,
    onPauseAuto: () -> Unit,
    onResumeAuto: () -> Unit,
    onStopAuto: () -> Unit,
    onSkipNextAutoBatch: () -> Unit,
    onSendNextManual: () -> Unit,
    onResetManual: () -> Unit
) {
    val enabledCount = state.chunks.count { it.enabled && it.text.isNotBlank() }
    val drip = state.dripState

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            SectionLabel(
                title = "Send",
                detail = when (state.settings.deliveryMode) {
                    DeliveryMode.ALL_AT_ONCE -> "Send every enabled chunk as a notification."
                    DeliveryMode.DRIP -> "Deliver chunks on a timer."
                    DeliveryMode.MANUAL_NEXT -> "Send the next chunk when you’re ready."
                    DeliveryMode.AUTO_DISMISS -> "Send a batch now, then send the next batch when they’re cleared."
                }
            )
            TextButton(onClick = onSendTest) {
                Text("Test")
            }
        }

        val activeRunMode = if (drip.isRunning) drip.deliveryMode else null
        if (activeRunMode != null && activeRunMode != "" ) {
            // If a background run is active, show its controls even if settings mode differs.
            val showAuto = activeRunMode == com.notifysplit.app.notif.DripService.MODE_AUTO_DISMISS
            val showDrip = activeRunMode == com.notifysplit.app.notif.DripService.MODE_DRIP
            if (showDrip && state.settings.deliveryMode != DeliveryMode.DRIP) {
                StatusLine(text = "A drip run is active.", accent = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (drip.isPaused) {
                        FilledTonalButton(onClick = onResumeDrip) { Text("Resume drip") }
                    } else {
                        FilledTonalButton(onClick = onPauseDrip) { Text("Pause drip") }
                    }
                    OutlinedButton(onClick = onStopDrip) { Text("Stop") }
                }
            } else if (showAuto && state.settings.deliveryMode != DeliveryMode.AUTO_DISMISS) {
                StatusLine(text = "An auto-notify run is active.", accent = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (drip.isPaused) {
                        FilledTonalButton(onClick = onResumeAuto) { Text("Resume auto") }
                    } else {
                        FilledTonalButton(onClick = onPauseAuto) { Text("Pause auto") }
                    }
                    OutlinedButton(onClick = onStopAuto) { Text("Stop") }
                }
            }
        }

        when (state.settings.deliveryMode) {
            DeliveryMode.ALL_AT_ONCE -> {
                if (state.isSendingAll) {
                    StatusLine(
                        text = "Sending ${state.sendAllProgress} of ${state.sendAllTotal}",
                        accent = true
                    )
                    OutlinedButton(
                        onClick = onCancelSendAll,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Stop")
                    }
                } else {
                    Button(
                        onClick = onSendAllNow,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabledCount > 0,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send $enabledCount notification${if (enabledCount == 1) "" else "s"}")
                    }
                }
            }

            DeliveryMode.DRIP -> {
                val isDripRunning = drip.isRunning && drip.deliveryMode == com.notifysplit.app.notif.DripService.MODE_DRIP
                if (isDripRunning) {
                    val sent = drip.nextIndex.coerceAtMost(drip.total)
                    DripStatusBlock(
                        sent = sent,
                        total = drip.total,
                        isPaused = drip.isPaused,
                        isWaitingToStart = drip.isWaitingToStart,
                        waitRemainingMs = drip.waitRemainingMs,
                        intervalMs = drip.intervalMs
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (drip.isPaused) {
                            FilledTonalButton(
                                onClick = onResumeDrip,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Resume")
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onPauseDrip,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Pause")
                            }
                        }
                        OutlinedButton(
                            onClick = onSkipNextDrip,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (drip.isWaitingToStart) "Start now" else "Send next")
                        }
                    }

                    TextButton(
                        onClick = onStopDrip,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Stop drip")
                    }
                } else {
                    if (drip.deliveryMode == com.notifysplit.app.notif.DripService.MODE_DRIP && drip.total > 0 && drip.nextIndex >= drip.total) {
                        StatusLine(
                            text = "Finished · ${drip.total} notification${if (drip.total == 1) "" else "s"} sent",
                            accent = false
                        )
                    }
                    Button(
                        onClick = onStartDrip,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabledCount > 0,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start drip")
                    }
                    if (enabledCount > 0) {
                        val startDelayMs = computeDripStartDelayMs(state.settings)
                        val detail = if (startDelayMs > 0L) {
                            "$enabledCount chunk${if (enabledCount == 1) "" else "s"} ready · starts in ${formatDurationShort(startDelayMs)}"
                        } else {
                            "$enabledCount chunk${if (enabledCount == 1) "" else "s"} ready"
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            DeliveryMode.AUTO_DISMISS -> {
                val batchSize = state.settings.autoBatchSize.coerceAtLeast(1)
                val isAutoRunning = drip.isRunning && drip.deliveryMode == com.notifysplit.app.notif.DripService.MODE_AUTO_DISMISS
                val isAutoWaiting = isAutoRunning && drip.isWaitingToStart
                val isAutoPaused = isAutoRunning && drip.isPaused

                if (isAutoRunning) {
                    val sent = drip.nextIndex.coerceAtMost(drip.total)
                    val remaining = (drip.total - sent).coerceAtLeast(0)
                    val waitingForClear = drip.outstandingIndices.size

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (isAutoPaused) MaterialTheme.colorScheme.outline
                                            else MaterialTheme.colorScheme.primary
                                        )
                                )
                                Text(
                                    text = when {
                                        isAutoWaiting && isAutoPaused -> "Paused (waiting to start)"
                                        isAutoWaiting -> "Starting soon"
                                        isAutoPaused -> "Paused"
                                        waitingForClear > 0 -> "Waiting for dismiss"
                                        else -> "Running"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isAutoWaiting) {
                                Text(
                                    text = "Starts in ${formatDurationShort(drip.waitRemainingMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "$sent of ${drip.total} sent · $remaining left",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (waitingForClear > 0)
                                    "Waiting for $waitingForClear notification${if (waitingForClear == 1) "" else "s"} to be cleared · batch $batchSize"
                                else
                                    "Batch size: $batchSize",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isAutoPaused) {
                            FilledTonalButton(
                                onClick = onResumeAuto,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Resume")
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onPauseAuto,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Pause")
                            }
                        }
                        OutlinedButton(
                            onClick = onSkipNextAutoBatch,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAutoWaiting) "Start now" else "Next batch")
                        }
                    }

                    TextButton(
                        onClick = onStopAuto,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Stop auto")
                    }
                } else {
                    if (drip.deliveryMode == com.notifysplit.app.notif.DripService.MODE_AUTO_DISMISS && drip.total > 0 && drip.nextIndex >= drip.total && drip.outstandingIndices.isEmpty()) {
                        StatusLine(
                            text = "Finished · ${drip.total} notification${if (drip.total == 1) "" else "s"} sent",
                            accent = false
                        )
                    }
                    Button(
                        onClick = onStartAuto,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabledCount > 0,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start auto")
                    }
                    if (enabledCount > 0) {
                        val startDelayMs = computeAutoStartDelayMs(state.settings)
                        val detail = buildString {
                            append("$enabledCount chunk${if (enabledCount == 1) "" else "s"} ready · batch of $batchSize")
                            if (startDelayMs > 0L) append(" · starts in ${formatDurationShort(startDelayMs)}")
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            DeliveryMode.MANUAL_NEXT -> {
                val next = state.manualNextIndex
                val remaining = (enabledCount - next).coerceAtLeast(0)
                StatusLine(
                    text = "$next of $enabledCount sent · $remaining left",
                    accent = next in 1 until enabledCount
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSendNextManual,
                        modifier = Modifier.weight(1f),
                        enabled = enabledCount > 0 && next < enabledCount,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (next < enabledCount) "Send next" else "All sent")
                    }
                    OutlinedButton(
                        onClick = onResetManual,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset")
                    }
                }
            }
        }

        if (enabledCount == 0) {
            Text(
                text = "No chunks to send.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusLine(text: String, accent: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    if (accent) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline
                )
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (accent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DripStatusBlock(
    sent: Int,
    total: Int,
    isPaused: Boolean,
    isWaitingToStart: Boolean,
    waitRemainingMs: Long,
    intervalMs: Long
) {
    val intervalLabel = formatDurationShort(intervalMs)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isPaused) MaterialTheme.colorScheme.outline
                            else MaterialTheme.colorScheme.primary
                        )
                )
                Text(
                    text = when {
                        isWaitingToStart && isPaused -> "Paused (waiting to start)"
                        isWaitingToStart -> "Starting soon"
                        isPaused -> "Paused"
                        else -> "Running"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (isWaitingToStart) {
                Text(
                    text = "Starts in ${formatDurationShort(waitRemainingMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$total chunk${if (total == 1) "" else "s"} queued · every $intervalLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "$sent of $total sent",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isPaused && sent < total) {
                    Text(
                        text = "Every $intervalLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerSection(
    state: UiState,
    onStartPlayer: () -> Unit,
    onStopPlayer: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSendCurrent: () -> Unit
) {
    val enabled = state.chunks.filter { it.enabled && it.text.isNotBlank() }
    val total = enabled.size
    val selected = state.playerState.selectedIndex.coerceIn(0, (total - 1).coerceAtLeast(0))
    val current = enabled.getOrNull(selected)
    val isActive = state.playerState.isActive

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Player",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Control chunks like a music player.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isActive) {
                TextButton(onClick = onStopPlayer) { Text("Hide notification") }
            } else {
                TextButton(onClick = onStartPlayer, enabled = total > 0) { Text("Show notification") }
            }
        }

        if (total == 0) {
            Text(
                text = "No chunks available.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${selected + 1} / $total",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = MonoFont,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = current?.text?.replace("\n", " ")?.take(120)?.let {
                            if ((current.text.length) > 120) "$it…" else it
                        } ?: "No chunk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isActive) {
                        StatusLine(text = "Media notification active", accent = true)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = total > 0 && selected > 0,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(18.dp))
                }
                FilledTonalButton(
                    onClick = onSendCurrent,
                    modifier = Modifier.weight(1f),
                    enabled = total > 0,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play")
                }
                FilledTonalButton(
                    onClick = onSendCurrent,
                    modifier = Modifier.weight(1f),
                    enabled = total > 0,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pause")
                }
                OutlinedButton(
                    onClick = onNext,
                    enabled = total > 0 && selected < total - 1,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = "Play or Pause sends the selected chunk notification. Previous/Next selects the chunk.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChunksSection(
    chunks: List<Chunk>,
    manualNextIndex: Int,
    deliveryMode: DeliveryMode,
    onDeleteChunk: (String) -> Unit,
    onToggleChunkEnabled: (String) -> Unit,
    onMoveChunkUp: (String) -> Unit,
    onMoveChunkDown: (String) -> Unit,
    onStartEditChunk: (String) -> Unit
) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            SectionLabel(
                title = "Chunks",
                detail = if (chunks.isEmpty()) "Your split text will appear here."
                else "Review and adjust before sending."
            )
            if (chunks.isNotEmpty()) {
                Text(
                    text = "${chunks.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFont,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (chunks.isEmpty()) {
            Text(
                text = "Nothing to preview yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                var enabledSeen = 0
                chunks.forEachIndexed { index, chunk ->
                    val isManualSent = if (deliveryMode == DeliveryMode.MANUAL_NEXT && chunk.enabled) {
                        val sent = enabledSeen < manualNextIndex
                        enabledSeen++
                        sent
                    } else {
                        false
                    }

                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    ChunkRow(
                        index = index,
                        total = chunks.size,
                        chunk = chunk,
                        isManualSent = isManualSent,
                        onToggleEnabled = { onToggleChunkEnabled(chunk.id) },
                        onMoveUp = { onMoveChunkUp(chunk.id) },
                        onMoveDown = { onMoveChunkDown(chunk.id) },
                        onEdit = { onStartEditChunk(chunk.id) },
                        onDelete = { onDeleteChunk(chunk.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChunkRow(
    index: Int,
    total: Int,
    chunk: Chunk,
    isManualSent: Boolean,
    onToggleEnabled: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val number = (index + 1).toString().padStart(2, '0')
    val muted = !chunk.enabled
    val textColor = when {
        muted -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurface
    }
    val metaColor = when {
        isManualSent -> MaterialTheme.colorScheme.primary
        muted -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = number,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = MonoFont,
            color = if (muted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .width(28.dp)
                .padding(top = 2.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isManualSent -> "Sent"
                        muted -> "Skipped"
                        else -> "${chunk.text.length} chars"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFont,
                    color = metaColor
                )
                Switch(
                    checked = chunk.enabled,
                    onCheckedChange = { onToggleEnabled() }
                )
            }

            Text(
                text = chunk.text,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.ArrowUpward,
                        contentDescription = "Move up",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = index < total - 1,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        contentDescription = "Move down",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SettingsDialog(
    settings: AppSettings,
    presets: List<SettingsPreset>,
    onboardingSeen: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onResetDefaults: () -> Unit,
    onDismissOnboarding: () -> Unit,
    onSplitMode: (SplitMode) -> Unit,
    onCustomSeparator: (String) -> Unit,
    onCharLimit: (Int) -> Unit,
    onWordCount: (Int) -> Unit,
    onDeliveryMode: (DeliveryMode) -> Unit,
    onIntervalValue: (Int) -> Unit,
    onIntervalUnit: (IntervalUnit) -> Unit,
    onTitleTemplate: (String) -> Unit,
    onBodyPrefix: (String) -> Unit,
    onBodySuffix: (String) -> Unit,
    onDarkMode: (DarkModeSetting) -> Unit,
    onCollapseWhitespace: (Boolean) -> Unit,
    onRemoveEmptyLines: (Boolean) -> Unit,
    onJoinLines: (Boolean) -> Unit,
    onJoinSeparator: (String) -> Unit,
    onTrimChunkEdges: (Boolean) -> Unit,
    onRemoveBulletMarkers: (Boolean) -> Unit,
    onShowCompletionNotification: (Boolean) -> Unit,
    onDripStartMode: (DripStartMode) -> Unit,
    onDripStartDelayValue: (Int) -> Unit,
    onDripStartDelayUnit: (IntervalUnit) -> Unit,
    onDripStartHour: (Int) -> Unit,
    onDripStartMinute: (Int) -> Unit,
    onAutoBatchSize: (Int) -> Unit,
    onAutoStartMode: (DripStartMode) -> Unit,
    onAutoStartDelayValue: (Int) -> Unit,
    onAutoStartDelayUnit: (IntervalUnit) -> Unit,
    onAutoStartHour: (Int) -> Unit,
    onAutoStartMinute: (Int) -> Unit,
    onOpenPresetSaveDialog: () -> Unit,
    onLoadPreset: (SettingsPreset) -> Unit,
    onDeletePreset: (String) -> Unit
) {
    var helpTopic by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Settings", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Changes apply when you tap Save.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onResetDefaults) {
                        Text("Reset")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!onboardingSeen) {
                        SettingsOnboardingBanner(onDismiss = onDismissOnboarding)
                    }

                    // ---- Split ----
                    DialogSectionTitle("Split")
                    var splitExpanded by remember { mutableStateOf(false) }
                    SettingLabelRow(title = "Split by", helpTopic = "split_mode", onHelp = { helpTopic = it })
                    ExposedDropdownMenuBox(
                        expanded = splitExpanded,
                        onExpandedChange = { splitExpanded = !splitExpanded }
                    ) {
                        OutlinedTextField(
                            value = settings.splitMode.label,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = splitExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = splitExpanded,
                            onDismissRequest = { splitExpanded = false }
                        ) {
                            SplitMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    onClick = {
                                        onSplitMode(mode)
                                        splitExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    when (settings.splitMode) {
                        SplitMode.CUSTOM_SEPARATOR -> {
                            SettingLabelRow(title = "Separator", helpTopic = "custom_separator", onHelp = { helpTopic = it })
                            OutlinedTextField(
                                value = settings.customSeparator,
                                onValueChange = onCustomSeparator,
                                placeholder = { Text("e.g. --- or ###") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                supportingText = { Text("Split wherever this text appears.") }
                            )
                        }
                        SplitMode.CHARACTER_LIMIT -> {
                            SettingLabelRow(title = "Characters per chunk", helpTopic = "char_limit", onHelp = { helpTopic = it })
                            IntField(
                                label = "Characters per chunk",
                                value = settings.charLimit,
                                onValueChange = onCharLimit,
                                supporting = "Splits at word boundaries when possible."
                            )
                        }
                        SplitMode.WORD_COUNT -> {
                            SettingLabelRow(title = "Words per chunk", helpTopic = "word_count", onHelp = { helpTopic = it })
                            IntField(
                                label = "Words per chunk",
                                value = settings.wordCount,
                                onValueChange = onWordCount,
                                supporting = "Each chunk gets about this many words."
                            )
                        }
                        SplitMode.PARAGRAPH -> HintText("Splits on blank lines.")
                        SplitMode.LINE -> HintText("Each line becomes a notification.")
                        SplitMode.SENTENCE -> HintText("Splits on sentence endings.")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // ---- Cleanup ----
                    DialogSectionTitle("Cleanup")
                    SettingSwitch(
                        title = "Remove empty lines",
                        detail = "Drop blank lines before splitting.",
                        checked = settings.removeEmptyLines,
                        onCheckedChange = onRemoveEmptyLines,
                        helpTopic = "remove_empty_lines",
                        onHelp = { helpTopic = it }
                    )
                    SettingSwitch(
                        title = "Join lines into one paragraph",
                        detail = "Combine lines before splitting using a join character.",
                        checked = settings.joinLines,
                        onCheckedChange = onJoinLines,
                        helpTopic = "join_lines",
                        onHelp = { helpTopic = it }
                    )
                    if (settings.joinLines) {
                        SettingLabelRow(title = "Join character", helpTopic = "join_separator", onHelp = { helpTopic = it })
                        OutlinedTextField(
                            value = settings.joinSeparator,
                            onValueChange = onJoinSeparator,
                            placeholder = { Text("Space is the default") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            supportingText = { Text("Example: a space, comma+space, or \" | \".") }
                        )
                    }
                    SettingSwitch(
                        title = "Collapse extra whitespace",
                        detail = "Trim repeated spaces inside chunks.",
                        checked = settings.collapseWhitespace,
                        onCheckedChange = onCollapseWhitespace,
                        helpTopic = "collapse_whitespace",
                        onHelp = { helpTopic = it }
                    )
                    SettingSwitch(
                        title = "Trim chunk edges",
                        detail = "Remove leading/trailing spaces from each chunk.",
                        checked = settings.trimChunkEdges,
                        onCheckedChange = onTrimChunkEdges,
                        helpTopic = "trim_chunk_edges",
                        onHelp = { helpTopic = it }
                    )
                    SettingSwitch(
                        title = "Remove bullet markers",
                        detail = "Strip leading -, *, 1., 1) markers from lines.",
                        checked = settings.removeBulletMarkers,
                        onCheckedChange = onRemoveBulletMarkers,
                        helpTopic = "remove_bullet_markers",
                        onHelp = { helpTopic = it }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // ---- Delivery ----
                    DialogSectionTitle("Delivery")
                    SettingLabelRow(title = "Delivery mode", helpTopic = "delivery_mode", onHelp = { helpTopic = it })
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeliveryMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.deliveryMode == mode,
                                onClick = { onDeliveryMode(mode) },
                                label = { Text(mode.label) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    if (settings.deliveryMode == DeliveryMode.DRIP) {
                        SettingLabelRow(title = "Interval", helpTopic = "interval", onHelp = { helpTopic = it })
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                IntField(
                                    label = "Interval",
                                    value = settings.intervalValue,
                                    onValueChange = onIntervalValue,
                                    supporting = "Time between notifications"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                SmallDropdown(
                                    label = "Unit",
                                    value = settings.intervalUnit.label,
                                    options = IntervalUnit.entries.map { it.label },
                                    onSelect = { label ->
                                        IntervalUnit.entries.firstOrNull { it.label == label }?.let(onIntervalUnit)
                                    }
                                )
                            }
                        }

                        SettingLabelRow(title = "Drip start", helpTopic = "drip_start", onHelp = { helpTopic = it })
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DripStartMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.dripStartMode == mode,
                                    onClick = { onDripStartMode(mode) },
                                    label = { Text(mode.label) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        when (settings.dripStartMode) {
                            DripStartMode.NOW -> HintText("The first chunk sends immediately.")
                            DripStartMode.AFTER_DELAY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        IntField(
                                            label = "Start after",
                                            value = settings.dripStartDelayValue,
                                            onValueChange = onDripStartDelayValue,
                                            supporting = "Delay before first chunk"
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        SmallDropdown(
                                            label = "Unit",
                                            value = settings.dripStartDelayUnit.label,
                                            options = IntervalUnit.entries.map { it.label },
                                            onSelect = { label ->
                                                IntervalUnit.entries.firstOrNull { it.label == label }?.let(onDripStartDelayUnit)
                                            }
                                        )
                                    }
                                }
                            }
                            DripStartMode.AT_TIME -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        IntField(
                                            label = "Hour (0-23)",
                                            value = settings.dripStartHour,
                                            onValueChange = onDripStartHour,
                                            supporting = "24-hour format"
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        IntField(
                                            label = "Minute (0-59)",
                                            value = settings.dripStartMinute,
                                            onValueChange = onDripStartMinute,
                                            supporting = "Example: 9:30"
                                        )
                                    }
                                }
                                HintText("If the time has passed today, it starts tomorrow.")
                            }
                        }
                    }

                    if (settings.deliveryMode == DeliveryMode.AUTO_DISMISS) {
                        SettingLabelRow(title = "Notifications per batch", helpTopic = "auto_batch_size", onHelp = { helpTopic = it })
                        IntField(
                            label = "Batch size",
                            value = settings.autoBatchSize,
                            onValueChange = onAutoBatchSize,
                            supporting = "Send this many notifications, then wait for them to be cleared."
                        )

                        SettingLabelRow(title = "Auto start", helpTopic = "auto_start", onHelp = { helpTopic = it })
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DripStartMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.autoStartMode == mode,
                                    onClick = { onAutoStartMode(mode) },
                                    label = { Text(mode.label) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        when (settings.autoStartMode) {
                            DripStartMode.NOW -> HintText("The first batch sends immediately.")
                            DripStartMode.AFTER_DELAY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        IntField(
                                            label = "Start after",
                                            value = settings.autoStartDelayValue,
                                            onValueChange = onAutoStartDelayValue,
                                            supporting = "Delay before first batch"
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        SmallDropdown(
                                            label = "Unit",
                                            value = settings.autoStartDelayUnit.label,
                                            options = IntervalUnit.entries.map { it.label },
                                            onSelect = { label ->
                                                IntervalUnit.entries.firstOrNull { it.label == label }?.let(onAutoStartDelayUnit)
                                            }
                                        )
                                    }
                                }
                            }
                            DripStartMode.AT_TIME -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        IntField(
                                            label = "Hour (0-23)",
                                            value = settings.autoStartHour,
                                            onValueChange = onAutoStartHour,
                                            supporting = "24-hour format"
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        IntField(
                                            label = "Minute (0-59)",
                                            value = settings.autoStartMinute,
                                            onValueChange = onAutoStartMinute,
                                            supporting = "Example: 9:30"
                                        )
                                    }
                                }
                                HintText("If the time has passed today, it starts tomorrow.")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // ---- Notification ----
                    DialogSectionTitle("Notification")
                    SettingLabelRow(title = "Title template", helpTopic = "title_template", onHelp = { helpTopic = it })
                    OutlinedTextField(
                        value = settings.titleTemplate,
                        onValueChange = onTitleTemplate,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        supportingText = { Text("Use {n} for number and {total} for total.") }
                    )
                    SettingLabelRow(title = "Body prefix (optional)", helpTopic = "body_prefix", onHelp = { helpTopic = it })
                    OutlinedTextField(
                        value = settings.bodyPrefix,
                        onValueChange = onBodyPrefix,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    SettingLabelRow(title = "Body suffix (optional)", helpTopic = "body_suffix", onHelp = { helpTopic = it })
                    OutlinedTextField(
                        value = settings.bodySuffix,
                        onValueChange = onBodySuffix,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    SettingSwitch(
                        title = "Completion notification",
                        detail = "Show a final notification when all chunks are sent.",
                        checked = settings.showCompletionNotification,
                        onCheckedChange = onShowCompletionNotification,
                        helpTopic = "completion_notification",
                        onHelp = { helpTopic = it }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // ---- Appearance ----
                    DialogSectionTitle("Appearance")
                    SettingLabelRow(title = "Theme", helpTopic = "dark_mode", onHelp = { helpTopic = it })
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DarkModeSetting.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.darkMode == mode,
                                onClick = { onDarkMode(mode) },
                                label = { Text(mode.label) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // ---- Presets ----
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Presets",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        HelpIconButton(contentDescription = "Help for Presets") { helpTopic = "presets" }
                    }
                    Text(
                        "Save this setup as a preset, or load one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onOpenPresetSaveDialog) {
                            Text("Save preset")
                        }
                    }
                    if (presets.isEmpty()) {
                        HintText("No presets saved yet.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presets.forEach { preset ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                preset.settings.splitMode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(onClick = { onLoadPreset(preset) }) { Text("Load") }
                                        TextButton(onClick = { onDeletePreset(preset.id) }) { Text("Delete") }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = onSave, shape = RoundedCornerShape(12.dp)) { Text("Save") }
                }
            }
        }

        val topic = helpTopic
        if (topic != null) {
            SettingsHelpDialog(
                topic = topic,
                settings = settings,
                onDismiss = { helpTopic = null }
            )
        }
    }
}

@Composable
private fun SettingsOnboardingBanner(onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Outlined.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp).size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tip: tap ? next to a setting",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Each setting has a help icon. The explanation changes based on the options you pick, so it matches what will actually happen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onDismiss, contentPadding = PaddingValues(0.dp)) {
                    Text("Got it")
                }
            }
        }
    }
}

@Composable
private fun HelpIconButton(
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
        Icon(
            imageVector = Icons.Outlined.HelpOutline,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingLabelRow(
    title: String,
    helpTopic: String,
    onHelp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        HelpIconButton(contentDescription = "Help for $title") { onHelp(helpTopic) }
    }
}

@Composable
private fun SettingsHelpDialog(
    topic: String,
    settings: AppSettings,
    onDismiss: () -> Unit
) {
    val (title, body) = settingsHelp(topic, settings)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    )
}

private fun settingsHelp(topic: String, s: AppSettings): Pair<String, String> {
    return when (topic) {
        "split_mode" -> "Split by" to when (s.splitMode) {
            SplitMode.PARAGRAPH -> "Your text is split at blank lines. Every time there is an empty line, a new notification chunk starts."
            SplitMode.LINE -> "Each line becomes its own notification chunk. Line breaks decide where chunks end."
            SplitMode.CUSTOM_SEPARATOR -> "Your text is split wherever \"${s.customSeparator.ifBlank { "(empty separator)" }}\" appears. Change the separator to control the cut points."
            SplitMode.CHARACTER_LIMIT -> "Your text is split into chunks of about ${s.charLimit} characters. The split tries to break at word boundaries so words are not cut in half."
            SplitMode.WORD_COUNT -> "Your text is split into chunks of about ${s.wordCount} words each."
            SplitMode.SENTENCE -> "Your text is split at sentence endings (like periods, question marks, and exclamation marks). Each sentence becomes its own chunk."
        }

        "custom_separator" -> "Custom separator" to
            "Type the exact text that should separate chunks. Right now the separator is \"${s.customSeparator.ifBlank { "(empty)" }}\". Wherever that text appears, the app will start a new chunk."

        "char_limit" -> "Character limit" to
            "Each chunk will aim for about ${s.charLimit} characters. The app tries to cut at a space so a word does not get split across two notifications."

        "word_count" -> "Word count" to
            "Each chunk will contain about ${s.wordCount} words. Use a smaller number for short notifications and a larger number for longer ones."

        "remove_empty_lines" -> "Remove empty lines" to if (s.removeEmptyLines) {
            "On: blank lines are removed before splitting. This is useful when your text has extra spacing you don't want to turn into empty chunks."
        } else {
            "Off: blank lines are kept as they are. If you split by paragraph, blank lines are what create the split."
        }

        "join_lines" -> "Join lines" to if (s.joinLines) {
            val sep = when (s.joinSeparator) {
                " " -> "a space"
                "" -> "nothing (lines will be glued together)"
                "\\n" -> "a new line"
                else -> "\"${s.joinSeparator}\""
            }
            "On: separate lines will be joined into one block using $sep before splitting. This is useful when each line is a broken sentence fragment."
        } else {
            "Off: line breaks stay as they are. Turn this on if you want broken lines merged into one paragraph before splitting."
        }

        "join_separator" -> "Join character" to run {
            val sep = when (s.joinSeparator) {
                " " -> "a space"
                "" -> "nothing"
                else -> "\"${s.joinSeparator}\""
            }
            "When \"Join lines\" is on, lines are joined with $sep. For example, a space keeps words readable; \" | \" puts a visible divider between joined lines."
        }

        "collapse_whitespace" -> "Collapse extra whitespace" to if (s.collapseWhitespace) {
            "On: repeated spaces/tabs are collapsed into a single space, making chunks cleaner."
        } else {
            "Off: spaces are left as they appear in the original text."
        }

        "trim_chunk_edges" -> "Trim chunk edges" to if (s.trimChunkEdges) {
            "On: spaces at the start and end of each chunk are removed so notifications don't start or end with awkward gaps."
        } else {
            "Off: chunk edges are kept exactly as produced by the split."
        }

        "remove_bullet_markers" -> "Remove bullet markers" to if (s.removeBulletMarkers) {
            "On: leading markers like \"-\", \"*\", \"1.\", or \"1)\" are removed from chunk lines. Useful when pasting lists."
        } else {
            "Off: bullets and numbers stay in the text."
        }

        "delivery_mode" -> "Delivery" to when (s.deliveryMode) {
            DeliveryMode.ALL_AT_ONCE -> "All at once: when you press Send, every enabled chunk is posted as a notification right away."
            DeliveryMode.DRIP -> "Drip: chunks are sent one by one on a timer. Right now each notification is sent every ${s.intervalValue} ${s.intervalUnit.label}. ${dripStartHelp(s)}"
            DeliveryMode.MANUAL_NEXT -> "Manual: nothing is sent automatically. You press Send next each time you want the next chunk."
            DeliveryMode.AUTO_DISMISS -> "Auto (on dismiss): the app sends ${s.autoBatchSize.coerceAtLeast(1)} notification${if (s.autoBatchSize.coerceAtLeast(1) == 1) "" else "s"} at a time. When you clear those notifications from the notification shade, the next ${s.autoBatchSize.coerceAtLeast(1)} will be sent automatically. ${autoStartHelp(s)}"
        }

        "interval" -> "Interval" to
            "In Drip mode, the app waits ${s.intervalValue} ${s.intervalUnit.label} between notifications. The first chunk is sent based on your drip start setting."

        "drip_start" -> "Drip start" to dripStartHelp(s)

        "auto_batch_size" -> "Notifications per batch" to
            "In Auto (on dismiss) mode, the app sends ${s.autoBatchSize.coerceAtLeast(1)} notification${if (s.autoBatchSize.coerceAtLeast(1) == 1) "" else "s"} at a time. After you clear them from notifications, the next ${s.autoBatchSize.coerceAtLeast(1)} will come."

        "auto_start" -> "Auto start" to autoStartHelp(s)

        "title_template" -> "Title template" to run {
            val sample = s.titleTemplate
                .replace("{n}", "1")
                .replace("{total}", "10")
                .ifBlank { "Notification 1/10" }
            "This controls the notification title. Use {n} for the chunk number and {total} for the total chunks. With your current template, the first notification title will look like: \"$sample\"."
        }

        "body_prefix" -> "Body prefix" to if (s.bodyPrefix.isBlank()) {
            "Optional text added before the chunk text in every notification. It's currently empty, so notifications start with the chunk itself."
        } else {
            "This text is added before the chunk in every notification. Current prefix: \"${s.bodyPrefix}\"."
        }

        "body_suffix" -> "Body suffix" to if (s.bodySuffix.isBlank()) {
            "Optional text added after the chunk text in every notification. It's currently empty."
        } else {
            "This text is added after the chunk in every notification. Current suffix: \"${s.bodySuffix}\"."
        }

        "completion_notification" -> "Completion notification" to if (s.showCompletionNotification) {
            val whenText = when (s.deliveryMode) {
                DeliveryMode.ALL_AT_ONCE -> "after all chunks are sent"
                DeliveryMode.DRIP -> "after the last drip notification is sent"
                DeliveryMode.MANUAL_NEXT -> "after you send the last chunk manually"
                DeliveryMode.AUTO_DISMISS -> "after the last auto-batch chunk is sent"
            }
            "On: $whenText, you'll get one extra \"All notifications sent\" notification."
        } else {
            val whenText = when (s.deliveryMode) {
                DeliveryMode.ALL_AT_ONCE -> "when all chunks are sent"
                DeliveryMode.DRIP -> "when the drip finishes"
                DeliveryMode.MANUAL_NEXT -> "when you send the last chunk"
                DeliveryMode.AUTO_DISMISS -> "when auto notify finishes"
            }
            "Off: you won't get a final \"done\" notification $whenText. Turn this on if you want a clear finish signal."
        }

        "dark_mode" -> "Appearance" to when (s.darkMode) {
            DarkModeSetting.SYSTEM -> "System default: the app follows your phone's light/dark setting."
            DarkModeSetting.LIGHT -> "Light: the app always uses the light theme."
            DarkModeSetting.DARK -> "Dark: the app always uses the dark theme."
        }

        "presets" -> "Presets" to
            "Presets save your current settings setup (split, delivery, cleanup, notification text, etc.). Load a preset to fill the settings form, then tap Save to apply it."

        else -> "Help" to "No help available for this setting."
    }
}

private fun dripStartHelp(s: AppSettings): String {
    return when (s.dripStartMode) {
        DripStartMode.NOW -> "It will start right away when you press Start drip."
        DripStartMode.AFTER_DELAY -> "It will wait ${s.dripStartDelayValue} ${s.dripStartDelayUnit.label} after you press Start drip, then send the first chunk."
        DripStartMode.AT_TIME -> "It will start at %02d:%02d. If that time has already passed today, it will start tomorrow.".format(s.dripStartHour.coerceIn(0, 23), s.dripStartMinute.coerceIn(0, 59))
    }
}

private fun autoStartHelp(s: AppSettings): String {
    return when (s.autoStartMode) {
        DripStartMode.NOW -> "The first batch will be sent right away when you press Start auto."
        DripStartMode.AFTER_DELAY -> "It will wait ${s.autoStartDelayValue} ${s.autoStartDelayUnit.label} after you press Start auto, then send the first batch."
        DripStartMode.AT_TIME -> "It will start at %02d:%02d. If that time has already passed today, it will start tomorrow.".format(s.autoStartHour.coerceIn(0, 23), s.autoStartMinute.coerceIn(0, 59))
    }
}

@Composable
private fun DialogSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingSwitch(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    helpTopic: String? = null,
    onHelp: ((String) -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (helpTopic != null && onHelp != null) {
                    HelpIconButton(contentDescription = "Help for $title") { onHelp(helpTopic) }
                }
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmallDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun IntField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    supporting: String
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() }.take(6)
            text = filtered
            val n = filtered.toIntOrNull()
            if (n != null) onValueChange(n)
        },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = { Text(supporting) },
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun EditChunkDialog(
    text: String,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit chunk") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                label = { Text("Text") },
                shape = RoundedCornerShape(12.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = onSave) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SaveDraftDialog(
    name: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save draft") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Save the current text so you can load it later.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DraftsDialog(
    drafts: List<Draft>,
    onDismiss: () -> Unit,
    onLoad: (Draft) -> Unit,
    onDelete: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Drafts") },
        text = {
            if (drafts.isEmpty()) {
                Text(
                    text = "No drafts saved yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    drafts.forEach { draft ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = draft.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = draft.text
                                        .replace("\n", " ")
                                        .take(120)
                                        .let { if (draft.text.length > 120) "$it…" else it },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = { onLoad(draft) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Load")
                                    }
                                    TextButton(
                                        onClick = { onDelete(draft.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun SavePresetDialog(
    name: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save preset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Save the current settings as a reusable preset.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Preset name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HistoryDialog(
    history: List<SendLogEntry>,
    onDismiss: () -> Unit,
    onClear: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send history") },
        text = {
            if (history.isEmpty()) {
                Text(
                    text = "No notifications sent yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    history.take(100).forEach { entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title.ifBlank { "Notification" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatter.format(Date(entry.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = entry.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.mode} · ${entry.index}/${entry.total}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFont,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            if (history.isNotEmpty()) {
                TextButton(onClick = onClear) { Text("Clear") }
            }
        }
    )
}
