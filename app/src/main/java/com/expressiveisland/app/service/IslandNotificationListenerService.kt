package com.expressiveisland.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveIslandNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postedAtMs: Long
)

class IslandNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var trackedController: MediaController? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestMediaController(controllers)
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentMediaState()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentMediaState()
        }

        override fun onSessionDestroyed() {
            unbindCurrentController()
            refreshActiveMediaSessions()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        IslandEventBus.setNotificationDismissCallback { key ->
            runCatching { cancelNotification(key) }
        }
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        runCatching {
            val component = ComponentName(this, IslandNotificationListenerService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component, mainHandler)
        }
        refreshActiveMediaSessions()
        scanExistingNotifications()
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        IslandEventBus.setNotificationDismissCallback(null)
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        unbindCurrentController()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        IslandEventBus.setNotificationDismissCallback(null)
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        unbindCurrentController()
        _isConnected.value = false
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = bigText.ifBlank { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty() }
        val appName = resolveAppName(sbn.packageName)
        val iconBitmap = extractNotificationIcon(notification)

        // 1. Incoming / ongoing call detection
        if (isCallNotification(notification)) {
            val caller = title.ifBlank { appName }
            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val statusText = text.ifBlank { if (isOngoing) "Ongoing call" else "Incoming call" }
            val callEvent = IslandEvent.Call(
                key = sbn.key,
                packageName = sbn.packageName,
                callerName = caller,
                statusText = statusText,
                isIncoming = !isOngoing,
                icon = iconBitmap,
                contentIntent = notification.contentIntent
            )
            IslandEventBus.setActiveCall(callEvent)
            return
        }

        // 2. Ongoing timer / stopwatch / alarm detection
        if (isTimerNotification(sbn.packageName, notification, title, text)) {
            val countDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
            val baseEpoch = notification.`when`.takeIf { it > 0L } ?: System.currentTimeMillis()
            val timerEvent = IslandEvent.OngoingTimer(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title.ifBlank { "Timer" },
                baseEpochMs = baseEpoch,
                countDown = countDown,
                contentIntent = notification.contentIntent
            )
            IslandEventBus.setActiveTimer(timerEvent)
            return
        }

        // 3. Download / progress notification detection
        val maxProgress = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        if (isOngoing && (maxProgress > 0 || indeterminate) &&
            (notification.category == Notification.CATEGORY_PROGRESS ||
                "$title $text".contains("download", ignoreCase = true) ||
                "$title $text".contains("upload", ignoreCase = true) ||
                "$title $text".contains("install", ignoreCase = true) ||
                "$title $text".contains("updating", ignoreCase = true))
        ) {
            val downloadEvent = IslandEvent.Download(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title.ifBlank { appName },
                text = text,
                progress = progress,
                maxProgress = maxProgress,
                indeterminate = indeterminate,
                icon = iconBitmap,
                contentIntent = notification.contentIntent
            )
            IslandEventBus.setActiveDownload(downloadEvent)
            return
        }

        // 4. Skip media style notifications (handled directly via MediaSessionManager)
        if (notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        ) {
            refreshActiveMediaSessions()
            return
        }

        // 5. Regular incoming notifications (with inline RemoteInput reply extraction!)
        if (title.isBlank() && text.isBlank()) return
        val activeNotif = ActiveIslandNotification(
            packageName = sbn.packageName,
            title = title,
            text = text,
            postedAtMs = sbn.postTime
        )
        _latestActivity.value = activeNotif

        val replyAction = extractReplyAction(notification)
        val notifEvent = IslandEvent.Notification(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title.ifBlank { appName },
            text = text,
            icon = iconBitmap,
            contentIntent = notification.contentIntent,
            replyAction = replyAction,
            postedAtMs = sbn.postTime
        )
        IslandEventBus.setLatestNotification(notifEvent)
        IslandEventBus.emitTransient(notifEvent)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val current = _latestActivity.value
        if (current != null && current.packageName == sbn.packageName) {
            _latestActivity.value = null
        }
        IslandEventBus.clearCallIfKey(sbn.key)
        IslandEventBus.clearTimerIfKey(sbn.key)
        IslandEventBus.clearDownloadIfKey(sbn.key)
        IslandEventBus.clearNotificationIfKey(sbn.key)
        refreshActiveMediaSessions()
    }

    private fun extractReplyAction(notification: Notification): RemoteInputReplyAction? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val remoteInputs = action.remoteInputs
            val actionIntent = action.actionIntent
            if (remoteInputs != null && remoteInputs.isNotEmpty() && actionIntent != null) {
                val primary = remoteInputs.firstOrNull { it.allowFreeFormInput } ?: remoteInputs.first()
                return RemoteInputReplyAction(
                    label = action.title?.toString()?.ifBlank { "Reply" } ?: "Reply",
                    pendingIntent = actionIntent,
                    remoteInputs = remoteInputs.toList(),
                    primaryResultKey = primary.resultKey
                )
            }
        }
        return null
    }

    private fun scanExistingNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        active.forEach { sbn ->
            val n = sbn.notification ?: return@forEach
            val maxProgress = n.extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
            if (isCallNotification(n) ||
                maxProgress > 0 ||
                isTimerNotification(
                    sbn.packageName,
                    n,
                    n.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                    n.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                )
            ) {
                onNotificationPosted(sbn)
            }
        }
    }

    private fun refreshActiveMediaSessions() {
        val manager = mediaSessionManager ?: return
        val component = ComponentName(this, IslandNotificationListenerService::class.java)
        val controllers = runCatching { manager.getActiveSessions(component) }.getOrNull()
        bindBestMediaController(controllers)
    }

    private fun bindBestMediaController(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            unbindCurrentController()
            IslandEventBus.setMediaSession(null, null)
            return
        }

        val best = controllers.firstOrNull {
            val s = it.playbackState?.state
            s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        } ?: controllers.firstOrNull()

        if (best == null) {
            unbindCurrentController()
            IslandEventBus.setMediaSession(null, null)
            return
        }

        if (trackedController?.sessionToken != best.sessionToken) {
            unbindCurrentController()
            trackedController = best
            runCatching { best.registerCallback(controllerCallback, mainHandler) }
        }
        pushCurrentMediaState()
    }

    private fun unbindCurrentController() {
        trackedController?.let { controller ->
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
        trackedController = null
    }

    private fun pushCurrentMediaState() {
        val controller = trackedController
        if (controller == null) {
            IslandEventBus.setMediaSession(null, null)
            return
        }

        val playbackState = controller.playbackState
        val metadata = controller.metadata
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE

        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            IslandEventBus.setMediaSession(controller, null)
            return
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: resolveAppName(controller.packageName)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val artRaw = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val artScaled = artRaw?.let { scaleBitmapIfNeeded(it, 180) }

        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val speed = playbackState?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING

        val playback = IslandEvent.MediaPlayback(
            packageName = controller.packageName,
            title = title,
            artist = artist,
            albumArt = artScaled,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            playbackSpeed = speed,
            updatedAtElapsedMs = SystemClock.elapsedRealtime()
        )
        IslandEventBus.setMediaSession(controller, playback)
    }

    private fun isCallNotification(notification: Notification): Boolean {
        if (notification.category == Notification.CATEGORY_CALL) return true
        val template = notification.extras?.getString(Notification.EXTRA_TEMPLATE) ?: ""
        return template.contains("CallStyle", ignoreCase = true)
    }

    private fun isTimerNotification(
        pkg: String,
        notification: Notification,
        title: String,
        text: String
    ): Boolean {
        val extras = notification.extras ?: return false
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        if (!isOngoing) return false
        if (notification.category == Notification.CATEGORY_ALARM ||
            notification.category == "stopwatch"
        ) {
            return true
        }
        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        if (!usesChronometer) return false
        val hint = "$pkg $title $text".lowercase()
        return hint.contains("timer") || hint.contains("stopwatch") ||
            hint.contains("clock") || hint.contains("alarm") || hint.contains("deskclock")
    }

    private fun resolveAppName(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg)
    }

    private fun extractNotificationIcon(notification: Notification): Bitmap? {
        val largeIcon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            notification.getLargeIcon()?.let { loadIconBitmap(it) }
        } else {
            @Suppress("DEPRECATION")
            notification.largeIcon
        }
        if (largeIcon != null) return scaleBitmapIfNeeded(largeIcon, 128)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            notification.smallIcon?.let { loadIconBitmap(it) }?.let { scaleBitmapIfNeeded(it, 96) }
        } else {
            null
        }
    }

    private fun loadIconBitmap(icon: Icon): Bitmap? {
        return runCatching {
            val drawable = icon.loadDrawable(this) ?: return null
            drawableToBitmap(drawable, 128)
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return scaleBitmapIfNeeded(drawable.bitmap, sizePx)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }

    private fun scaleBitmapIfNeeded(src: Bitmap, maxDimPx: Int): Bitmap {
        if (src.width <= maxDimPx && src.height <= maxDimPx) return src
        val ratio = minOf(maxDimPx.toFloat() / src.width, maxDimPx.toFloat() / src.height)
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(src, w, h, true) }.getOrDefault(src)
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _latestActivity = MutableStateFlow<ActiveIslandNotification?>(null)
        val latestActivity: StateFlow<ActiveIslandNotification?> = _latestActivity.asStateFlow()
    }
}
