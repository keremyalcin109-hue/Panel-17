package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MediaPreviewState
import com.example.model.QuickTileUiState
import com.example.model.SystemStatusSnapshot
import com.example.model.TileSize
import com.example.ui.theme.LocalPanelShadeTokens
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ExpressivePillSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    icon: ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val tokens = LocalPanelShadeTokens.current
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var localValue by remember(value) { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    val animatedFill by animateFloatAsState(
        targetValue = if (isDragging) localValue else value.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "slider_fill"
    )
    val thumbWidthDp by animateDpAsState(
        targetValue = if (isDragging) 3.5.dp else 5.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "thumb_width"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag(testTag)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val minPad = 40.dp.toPx()
                        val usable = (size.width - minPad).coerceAtLeast(1f)
                        val frac = ((offset.x - minPad * 0.5f) / usable).coerceIn(0.02f, 1f)
                        localValue = frac
                        onValueChange(frac)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val minPad = 40.dp.toPx()
                            val usable = (size.width - minPad).coerceAtLeast(1f)
                            val frac = ((offset.x - minPad * 0.5f) / usable).coerceIn(0.02f, 1f)
                            localValue = frac
                            onValueChange(frac)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val minPad = 40.dp.toPx()
                            val usable = (size.width - minPad).coerceAtLeast(1f)
                            val frac = ((change.position.x - minPad * 0.5f) / usable).coerceIn(0.02f, 1f)
                            localValue = frac
                            onValueChange(frac)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val containerWidth = maxWidth
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeight = 40.dp.toPx()
                val trackTop = (size.height - trackHeight) / 2f
                val trackBottom = trackTop + trackHeight
                val outerRadius = trackHeight / 2f
                val innerRadius = 5.dp.toPx()
                val gap = 4.5.dp.toPx()
                val thumbW = thumbWidthDp.toPx()
                val thumbH = 48.dp.toPx()
                val thumbTop = (size.height - thumbH) / 2f

                val minThumbX = 48.dp.toPx()
                val maxThumbX = (size.width - thumbW / 2f - 2.dp.toPx()).coerceAtLeast(minThumbX)
                val thumbX = minThumbX + (maxThumbX - minThumbX) * animatedFill

                val activeEnd = (thumbX - thumbW / 2f - gap).coerceAtLeast(trackHeight)
                val inactiveStart = thumbX + thumbW / 2f + gap

                // Active left pill track with inner cut corner
                val activePath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(0f, trackTop, activeEnd, trackBottom),
                            topLeft = CornerRadius(outerRadius, outerRadius),
                            bottomLeft = CornerRadius(outerRadius, outerRadius),
                            topRight = CornerRadius(innerRadius, innerRadius),
                            bottomRight = CornerRadius(innerRadius, innerRadius)
                        )
                    )
                }
                drawPath(path = activePath, color = tokens.sliderFill)

                // Inactive right track + Material 3 Expressive stop indicator dot
                if (size.width - inactiveStart > innerRadius * 2f) {
                    val inactivePath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(inactiveStart, trackTop, size.width, trackBottom),
                                topLeft = CornerRadius(innerRadius, innerRadius),
                                bottomLeft = CornerRadius(innerRadius, innerRadius),
                                topRight = CornerRadius(outerRadius, outerRadius),
                                bottomRight = CornerRadius(outerRadius, outerRadius)
                            )
                        )
                    }
                    drawPath(path = inactivePath, color = tokens.sliderTrack)

                    if (size.width - inactiveStart > 22.dp.toPx()) {
                        drawCircle(
                            color = tokens.sliderFill.copy(alpha = 0.75f),
                            radius = 2.2.dp.toPx(),
                            center = Offset(size.width - 14.dp.toPx(), size.height / 2f)
                        )
                    }
                }

                // Vertical Expressive Pill Handle (Thumb)
                drawRoundRect(
                    color = tokens.sliderFill,
                    topLeft = Offset(thumbX - thumbW / 2f, thumbTop),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
                )
            }

            // Icon anchored cleanly inside the left cap of the active bar
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tokens.sliderIconOnFill,
                modifier = Modifier
                    .padding(start = 13.dp)
                    .size(20.dp)
            )

            // Transient percentage readout pill only while actively dragging
            androidx.compose.animation.AnimatedVisibility(
                visible = isDragging,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (-14).dp)
                    .padding(end = 6.dp)
            ) {
                val pct = (animatedFill * 100f).roundToInt()
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    tonalElevation = 4.dp
                ) {
                    Text(
                        text = "%$pct",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (trailingAction != null) {
            trailingAction()
        }
    }
}

@Composable
fun BrightnessAndVolumeBar(
    status: SystemStatusSnapshot,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenVolumePanel: () -> Unit,
    showVolumeSlider: Boolean = true
) {
    val brightnessIcon = when {
        status.brightnessNormalized < 0.33f -> Icons.Rounded.BrightnessLow
        status.brightnessNormalized < 0.68f -> Icons.Rounded.BrightnessMedium
        else -> Icons.Rounded.BrightnessHigh
    }
    val volumeIcon = when {
        status.mediaVolumeNormalized <= 0.02f -> Icons.AutoMirrored.Rounded.VolumeOff
        status.mediaVolumeNormalized < 0.48f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExpressivePillSlider(
            value = status.brightnessNormalized,
            onValueChange = onBrightnessChange,
            icon = brightnessIcon,
            label = stringResource(R.string.brightness_label),
            testTag = "brightness_slider"
        )
        if (showVolumeSlider) {
            ExpressivePillSlider(
                value = status.mediaVolumeNormalized,
                onValueChange = onVolumeChange,
                icon = volumeIcon,
                label = stringResource(R.string.media_volume_label),
                testTag = "volume_slider",
                trailingAction = {
                    Surface(
                        onClick = onOpenVolumePanel,
                        shape = CircleShape,
                        color = LocalPanelShadeTokens.current.sliderTrack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_volume_panel_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.media_volume_label),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveQuickTile(
    tile: QuickTileUiState,
    systemStatus: SystemStatusSnapshot,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalPanelShadeTokens.current
    val haptic = LocalHapticFeedback.current

    val containerColor by animateColorAsState(
        targetValue = if (tile.isActive) tokens.tileActive else tokens.tileInactive,
        animationSpec = tween(220),
        label = "tile_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (tile.isActive) tokens.tileActiveContent else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(220),
        label = "tile_fg"
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (tile.isActive) tokens.tileActiveSecondaryText else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "tile_sub"
    )
    // Android 17 Material 3 Expressive shape morphing: pill when inactive, crisp rounded squircle when active
    val cornerRadius by animateDpAsState(
        targetValue = if (tile.isActive) 22.dp else 34.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "tile_corner"
    )

    val icon = tileIconFor(tile.id, tile.isActive, systemStatus)

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .minimumInteractiveComponentSize()
            .testTag("qs_tile_${tile.id.name.lowercase()}")
            .combinedClickable(
                onClick = {
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onClick()
                },
                onLongClick = {
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onLongClick()
                }
            )
    ) {
        if (tile.size == TileSize.WIDE) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (tile.isActive) contentColor.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tile.title,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = tile.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (tile.hasDetailSheet) {
                    IconButton(
                        onClick = onLongClick,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("qs_detail_${tile.id.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "${tile.title} detayları",
                            tint = subtitleColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            // Compact 1x1 squircle/pill tile
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tile.title,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun QuickSettingsGrid(
    tiles: List<QuickTileUiState>,
    systemStatus: SystemStatusSnapshot,
    hapticsEnabled: Boolean,
    isExpanded: Boolean,
    onTileClick: (QuickTileUiState) -> Unit,
    onTileLongClick: (QuickTileUiState) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleTiles = remember(tiles, isExpanded) {
        val enabled = tiles.filter { it.isEnabledInGrid }
        if (isExpanded) enabled else enabled.take(4)
    }

    // Pack tiles cleanly into 4-column rows (WIDE = 2 cols, COMPACT = 1 col)
    val rows = remember(visibleTiles) {
        val packed = mutableListOf<List<QuickTileUiState>>()
        var currentRow = mutableListOf<QuickTileUiState>()
        var span = 0
        for (tile in visibleTiles) {
            val tileSpan = if (tile.size == TileSize.WIDE) 2 else 1
            if (span + tileSpan > 4) {
                packed.add(currentRow)
                currentRow = mutableListOf(tile)
                span = tileSpan
            } else {
                currentRow.add(tile)
                span += tileSpan
            }
        }
        if (currentRow.isNotEmpty()) packed.add(currentRow)
        packed
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowTiles ->
            val usedSpan = rowTiles.sumOf { if (it.size == TileSize.WIDE) 2 else 1 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    val weight = if (tile.size == TileSize.WIDE) 2f else 1f
                    ExpressiveQuickTile(
                        tile = tile,
                        systemStatus = systemStatus,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onTileClick(tile) },
                        onLongClick = { onTileLongClick(tile) },
                        modifier = Modifier.weight(weight)
                    )
                }
                if (usedSpan < 4) {
                    Spacer(modifier = Modifier.weight((4 - usedSpan).toFloat()))
                }
            }
        }
    }
}

@Composable
fun MediaControlCard(
    mediaState: MediaPreviewState,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOutputClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalPanelShadeTokens.current
    val infiniteTransition = rememberInfiniteTransition(label = "squiggly_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val playCorner by animateDpAsState(
        targetValue = if (mediaState.isPlaying) 14.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.7f),
        label = "play_corner"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackBgColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = tokens.notificationCard,
        modifier = modifier
            .fillMaxWidth()
            .testTag("media_control_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaState.trackTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaState.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOutputClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.testTag("media_output_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speaker,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = mediaState.outputDevice,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Signature Android squiggly/wavy progress bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = mediaState.elapsedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(18.dp)
                ) {
                    val midY = size.height / 2f
                    val progressX = (size.width * mediaState.progress.coerceIn(0.05f, 1f))
                    val amplitude = if (mediaState.isPlaying) 3.5.dp.toPx() else 0f
                    val wavelength = 18.dp.toPx()

                    if (progressX < size.width) {
                        drawLine(
                            color = trackBgColor,
                            start = Offset(progressX, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    val path = Path()
                    val step = 3f
                    var x = 0f
                    path.moveTo(0f, midY)
                    while (x <= progressX) {
                        val y = if (amplitude > 0f) {
                            midY + sin((x / wavelength) * 2f * PI.toFloat() - phase) * amplitude
                        } else {
                            midY
                        }
                        path.lineTo(x, y)
                        x += step
                    }
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 4.5.dp.toPx(),
                        center = Offset(progressX, midY)
                    )
                }

                Text(
                    text = mediaState.durationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("media_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.media_prev_cd),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(playCorner))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onTogglePlay)
                        .testTag("media_play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.media_play_cd),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("media_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.media_next_cd),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
