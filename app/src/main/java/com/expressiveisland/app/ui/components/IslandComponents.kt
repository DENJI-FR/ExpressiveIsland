package com.expressiveisland.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.ui.theme.IslandTokens
import com.expressiveisland.app.ui.theme.expressivePressScale
import kotlin.math.roundToInt

@Composable
fun IslandTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = IslandTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .expressivePressScale(pressedScale = 0.90f)
                .clip(CircleShape)
                .background(palette.iconBadge)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = palette.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = IslandTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.sectionLabel
        )
        trailing?.invoke()
    }
}

@Composable
fun IslandCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = IslandTheme.palette.card,
    border: BorderStroke? = null,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .expressivePressScale(pressedScale = 0.985f)
                        .clip(shape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = backgroundColor,
        border = border
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun IslandDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 18.dp,
    endIndent: Dp = 18.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.8.dp,
        color = IslandTheme.palette.divider
    )
}

@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    backgroundColor: Color = IslandTheme.palette.iconBadge,
    iconTint: Color = IslandTheme.palette.iconTint,
    cornerRadius: Dp? = null
) {
    val shape = if (cornerRadius == null) CircleShape else RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun HalfCircleContrastBadge(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    backgroundColor: Color = IslandTheme.palette.iconBadge,
    tint: Color = IslandTheme.palette.iconTint
) {
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val strokePx = 1.8.dp.toPx()
            val radius = (size.minDimension - strokePx) / 2f
            val topLeft = Offset((size.width - radius * 2f) / 2f, (size.height - radius * 2f) / 2f)
            val ovalSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = tint,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = topLeft,
                size = ovalSize
            )
            drawCircle(
                color = tint,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}

@Composable
fun CapsuleOutlineBadge(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 44.dp,
    backgroundColor: Color = IslandTheme.palette.iconBadge,
    tint: Color = IslandTheme.palette.iconTint
) {
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(10.dp)
                .border(width = 1.8.dp, color = tint, shape = RoundedCornerShape(50))
        )
    }
}

@Composable
fun ShizukuLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF2B3560)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val w = this.size.width
            val h = this.size.height
            val hexPath = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.28f)
                lineTo(w * 0.92f, h * 0.72f)
                lineTo(w * 0.5f, h * 0.96f)
                lineTo(w * 0.08f, h * 0.72f)
                lineTo(w * 0.08f, h * 0.28f)
                close()
            }
            drawPath(hexPath, color = Color(0xFF5D6BB8))

            val headPath = Path().apply {
                moveTo(w * 0.25f, h * 0.62f)
                lineTo(w * 0.28f, h * 0.34f)
                lineTo(w * 0.41f, h * 0.44f)
                lineTo(w * 0.59f, h * 0.44f)
                lineTo(w * 0.72f, h * 0.34f)
                lineTo(w * 0.75f, h * 0.62f)
                quadraticTo(w * 0.75f, h * 0.80f, w * 0.50f, h * 0.80f)
                quadraticTo(w * 0.25f, h * 0.80f, w * 0.25f, h * 0.62f)
                close()
            }
            drawPath(headPath, color = Color(0xFFEAF2FF))
            drawCircle(
                color = Color(0xFF5D6BB8),
                radius = w * 0.045f,
                center = Offset(w * 0.41f, h * 0.61f)
            )
            drawCircle(
                color = Color(0xFF5D6BB8),
                radius = w * 0.045f,
                center = Offset(w * 0.59f, h * 0.61f)
            )
        }
    }
}

@Composable
fun IslandSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = IslandTheme.palette
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> palette.accent
            palette.isDark -> IslandTokens.SwitchOffTrack
            else -> Color(0xFFE5E7EB)
        },
        animationSpec = IslandMotion.effectsSpring(),
        label = "switchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            checked -> Color.Transparent
            palette.isDark -> IslandTokens.SwitchOffBorder
            else -> Color(0xFF9CA3AF)
        },
        animationSpec = IslandMotion.effectsSpring(),
        label = "switchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            checked -> Color.White
            palette.isDark -> IslandTokens.SwitchOffThumb
            else -> Color(0xFF6B7280)
        },
        animationSpec = IslandMotion.effectsSpring(),
        label = "switchThumb"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "switchThumbSize"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "switchThumbOffset"
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(32.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(width = 1.6.dp, color = borderColor, shape = RoundedCornerShape(50))
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
fun StatusBadgeIcon(
    granted: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val palette = IslandTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (granted) palette.statusGreen else palette.statusRed,
        animationSpec = IslandMotion.effectsSpring(),
        label = "statusBadgeBg"
    )
    val icon = if (granted) Icons.Rounded.Check else Icons.Rounded.Close
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (granted) "Granted" else "Not granted",
            tint = Color.White,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun IslandRadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val palette = IslandTheme.palette
    val ringColor by animateColorAsState(
        targetValue = if (selected) palette.accentSoft else palette.textSecondary,
        animationSpec = IslandMotion.effectsSpring(),
        label = "radioColor"
    )
    val dotScale by animateDpAsState(
        targetValue = if (selected) size * 0.50f else 0.dp,
        animationSpec = IslandMotion.bouncyCapsuleSpring(),
        label = "radioDot"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.dp.toPx()
            drawCircle(
                color = ringColor,
                radius = (this.size.minDimension - strokePx) / 2f,
                style = Stroke(width = strokePx)
            )
            if (dotScale > 0.dp) {
                drawCircle(
                    color = ringColor,
                    radius = dotScale.toPx() / 2f
                )
            }
        }
    }
}

@Composable
fun IslandChevronRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
    extraBottomContent: (@Composable () -> Unit)? = null
) {
    val palette = IslandTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        if (extraBottomContent != null) {
            Spacer(modifier = Modifier.height(10.dp))
            extraBottomContent()
        }
    }
}

@Composable
fun IslandToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit
) {
    val palette = IslandTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        IslandSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Pixel Material 3 Expressive segmented selector with a spring-animated sliding pill indicator.
 */
@Composable
fun SegmentedPillSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 50.dp
) {
    val palette = IslandTheme.palette
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.card)
            .padding(4.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex.coerceIn(0, count - 1),
            animationSpec = IslandMotion.spatialSpring(),
            label = "segmentIndicator"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(cornerRadius))
                .background(palette.accent)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val labelColor by animateColorAsState(
                    targetValue = if (selected) palette.onAccent else palette.textPrimary,
                    animationSpec = IslandMotion.effectsSpring(),
                    label = "segmentText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(cornerRadius))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = labelColor
                    )
                }
            }
        }
    }
}

/**
 * Thick Material 3 Expressive slider with vertical bar thumb and subtle track dots,
 * matching the Appearance and Calibration reference screenshots.
 */
@Composable
fun IslandDottedSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    showEndDot: Boolean = false
) {
    val palette = IslandTheme.palette
    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val raw = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val snapped = if (steps > 0) {
                        val stepCount = steps + 1
                        (raw * stepCount).roundToInt().toFloat() / stepCount
                    } else {
                        raw
                    }
                    onValueChange(valueRange.start + snapped * rangeSpan)
                }
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val raw = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val snapped = if (steps > 0) {
                        val stepCount = steps + 1
                        (raw * stepCount).roundToInt().toFloat() / stepCount
                    } else {
                        raw
                    }
                    onValueChange(valueRange.start + snapped * rangeSpan)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeight = 14.dp.toPx()
            val trackY = (size.height - trackHeight) / 2f
            val thumbWidth = 4.dp.toPx()
            val thumbHeight = 32.dp.toPx()
            val gap = 6.dp.toPx()
            val usableWidth = size.width - thumbWidth
            val thumbX = usableWidth * fraction

            // Active track segment (left of thumb)
            val activeEnd = (thumbX - gap).coerceAtLeast(0f)
            if (activeEnd > 2f) {
                drawRoundRect(
                    color = palette.accent,
                    topLeft = Offset(0f, trackY),
                    size = Size(activeEnd, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                )
            }

            // Inactive track segment (right of thumb)
            val inactiveStart = (thumbX + thumbWidth + gap).coerceAtMost(size.width)
            if (size.width - inactiveStart > 2f) {
                drawRoundRect(
                    color = if (palette.isDark) Color(0xFF282B33) else Color(0xFFD6DBE3),
                    topLeft = Offset(inactiveStart, trackY),
                    size = Size(size.width - inactiveStart, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                )
            }

            // Step dots inside track
            if (steps > 0) {
                val totalStops = steps + 1
                for (i in 0..totalStops) {
                    val stopX = (i.toFloat() / totalStops) * usableWidth + thumbWidth / 2f
                    if (stopX < activeEnd - 2.dp.toPx() || stopX > inactiveStart + 2.dp.toPx()) {
                        drawCircle(
                            color = if (stopX < thumbX) palette.onAccent else palette.textSecondary.copy(alpha = 0.7f),
                            radius = 2.dp.toPx(),
                            center = Offset(stopX, size.height / 2f)
                        )
                    }
                }
            } else if (showEndDot && size.width - inactiveStart > 12.dp.toPx()) {
                drawCircle(
                    color = palette.accent,
                    radius = 2.2.dp.toPx(),
                    center = Offset(size.width - 7.dp.toPx(), size.height / 2f)
                )
            }

            // Vertical pill thumb (Material 3 Expressive handle)
            drawRoundRect(
                color = if (enabled) palette.accent else palette.textSecondary,
                topLeft = Offset(thumbX, (size.height - thumbHeight) / 2f),
                size = Size(thumbWidth, thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
            )
        }
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null
) {
    val palette = IslandTheme.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .expressivePressScale(pressedScale = 0.96f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(role = Role.Button, onClick = onClick),
        color = palette.accent,
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = palette.onAccent
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun OutlinedPillActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val palette = IslandTheme.palette
    Surface(
        modifier = modifier
            .expressivePressScale(pressedScale = 0.95f)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (palette.isDark) Color(0xFF0A0C10) else palette.card,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = palette.accentSoft,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = palette.accentSoft
            )
        }
    }
}

@Composable
fun IslandStatusDot(
    color: Color,
    size: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}
