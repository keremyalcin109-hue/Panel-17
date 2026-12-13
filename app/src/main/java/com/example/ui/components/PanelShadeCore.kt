package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MediaPreviewState
import com.example.model.PanelMode
import com.example.model.PanelNotificationItem
import com.example.model.QuickTileUiState
import com.example.model.SystemStatusSnapshot
import com.example.ui.theme.LocalPanelShadeTokens

@Composable
fun PanelShadeCoreBody(
    activeMode: PanelMode,
    isQuickSettingsExpanded: Boolean,
    systemStatus: SystemStatusSnapshot,
    tiles: List<QuickTileUiState>,
    notifications: List<PanelNotificationItem>,
    expandedNotificationKeys: Set<String>,
    mediaState: MediaPreviewState,
    hapticsEnabled: Boolean,
    showMediaCard: Boolean,
    showEditorAndSettingsButtons: Boolean = true,
    topContent: (@Composable () -> Unit)? = null,
    onSetPanelMode: (PanelMode) -> Unit,
    onToggleExpandQs: () -> Unit,
    onOpenEditTiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPowerMenu: () -> Unit,
    onTileClick: (QuickTileUiState) -> Unit,
    onTileLongClick: (QuickTileUiState) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onOpenVolumePanel: () -> Unit,
    onToggleMediaPlay: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaNext: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onSendTestNotification: () -> Unit,
    onToggleNotificationExpand: (String) -> Unit,
    onOpenNotification: (PanelNotificationItem) -> Unit,
    onDismissNotification: (PanelNotificationItem) -> Unit,
    onClearAllNotifications: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalPanelShadeTokens.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.shadeBackdrop,
                        tokens.shadeBackdrop.copy(alpha = (tokens.shadeBackdrop.alpha + 0.06f).coerceAtMost(0.99f))
                    )
                )
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 680.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                Android17StatusHeader(
                    systemStatus = systemStatus,
                    activeMode = activeMode,
                    isQuickSettingsExpanded = isQuickSettingsExpanded,
                    showEditorAndSettingsButtons = showEditorAndSettingsButtons,
                    onToggleExpandQs = onToggleExpandQs,
                    onOpenEditTiles = onOpenEditTiles,
                    onOpenSettings = onOpenSettings,
                    onOpenPowerMenu = onOpenPowerMenu
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isExpandedScreen && activeMode == PanelMode.UNIFIED) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            topContent?.invoke()
                            ControlsColumnContent(
                                systemStatus = systemStatus,
                                tiles = tiles,
                                mediaState = mediaState,
                                hapticsEnabled = hapticsEnabled,
                                showMediaCard = showMediaCard,
                                isExpandedQs = true,
                                showExpandToggle = false,
                                onToggleQsExpanded = onToggleExpandQs,
                                onTileClick = onTileClick,
                                onTileLongClick = onTileLongClick,
                                onBrightnessChange = onBrightnessChange,
                                onMediaVolumeChange = onMediaVolumeChange,
                                onOpenVolumePanel = onOpenVolumePanel,
                                onToggleMediaPlay = onToggleMediaPlay,
                                onMediaPrev = onMediaPrev,
                                onMediaNext = onMediaNext
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NotificationShadeSection(
                                notifications = notifications,
                                expandedKeys = expandedNotificationKeys,
                                hasNotificationAccess = systemStatus.hasNotificationAccess,
                                onGrantNotificationAccess = onGrantNotificationAccess,
                                onSendTestNotification = onSendTestNotification,
                                onToggleExpand = onToggleNotificationExpand,
                                onOpenNotification = onOpenNotification,
                                onDismissNotification = onDismissNotification,
                                onClearAll = onClearAllNotifications
                            )
                        }
                    }
                } else {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 620.dp)
                            .align(Alignment.CenterHorizontally)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        topContent?.invoke()

                        AnimatedContent(
                            targetState = activeMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "mode_content"
                        ) { mode ->
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                when (mode) {
                                    PanelMode.UNIFIED -> {
                                        ControlsColumnContent(
                                            systemStatus = systemStatus,
                                            tiles = tiles,
                                            mediaState = mediaState,
                                            hapticsEnabled = hapticsEnabled,
                                            showMediaCard = showMediaCard,
                                            isExpandedQs = isQuickSettingsExpanded,
                                            showExpandToggle = true,
                                            onToggleQsExpanded = onToggleExpandQs,
                                            onTileClick = onTileClick,
                                            onTileLongClick = onTileLongClick,
                                            onBrightnessChange = onBrightnessChange,
                                            onMediaVolumeChange = onMediaVolumeChange,
                                            onOpenVolumePanel = onOpenVolumePanel,
                                            onToggleMediaPlay = onToggleMediaPlay,
                                            onMediaPrev = onMediaPrev,
                                            onMediaNext = onMediaNext
                                        )
                                        NotificationShadeSection(
                                            notifications = notifications,
                                            expandedKeys = expandedNotificationKeys,
                                            hasNotificationAccess = systemStatus.hasNotificationAccess,
                                            onGrantNotificationAccess = onGrantNotificationAccess,
                                            onSendTestNotification = onSendTestNotification,
                                            onToggleExpand = onToggleNotificationExpand,
                                            onOpenNotification = onOpenNotification,
                                            onDismissNotification = onDismissNotification,
                                            onClearAll = onClearAllNotifications
                                        )
                                    }

                                    PanelMode.CONTROLS -> {
                                        ControlsColumnContent(
                                            systemStatus = systemStatus,
                                            tiles = tiles,
                                            mediaState = mediaState,
                                            hapticsEnabled = hapticsEnabled,
                                            showMediaCard = showMediaCard,
                                            isExpandedQs = true,
                                            showExpandToggle = false,
                                            onToggleQsExpanded = onToggleExpandQs,
                                            onTileClick = onTileClick,
                                            onTileLongClick = onTileLongClick,
                                            onBrightnessChange = onBrightnessChange,
                                            onMediaVolumeChange = onMediaVolumeChange,
                                            onOpenVolumePanel = onOpenVolumePanel,
                                            onToggleMediaPlay = onToggleMediaPlay,
                                            onMediaPrev = onMediaPrev,
                                            onMediaNext = onMediaNext
                                        )
                                    }

                                    PanelMode.NOTIFICATIONS -> {
                                        NotificationShadeSection(
                                            notifications = notifications,
                                            expandedKeys = expandedNotificationKeys,
                                            hasNotificationAccess = systemStatus.hasNotificationAccess,
                                            onGrantNotificationAccess = onGrantNotificationAccess,
                                            onSendTestNotification = onSendTestNotification,
                                            onToggleExpand = onToggleNotificationExpand,
                                            onOpenNotification = onOpenNotification,
                                            onDismissNotification = onDismissNotification,
                                            onClearAll = onClearAllNotifications
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                ShadeCollapseHandle(onCollapse = onCollapse)
            }
        }
    }
}

@Composable
fun Android17StatusHeader(
    systemStatus: SystemStatusSnapshot,
    activeMode: PanelMode,
    isQuickSettingsExpanded: Boolean,
    showEditorAndSettingsButtons: Boolean,
    onToggleExpandQs: () -> Unit,
    onOpenEditTiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPowerMenu: () -> Unit
) {
    val tokens = LocalPanelShadeTokens.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = systemStatus.timeText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = systemStatus.dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (systemStatus.bluetoothEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Icon(
                        imageVector = if (systemStatus.wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.SignalCellularAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                    Android17BatteryPill(
                        percent = systemStatus.batteryPercent,
                        isCharging = systemStatus.isCharging,
                        batterySaverOn = systemStatus.batterySaverOn,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Android 17 · Panel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (systemStatus.hasAccessibilityAccess) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = stringResource(R.string.accessibility_active_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeMode == PanelMode.UNIFIED) {
                    Surface(
                        onClick = onToggleExpandQs,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("toggle_qs_expand_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isQuickSettingsExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = "Hızlı ayarları genişlet veya daralt",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (showEditorAndSettingsButtons) {
                    Surface(
                        onClick = onOpenEditTiles,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("edit_tiles_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.edit_tiles_cd),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("panel_settings_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.panel_settings_cd),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenPowerMenu,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("power_menu_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = stringResource(R.string.power_menu_cd),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PanelModeSwitcher(
    activeMode: PanelMode,
    onModeSelected: (PanelMode) -> Unit
) {
    val modes = listOf(
        PanelMode.UNIFIED to stringResource(R.string.mode_unified),
        PanelMode.CONTROLS to stringResource(R.string.mode_controls),
        PanelMode.NOTIFICATIONS to stringResource(R.string.mode_notifications)
    )
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panel_mode_switcher")
    ) {
        modes.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = activeMode == mode,
                onClick = { onModeSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                modifier = Modifier.testTag("mode_tab_${mode.name.lowercase()}")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun ControlsColumnContent(
    systemStatus: SystemStatusSnapshot,
    tiles: List<QuickTileUiState>,
    mediaState: MediaPreviewState,
    hapticsEnabled: Boolean,
    showMediaCard: Boolean,
    isExpandedQs: Boolean,
    showExpandToggle: Boolean,
    onToggleQsExpanded: () -> Unit,
    onTileClick: (QuickTileUiState) -> Unit,
    onTileLongClick: (QuickTileUiState) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onOpenVolumePanel: () -> Unit,
    onToggleMediaPlay: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BrightnessAndVolumeBar(
            status = systemStatus,
            onBrightnessChange = onBrightnessChange,
            onVolumeChange = onMediaVolumeChange,
            onOpenVolumePanel = onOpenVolumePanel,
            showVolumeSlider = isExpandedQs
        )

        QuickSettingsGrid(
            tiles = tiles,
            systemStatus = systemStatus,
            hapticsEnabled = hapticsEnabled,
            isExpanded = isExpandedQs,
            onTileClick = onTileClick,
            onTileLongClick = onTileLongClick
        )

        if (showExpandToggle) {
            Surface(
                onClick = onToggleQsExpanded,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("qs_inline_expand_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isExpandedQs) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isExpandedQs) "Daha az kare" else "Tüm denetimler (${tiles.count { it.isEnabledInGrid }})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (showMediaCard) {
            MediaControlCard(
                mediaState = mediaState,
                onTogglePlay = onToggleMediaPlay,
                onPrevious = onMediaPrev,
                onNext = onMediaNext,
                onOutputClick = onOpenVolumePanel
            )
        }
    }
}

@Composable
fun ShadeCollapseHandle(onCollapse: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -24f) {
                        onCollapse()
                    }
                }
            }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onCollapse,
            modifier = Modifier
                .size(width = 76.dp, height = 36.dp)
                .testTag("collapse_shade_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.collapse_panel_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                )
            }
        }
    }
}
