package com.expressiveisland.app.ui.components

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.expressiveisland.app.ui.theme.expressivePressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

private val DefaultAmbientStart = Color(0xFF4A2B30)
private val DefaultAmbientEnd = Color(0xFF1E2228)
private val WavyPlayedBlue = Color(0xFF9CC9FF)

/**
 * Frosted glassmorphism Expanded Music Card matching Android 13-15 Material You media player:
 * - Dynamic Palette-extracted ambient gradient + RenderEffect blur backdrop (API 31+) + hairline border
 * - 68dp rounded-square album art with shadow and translucent border
 * - Animated wavy/squiggly Canvas seekbar (flattens when paused) + tabular timestamps
 * - Inline real AudioManager STREAM_MUSIC volume pill slider
 * - Previous (48dp), solid white Play/Pause (64dp), Next (48dp), and animated waveform shortcut
 */
@Composable
fun ExpandedMediaPlayerCard(
    title: String,
    artist: String,
    albumArt: Bitmap?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    updatedAtElapsedMs: Long,
    playbackSpeed: Float = 1f,
    cornerRadiusDp: Dp = 36.dp,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenSourceOrOutput: () -> Unit,
    modifier: Modifier = Modifier,
    onHeaderClick: (() -> Unit)? = null
) {
    val context = LocalContext.current

    // 1. Dynamic ambient color extracted off the main thread via AndroidX Palette
    var accentPair by remember(albumArt) {
        mutableStateOf(DefaultAmbientStart to DefaultAmbientEnd)
    }
    LaunchedEffect(albumArt) {
        accentPair = if (albumArt != null && !albumArt.isRecycled) {
            withContext(Dispatchers.Default) {
                extractAmbientColors(albumArt)
            }
        } else {
            DefaultAmbientStart to DefaultAmbientEnd
        }
    }

    // 2. Live playback position ticker
    var tickerElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(isPlaying, updatedAtElapsedMs, playbackSpeed) {
        tickerElapsedMs = SystemClock.elapsedRealtime()
        while (isPlaying) {
            delay(120L)
            tickerElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    val safeDuration = durationMs.coerceAtLeast(0L)
    val livePositionMs = if (isPlaying && safeDuration > 0L) {
        val delta = ((tickerElapsedMs - updatedAtElapsedMs).coerceAtLeast(0L) * playbackSpeed).toLong()
        (positionMs + delta).coerceIn(0L, safeDuration)
    } else {
        positionMs.coerceIn(0L, safeDuration.coerceAtLeast(positionMs))
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val displayFraction = when {
        isScrubbing -> scrubFraction.coerceIn(0f, 1f)
        safeDuration > 0L -> (livePositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val displayedPosMs = if (isScrubbing && safeDuration > 0L) {
        (safeDuration * scrubFraction).roundToLong()
    } else {
        livePositionMs
    }
    val remainingMs = (safeDuration - displayedPosMs).coerceAtLeast(0L)

    // 3. Real AudioManager media volume binding + live ContentObserver sync
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var volumeFraction by remember(audioManager) {
        val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        mutableFloatStateOf((current.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f))
    }
    DisposableEffect(context, audioManager) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: return
                volumeFraction = (cur.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                observer
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    val shape = RoundedCornerShape(cornerRadiusDp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.18f), shape = shape)
    ) {
        // Frosted / ambient blurred backdrop layer only (never blurs foreground text or controls)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(28.dp)
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentPair.first.copy(alpha = 0.88f),
                                accentPair.second.copy(alpha = 0.82f),
                                Color(0xFF14171D).copy(alpha = 0.88f)
                            ),
                            start = Offset.Zero,
                            end = Offset(900f, 900f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentPair.first.copy(alpha = 0.48f),
                                Color.Transparent
                            ),
                            center = Offset(180f, 120f),
                            radius = 650f
                        )
                    )
            )
        }

        // Subtle crisp dark scrim ensuring accessible contrast over bright album art
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.24f))
        )

        // Foreground sharp content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Top Header Row: 68dp album art + bold title + muted artist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .shadow(elevation = 10.dp, shape = RoundedCornerShape(18.dp), clip = false)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                        .background(accentPair.first.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (albumArt != null && !albumArt.isRecycled) {
                        Image(
                            bitmap = albumArt.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Not playing" },
                        color = Color.White,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = artist.ifBlank { "Unknown artist" },
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Wavy / Squiggly Seekbar (Material You style)
            WavySeekbar(
                progress = displayFraction,
                isPlaying = isPlaying,
                enabled = safeDuration > 0L,
                onValueChange = { fraction ->
                    isScrubbing = true
                    scrubFraction = fraction
                },
                onValueChangeFinished = {
                    if (safeDuration > 0L) {
                        onSeekTo((safeDuration * scrubFraction).roundToLong())
                    }
                    isScrubbing = false
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Timestamp Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatPlayerTime(displayedPosMs),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = if (safeDuration > 0L) "-${formatPlayerTime(remainingMs)}" else "-0:00",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Inline Pill Volume Control Bar wired directly to AudioManager.STREAM_MUSIC
            InlineVolumeSlider(
                fraction = volumeFraction,
                onFractionChange = { newFrac ->
                    val clamped = newFrac.coerceIn(0f, 1f)
                    volumeFraction = clamped
                    val targetVol = (clamped * maxVolume).roundToInt().coerceIn(0, maxVolume)
                    runCatching {
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                    }
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Bottom Media Controls Row: center Previous / white Play-Pause / Next + far-right waveform
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(0.88f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onPrevious),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .expressivePressScale(0.90f)
                            .shadow(elevation = 6.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(0.88f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .expressivePressScale(0.88f)
                            .clip(CircleShape)
                            .clickable {
                                onOpenSourceOrOutput()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedWaveformIcon(isPlaying = isPlaying, tint = Color.White.copy(alpha = 0.90f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WavySeekbar(
    progress: Float,
    isPlaying: Boolean,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val amplitudeFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "waveAmp"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wavePhase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(frac)
                    onValueChangeFinished()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onValueChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onValueChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    },
                    onDragEnd = { onValueChangeFinished() },
                    onDragCancel = { onValueChangeFinished() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val strokePx = 3.dp.toPx()
            val thumbRadius = 5.dp.toPx()
            val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
            val thumbX = thumbRadius + usableWidth * progress.coerceIn(0f, 1f)

            // Unplayed straight translucent track
            if (size.width - thumbX > thumbRadius) {
                drawLine(
                    color = Color.White.copy(alpha = 0.30f),
                    start = Offset(thumbX, cy),
                    end = Offset(size.width - thumbRadius, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            // Played animated sine-wave portion (smoothly flattens when paused)
            val startX = thumbRadius
            val endX = thumbX
            if (endX > startX) {
                val wavelengthPx = 28.dp.toPx()
                val maxAmpPx = 3.8.dp.toPx() * amplitudeFactor
                val path = Path()
                val step = 2.dp.toPx()
                var x = startX
                path.moveTo(x, cy + sin(((x - startX) / wavelengthPx) * (2f * PI).toFloat() - phase) * maxAmpPx)
                while (x < endX) {
                    x = (x + step).coerceAtMost(endX)
                    // Taper wave near the thumb so it joins seamlessly
                    val taper = ((endX - x) / 14.dp.toPx()).coerceIn(0f, 1f)
                    val y = cy + sin(((x - startX) / wavelengthPx) * (2f * PI).toFloat() - phase) * maxAmpPx * taper
                    path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = WavyPlayedBlue,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Solid white 10dp diameter thumb
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = Offset(thumbX, cy)
            )
        }
    }
}

@Composable
private fun InlineVolumeSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit
) {
    val icon = when {
        fraction <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
        fraction < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    val shape = RoundedCornerShape(21.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.15f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onFractionChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onFractionChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onFractionChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val fillWidth = maxWidth * fraction.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .width(fillWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(Color.White.copy(alpha = 0.35f))
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Volume",
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Volume",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AnimatedWaveformIcon(
    isPlaying: Boolean,
    tint: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mediaWaveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveformPhase"
    )
    val baseHeights = listOf(0.45f, 0.78f, 1.0f, 0.65f, 0.40f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        baseHeights.forEachIndexed { index, base ->
            val h = if (isPlaying) {
                val wave = sin(phase + index * 1.15f) * 0.5f + 0.5f
                (6f + 13f * (base * 0.55f + wave * 0.45f)).dp
            } else {
                (6f + 7f * base).dp
            }
            Box(
                modifier = Modifier
                    .width(2.6.dp)
                    .height(h)
                    .clip(RoundedCornerShape(50))
                    .background(tint)
            )
        }
    }
}

private fun extractAmbientColors(bitmap: Bitmap): Pair<Color, Color> {
    return runCatching {
        val palette = Palette.from(bitmap)
            .maximumColorCount(12)
            .generate()
        val dominantInt = palette.getDarkVibrantColor(
            palette.getVibrantColor(
                palette.getDarkMutedColor(
                    palette.getMutedColor(
                        palette.getDominantColor(0xFF4A2B30.toInt())
                    )
                )
            )
        )
        val secondaryInt = palette.getDarkMutedColor(
            palette.getMutedColor(0xFF1E2228.toInt())
        )
        val start = darkenIfTooBright(Color(dominantInt))
        val end = darkenIfTooBright(Color(secondaryInt)).copy(alpha = 1f)
        start to end
    }.getOrDefault(DefaultAmbientStart to DefaultAmbientEnd)
}

private fun darkenIfTooBright(color: Color): Color {
    return if (color.luminance() > 0.45f) {
        Color(
            red = color.red * 0.48f,
            green = color.green * 0.48f,
            blue = color.blue * 0.48f,
            alpha = 1f
        )
    } else {
        color.copy(alpha = 1f)
    }
}

fun openAudioOutputSwitcher(context: Context): Boolean {
    val outputIntent = Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(outputIntent) }.isSuccess) return true
    val bluetoothSettings = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(bluetoothSettings) }.isSuccess
}

private fun formatPlayerTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
