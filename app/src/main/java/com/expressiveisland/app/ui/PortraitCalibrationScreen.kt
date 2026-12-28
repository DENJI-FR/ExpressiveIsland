package com.expressiveisland.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expressiveisland.app.model.DisplayProfileConfig
import com.expressiveisland.app.model.ExpandedCardPosition
import com.expressiveisland.app.model.HorizontalAlignment
import com.expressiveisland.app.ui.components.CapsulePreviewState
import com.expressiveisland.app.ui.components.ExpressiveCapsulePreview
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDottedSlider
import com.expressiveisland.app.ui.components.IslandRadioIndicator
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.components.SegmentedPillSelector
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.ui.theme.expressivePressScale
import kotlin.math.roundToInt

@Composable
fun ProfileCalibrationScreen(
    title: String,
    subtitle: String,
    sectionTitle: String,
    initialConfig: DisplayProfileConfig,
    onBack: () -> Unit,
    onSave: (DisplayProfileConfig) -> Unit
) {
    val palette = IslandTheme.palette
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }

    val selectedAlignment = HorizontalAlignment.fromName(draft.horizontalAlignment)
    val previewOffsetX by animateDpAsState(
        targetValue = (draft.horizontalOffsetDp * 0.6f).dp,
        animationSpec = IslandMotion.spatialSpring(),
        label = "calOffsetX"
    )
    val previewOffsetY by animateDpAsState(
        targetValue = (draft.verticalOffsetDp * 0.35f).dp,
        animationSpec = IslandMotion.spatialSpring(),
        label = "calOffsetY"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Live calibration pill indicator matching screenshots 1 & 5
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 16.dp, end = 16.dp),
            contentAlignment = when (selectedAlignment) {
                HorizontalAlignment.LEFT -> Alignment.CenterStart
                HorizontalAlignment.CENTRE -> Alignment.Center
                HorizontalAlignment.RIGHT -> Alignment.CenterEnd
            }
        ) {
            ExpressiveCapsulePreview(
                state = CapsulePreviewState.RECORDING,
                baseWidthDp = (108 + draft.capsuleWidthDeltaDp).coerceIn(72, 190),
                capsuleHeightDp = (36 + draft.capsuleHeightDeltaDp).coerceIn(26, 54).dp,
                outlineEnabled = true,
                outlineThicknessDp = 1,
                outlineColor = Color(0xFF262A34),
                animatedHighlight = false,
                highlightColor = palette.accent,
                modifier = Modifier.offset(x = previewOffsetX, y = previewOffsetY)
            )
        }

        IslandTopBar(title = title, onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                SectionHeader(title = sectionTitle, modifier = Modifier.padding(horizontal = 0.dp))
                Text(
                    text = "Horizontal alignment",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                SegmentedPillSelector(
                    options = HorizontalAlignment.entries.map { it.displayName },
                    selectedIndex = HorizontalAlignment.entries.indexOf(selectedAlignment),
                    cornerRadius = 14.dp,
                    onSelect = { index ->
                        draft = draft.copy(
                            horizontalAlignment = HorizontalAlignment.entries[index].name
                        )
                    }
                )
            }

            item {
                CalibrationSliderRow(
                    label = "Horizontal offset",
                    value = draft.horizontalOffsetDp,
                    range = -120..120,
                    decrementIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    incrementIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onValueChange = { draft = draft.copy(horizontalOffsetDp = it) }
                )
            }

            item {
                CalibrationSliderRow(
                    label = "Vertical offset",
                    value = draft.verticalOffsetDp,
                    range = -40..60,
                    decrementIcon = Icons.Rounded.ArrowUpward,
                    incrementIcon = Icons.Rounded.ArrowDownward,
                    onValueChange = { draft = draft.copy(verticalOffsetDp = it) }
                )
            }

            item {
                CalibrationSliderRow(
                    label = "Capsule width",
                    value = draft.capsuleWidthDeltaDp,
                    range = -30..90,
                    decrementIcon = Icons.Rounded.UnfoldLess,
                    incrementIcon = Icons.Rounded.UnfoldMore,
                    onValueChange = { draft = draft.copy(capsuleWidthDeltaDp = it) }
                )
            }

            item {
                CalibrationSliderRow(
                    label = "Capsule height",
                    value = draft.capsuleHeightDeltaDp,
                    range = -12..24,
                    decrementIcon = Icons.Rounded.UnfoldLess,
                    incrementIcon = Icons.Rounded.UnfoldMore,
                    onValueChange = { draft = draft.copy(capsuleHeightDeltaDp = it) }
                )
            }

            item {
                IslandCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Expanded card position",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Choose whether expanded cards avoid or overlap the camera cut-out. This setting is saved separately for each display profile.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        ExpandedCardPosition.entries.forEach { pos ->
                            val selected = ExpandedCardPosition.fromName(draft.expandedCardPosition) == pos
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) palette.navyCard else Color.Transparent)
                                    .clickable { draft = draft.copy(expandedCardPosition = pos.name) }
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IslandRadioIndicator(selected = selected)
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = pos.displayName,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .expressivePressScale(0.95f)
                    .clip(RoundedCornerShape(50))
                    .clickable { draft = DisplayProfileConfig(enabled = draft.enabled) },
                color = palette.navyCard,
                shape = RoundedCornerShape(50)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .expressivePressScale(0.95f)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        onSave(draft)
                        onBack()
                    },
                color = palette.accent,
                shape = RoundedCornerShape(50)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    decrementIcon: ImageVector,
    incrementIcon: ImageVector,
    onValueChange: (Int) -> Unit
) {
    val palette = IslandTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = "$value dp",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NudgeButton(
                icon = decrementIcon,
                onClick = { onValueChange((value - 1).coerceIn(range)) }
            )
            Spacer(modifier = Modifier.width(12.dp))
            IslandDottedSlider(
                value = value.toFloat(),
                valueRange = range.first.toFloat()..range.last.toFloat(),
                showEndDot = true,
                modifier = Modifier.weight(1f),
                onValueChange = { onValueChange(it.roundToInt().coerceIn(range)) }
            )
            Spacer(modifier = Modifier.width(12.dp))
            NudgeButton(
                icon = incrementIcon,
                onClick = { onValueChange((value + 1).coerceIn(range)) }
            )
        }
    }
}

@Composable
private fun NudgeButton(
    icon: ImageVector,
    onClick: () -> Unit
) {
    val palette = IslandTheme.palette
    Box(
        modifier = Modifier
            .size(46.dp)
            .expressivePressScale(0.88f)
            .clip(CircleShape)
            .background(palette.card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}
