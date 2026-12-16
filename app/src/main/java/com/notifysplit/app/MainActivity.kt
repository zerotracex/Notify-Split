package com.notifysplit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notifysplit.app.notif.NotificationHelper
import com.notifysplit.app.ui.MainScreen
import com.notifysplit.app.ui.MainViewModel
import com.notifysplit.app.ui.theme.NotifySplitTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.ui.collectAsStateWithLifecycle()

            NotifySplitTheme(darkModeSetting = state.settings.darkMode) {
                MainScreen(
                    state = state,
                    onInputTextChange = viewModel::onInputTextChange,
                    onReplaceFromClipboard = viewModel::replaceFromClipboard,
                    onClearInput = viewModel::clearInput,
                    onImportText = viewModel::importText,
                    onOpenSettings = viewModel::openSettings,
                    onCloseSettings = viewModel::closeSettings,
                    onSaveSettings = viewModel::saveSettings,
                    onResetDraftSettings = viewModel::resetDraftSettingsToDefaults,
                    onDismissSettingsOnboarding = viewModel::dismissSettingsOnboarding,
                    onDraftSplitMode = viewModel::setDraftSplitMode,
                    onDraftCustomSeparator = viewModel::setDraftCustomSeparator,
                    onDraftCharLimit = viewModel::setDraftCharLimit,
                    onDraftWordCount = viewModel::setDraftWordCount,
                    onDraftDeliveryMode = viewModel::setDraftDeliveryMode,
                    onDraftIntervalValue = viewModel::setDraftIntervalValue,
                    onDraftIntervalUnit = viewModel::setDraftIntervalUnit,
                    onDraftTitleTemplate = viewModel::setDraftTitleTemplate,
                    onDraftBodyPrefix = viewModel::setDraftBodyPrefix,
                    onDraftBodySuffix = viewModel::setDraftBodySuffix,
                    onDraftDarkMode = viewModel::setDraftDarkMode,
                    onDraftCollapseWhitespace = viewModel::setDraftCollapseWhitespace,
                    onDraftRemoveEmptyLines = viewModel::setDraftRemoveEmptyLines,
                    onDraftJoinLines = viewModel::setDraftJoinLines,
                    onDraftJoinSeparator = viewModel::setDraftJoinSeparator,
                    onDraftTrimChunkEdges = viewModel::setDraftTrimChunkEdges,
                    onDraftRemoveBulletMarkers = viewModel::setDraftRemoveBulletMarkers,
                    onDraftShowCompletionNotification = viewModel::setDraftShowCompletionNotification,
                    onDraftDripStartMode = viewModel::setDraftDripStartMode,
                    onDraftDripStartDelayValue = viewModel::setDraftDripStartDelayValue,
                    onDraftDripStartDelayUnit = viewModel::setDraftDripStartDelayUnit,
                    onDraftDripStartHour = viewModel::setDraftDripStartHour,
                    onDraftDripStartMinute = viewModel::setDraftDripStartMinute,
                    onDraftAutoBatchSize = viewModel::setDraftAutoBatchSize,
                    onDraftAutoStartMode = viewModel::setDraftAutoStartMode,
                    onDraftAutoStartDelayValue = viewModel::setDraftAutoStartDelayValue,
                    onDraftAutoStartDelayUnit = viewModel::setDraftAutoStartDelayUnit,
                    onDraftAutoStartHour = viewModel::setDraftAutoStartHour,
                    onDraftAutoStartMinute = viewModel::setDraftAutoStartMinute,
                    onDeleteChunk = viewModel::deleteChunk,
                    onToggleChunkEnabled = viewModel::toggleChunkEnabled,
                    onMoveChunkUp = viewModel::moveChunkUp,
                    onMoveChunkDown = viewModel::moveChunkDown,
                    onStartEditChunk = viewModel::startEditChunk,
                    onEditChunkTextChange = viewModel::updateEditingChunkText,
                    onSaveEditChunk = viewModel::saveEditChunk,
                    onCancelEditChunk = viewModel::cancelEditChunk,
                    onSendTest = viewModel::sendTestNotification,
                    onSendAllNow = viewModel::sendAllNow,
                    onCancelSendAll = viewModel::cancelSendAll,
                    onStartDrip = viewModel::startDrip,
                    onPauseDrip = viewModel::pauseDrip,
                    onResumeDrip = viewModel::resumeDrip,
                    onStopDrip = viewModel::stopDrip,
                    onSkipNextDrip = viewModel::skipNextDrip,
                    onStartAuto = viewModel::startAuto,
                    onPauseAuto = viewModel::pauseAuto,
                    onResumeAuto = viewModel::resumeAuto,
                    onStopAuto = viewModel::stopAuto,
                    onSkipNextAutoBatch = viewModel::skipNextAutoBatch,
                    onSendNextManual = viewModel::sendNextManual,
                    onResetManual = viewModel::resetManualProgress,
                    onStartPlayer = viewModel::startPlayer,
                    onStopPlayer = viewModel::stopPlayer,
                    onPlayerPrevious = viewModel::playerPrevious,
                    onPlayerNext = viewModel::playerNext,
                    onPlayerSendCurrent = viewModel::playerSendCurrent,
                    onRefreshPermission = viewModel::refreshPermission,
                    onOpenDrafts = viewModel::openDrafts,
                    onCloseDrafts = viewModel::closeDrafts,
                    onOpenSaveDraftDialog = viewModel::openSaveDraftDialog,
                    onCloseSaveDraftDialog = viewModel::closeSaveDraftDialog,
                    onDraftNameChange = viewModel::updateDraftNameInput,
                    onSaveDraft = viewModel::saveDraft,
                    onLoadDraft = viewModel::loadDraft,
                    onDeleteDraft = viewModel::deleteDraft,
                    onOpenHistory = viewModel::openHistory,
                    onCloseHistory = viewModel::closeHistory,
                    onClearHistory = viewModel::clearHistory,
                    onOpenPresetSaveDialog = viewModel::openPresetSaveDialog,
                    onClosePresetSaveDialog = viewModel::closePresetSaveDialog,
                    onPresetNameChange = viewModel::updatePresetNameInput,
                    onSavePreset = viewModel::savePreset,
                    onLoadPreset = viewModel::loadPreset,
                    onDeletePreset = viewModel::deletePreset,
                    onMessageShown = viewModel::clearMessage
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermission()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank()) {
                viewModel.handleSharedText(text)
            }
        }
    }
}
