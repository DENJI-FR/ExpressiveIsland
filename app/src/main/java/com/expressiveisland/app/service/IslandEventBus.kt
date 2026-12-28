package com.expressiveisland.app.service

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.SystemClock
import com.expressiveisland.app.model.DisplayProfileConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class IslandState {
    IDLE,
    COMPACT,
    EXPANDED
}

data class RemoteInputReplyAction(
    val label: String,
    val pendingIntent: PendingIntent,
    val remoteInputs: List<RemoteInput>,
    val primaryResultKey: String
)

sealed interface IslandEvent {
    data object Idle : IslandEvent

    data class Unlocked(
        val timestampMs: Long = SystemClock.elapsedRealtime()
    ) : IslandEvent

    data class Notification(
        val key: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val text: String,
        val icon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val replyAction: RemoteInputReplyAction? = null,
        val postedAtMs: Long = System.currentTimeMillis()
    ) : IslandEvent {
        val senderInitial: String
            get() = title.trim().firstOrNull()?.uppercase() ?: appName.trim().firstOrNull()?.uppercase() ?: "•"
    }

    data class OngoingTimer(
        val key: String,
        val packageName: String,
        val title: String,
        val baseEpochMs: Long,
        val countDown: Boolean,
        val contentIntent: PendingIntent? = null
    ) : IslandEvent

    data class Download(
        val key: String,
        val packageName: String,
        val title: String,
        val text: String,
        val progress: Int,
        val maxProgress: Int,
        val indeterminate: Boolean,
        val icon: Bitmap? = null,
        val contentIntent: PendingIntent? = null
    ) : IslandEvent {
        val percent: Int
            get() = if (indeterminate || maxProgress <= 0) 0 else ((progress * 100f) / maxProgress).toInt().coerceIn(0, 100)
    }

    data class Call(
        val key: String,
        val packageName: String,
        val callerName: String,
        val statusText: String,
        val isIncoming: Boolean,
        val icon: Bitmap? = null,
        val contentIntent: PendingIntent? = null
    ) : IslandEvent

    data class MediaPlayback(
        val packageName: String,
        val title: String,
        val artist: String,
        val albumArt: Bitmap? = null,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val playbackSpeed: Float = 1f,
        val updatedAtElapsedMs: Long = SystemClock.elapsedRealtime()
    ) : IslandEvent {
        fun estimatedPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
            if (!isPlaying || durationMs <= 0L) return positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
            val delta = ((nowElapsedMs - updatedAtElapsedMs).coerceAtLeast(0L) * playbackSpeed).toLong()
            return (positionMs + delta).coerceIn(0L, durationMs)
        }
    }

    data class Charging(
        val batteryPercent: Int,
        val isCharging: Boolean,
        val timestampMs: Long = SystemClock.elapsedRealtime()
    ) : IslandEvent

    data class Bluetooth(
        val deviceName: String,
        val connected: Boolean,
        val timestampMs: Long = SystemClock.elapsedRealtime()
    ) : IslandEvent
}

data class LiveCalibrationOverride(
    val isLandscape: Boolean,
    val config: DisplayProfileConfig
)

/**
 * Process-wide real-time event and state bus connecting NotificationListenerService,
 * MediaSessionManager, system BroadcastReceivers, AccessibilityService overlay, and Compose UI.
 */
object IslandEventBus {
    private val _transientEvent = MutableStateFlow<IslandEvent?>(null)
    val transientEvent: StateFlow<IslandEvent?> = _transientEvent.asStateFlow()

    private val _activeCall = MutableStateFlow<IslandEvent.Call?>(null)
    val activeCall: StateFlow<IslandEvent.Call?> = _activeCall.asStateFlow()

    private val _activeTimer = MutableStateFlow<IslandEvent.OngoingTimer?>(null)
    val activeTimer: StateFlow<IslandEvent.OngoingTimer?> = _activeTimer.asStateFlow()

    private val _activeDownload = MutableStateFlow<IslandEvent.Download?>(null)
    val activeDownload: StateFlow<IslandEvent.Download?> = _activeDownload.asStateFlow()

    private val _activeMedia = MutableStateFlow<IslandEvent.MediaPlayback?>(null)
    val activeMedia: StateFlow<IslandEvent.MediaPlayback?> = _activeMedia.asStateFlow()

    private val _latestNotification = MutableStateFlow<IslandEvent.Notification?>(null)
    val latestNotification: StateFlow<IslandEvent.Notification?> = _latestNotification.asStateFlow()

    private val _batteryPercent = MutableStateFlow(0)
    val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val _isCharging = MutableStateFlow(false)
    val isCharging: StateFlow<Boolean> = _isCharging.asStateFlow()

    private val _currentEvent = MutableStateFlow<IslandEvent>(IslandEvent.Idle)
    val currentEvent: StateFlow<IslandEvent> = _currentEvent.asStateFlow()

    private val _activeActivityCount = MutableStateFlow(0)
    val activeActivityCount: StateFlow<Int> = _activeActivityCount.asStateFlow()

    private val _activeActivityIndex = MutableStateFlow(0)
    val activeActivityIndex: StateFlow<Int> = _activeActivityIndex.asStateFlow()

    @Volatile
    private var manualSelectedKey: String? = null

    private val _liveCalibrationOverride = MutableStateFlow<LiveCalibrationOverride?>(null)
    val liveCalibrationOverride: StateFlow<LiveCalibrationOverride?> = _liveCalibrationOverride.asStateFlow()

    private val _masterEnabledOverride = MutableStateFlow<Boolean?>(null)
    val masterEnabledOverride: StateFlow<Boolean?> = _masterEnabledOverride.asStateFlow()

    private val _isOverlayAttached = MutableStateFlow(false)
    val isOverlayAttached: StateFlow<Boolean> = _isOverlayAttached.asStateFlow()

    @Volatile
    private var activeMediaController: MediaController? = null

    @Volatile
    private var notificationDismissCallback: ((String) -> Unit)? = null

    fun setNotificationDismissCallback(callback: ((String) -> Unit)?) {
        notificationDismissCallback = callback
    }

    fun dismissNotificationByKey(key: String) {
        notificationDismissCallback?.invoke(key)
        clearCallIfKey(key)
        clearTimerIfKey(key)
        clearDownloadIfKey(key)
        clearNotificationIfKey(key)
        val transient = _transientEvent.value
        if (transient is IslandEvent.Notification && transient.key == key) {
            _transientEvent.value = null
            recomputeCurrentEvent()
        }
    }

    fun sendInlineReply(
        context: Context,
        replyAction: RemoteInputReplyAction,
        replyText: String
    ): Boolean {
        if (replyText.isBlank()) return false
        return runCatching {
            val fillInIntent = Intent()
            val resultsBundle = Bundle()
            replyAction.remoteInputs.forEach { remoteInput ->
                resultsBundle.putCharSequence(remoteInput.resultKey, replyText.trim())
            }
            RemoteInput.addResultsToIntent(
                replyAction.remoteInputs.toTypedArray(),
                fillInIntent,
                resultsBundle
            )
            replyAction.pendingIntent.send(context, 0, fillInIntent)
            true
        }.getOrDefault(false)
    }

    fun setOverlayAttached(attached: Boolean) {
        _isOverlayAttached.value = attached
    }

    fun setMasterEnabledImmediate(enabled: Boolean) {
        _masterEnabledOverride.value = enabled
    }

    fun clearMasterEnabledOverride() {
        _masterEnabledOverride.value = null
    }

    fun setLiveCalibrationOverride(isLandscape: Boolean, config: DisplayProfileConfig?) {
        _liveCalibrationOverride.value = config?.let { LiveCalibrationOverride(isLandscape, it) }
    }

    fun updateBattery(percent: Int, charging: Boolean) {
        _batteryPercent.value = percent.coerceIn(0, 100)
        _isCharging.value = charging
    }

    fun emitTransient(event: IslandEvent) {
        _transientEvent.value = event
        recomputeCurrentEvent()
    }

    fun clearTransientIfMatches(event: IslandEvent?) {
        if (event == null || _transientEvent.value == event) {
            _transientEvent.value = null
            recomputeCurrentEvent()
        }
    }

    fun setActiveCall(call: IslandEvent.Call?) {
        _activeCall.value = call
        recomputeCurrentEvent()
    }

    fun clearCallIfKey(key: String) {
        if (_activeCall.value?.key == key) {
            _activeCall.value = null
            recomputeCurrentEvent()
        }
    }

    fun setActiveTimer(timer: IslandEvent.OngoingTimer?) {
        _activeTimer.value = timer
        recomputeCurrentEvent()
    }

    fun clearTimerIfKey(key: String) {
        if (_activeTimer.value?.key == key) {
            _activeTimer.value = null
            recomputeCurrentEvent()
        }
    }

    fun setActiveDownload(download: IslandEvent.Download?) {
        _activeDownload.value = download
        recomputeCurrentEvent()
    }

    fun clearDownloadIfKey(key: String) {
        if (_activeDownload.value?.key == key) {
            _activeDownload.value = null
            recomputeCurrentEvent()
        }
    }

    fun setLatestNotification(notification: IslandEvent.Notification?) {
        _latestNotification.value = notification
        recomputeCurrentEvent()
    }

    fun clearNotificationIfKey(key: String) {
        if (_latestNotification.value?.key == key) {
            _latestNotification.value = null
            recomputeCurrentEvent()
        }
    }

    fun setMediaSession(controller: MediaController?, playback: IslandEvent.MediaPlayback?) {
        activeMediaController = controller
        _activeMedia.value = playback
        recomputeCurrentEvent()
    }

    private fun activeCandidates(): List<Pair<String, IslandEvent>> {
        val list = ArrayList<Pair<String, IslandEvent>>(5)
        _activeCall.value?.let { list.add("call:${it.key}" to it) }
        _activeMedia.value?.let { list.add("media:${it.packageName}" to it) }
        _activeTimer.value?.let { list.add("timer:${it.key}" to it) }
        _activeDownload.value?.let { list.add("download:${it.key}" to it) }
        _latestNotification.value?.let { list.add("notif:${it.key}" to it) }
        return list
    }

    fun cycleActivity(delta: Int): IslandEvent? {
        val candidates = activeCandidates()
        if (candidates.size <= 1) return _currentEvent.value
        val currentIdx = candidates.indexOfFirst { (_, ev) ->
            ev::class == _currentEvent.value::class
        }.takeIf { it >= 0 } ?: 0
        val nextIdx = ((currentIdx + delta) % candidates.size + candidates.size) % candidates.size
        manualSelectedKey = candidates[nextIdx].first
        _transientEvent.value = null
        recomputeCurrentEvent()
        return _currentEvent.value
    }

    fun recomputeCurrentEvent() {
        val transient = _transientEvent.value
        val candidates = activeCandidates()
        _activeActivityCount.value = candidates.size

        if (transient != null) {
            _currentEvent.value = transient
            val idx = candidates.indexOfFirst { it.second::class == transient::class }.coerceAtLeast(0)
            _activeActivityIndex.value = idx
            return
        }

        val manual = manualSelectedKey
        if (manual != null) {
            val matchIdx = candidates.indexOfFirst { it.first == manual }
            if (matchIdx >= 0) {
                _activeActivityIndex.value = matchIdx
                _currentEvent.value = candidates[matchIdx].second
                return
            } else {
                manualSelectedKey = null
            }
        }

        val call = _activeCall.value
        val media = _activeMedia.value
        val timer = _activeTimer.value
        val download = _activeDownload.value

        val chosen = when {
            call != null -> call
            media != null && media.isPlaying -> media
            timer != null -> timer
            download != null -> download
            media != null -> media
            else -> IslandEvent.Idle
        }
        _currentEvent.value = chosen
        _activeActivityIndex.value = candidates
            .indexOfFirst { it.second === chosen }
            .coerceAtLeast(0)
    }

    fun toggleMediaPlayPause() {
        val controller = activeMediaController ?: return
        runCatching {
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
    }

    fun skipToNext() {
        runCatching { activeMediaController?.transportControls?.skipToNext() }
    }

    fun skipToPrevious() {
        runCatching { activeMediaController?.transportControls?.skipToPrevious() }
    }

    fun seekTo(positionMs: Long) {
        runCatching { activeMediaController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    fun openActiveMediaApp() {
        runCatching { activeMediaController?.sessionActivity?.send() }
    }
}
