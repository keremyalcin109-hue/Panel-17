package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EdgeTriggerPosition
import com.example.model.PanelMode
import com.example.model.PanelNotificationItem
import com.example.model.QuickTileUiState
import com.example.model.StatusBarStyle
import com.example.model.ThemePreference
import com.example.model.TileId
import com.example.ui.components.PanelSettingsSheet
import com.example.ui.components.PanelShadeCoreBody
import com.example.ui.components.PowerAndSystemMenuDialog
import com.example.ui.components.TileDetailDialog
import com.example.ui.components.TileEditorSheet
import com.example.viewmodel.PanelUiState

@Composable
fun Panel17RootScreen(
    uiState: PanelUiState,
    onSetShadeOpen: (Boolean) -> Unit,
    onToggleQsExpanded: () -> Unit,
    onSetPanelMode: (PanelMode) -> Unit,
    onTileClick: (QuickTileUiState) -> Unit,
    onTileLongClick: (QuickTileUiState) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onRingVolumeChange: (Float) -> Unit,
    onCycleSoundMode: () -> Unit,
    onOpenVolumePanel: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSendTestNotification: () -> Unit,
    onToggleNotificationExpanded: (String) -> Unit,
    onOpenNotification: (PanelNotificationItem) -> Unit,
    onDismissNotification: (PanelNotificationItem) -> Unit,
    onClearAllNotifications: () -> Unit,
    onToggleMediaPlay: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenEditTiles: (Boolean) -> Unit,
    onOpenSettings: (Boolean) -> Unit,
    onOpenPowerMenu: (Boolean) -> Unit,
    onCloseDetailTile: () -> Unit,
    onToggleTileSize: (TileId) -> Unit,
    onToggleTileEnabled: (TileId) -> Unit,
    onMoveTile: (TileId, Int) -> Unit,
    onResetTiles: () -> Unit,
    onThemePreferenceChange: (ThemePreference) -> Unit,
    onDefaultModeChange: (PanelMode) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onShowMediaCardChange: (Boolean) -> Unit,
    onEdgeTriggerPositionChange: (EdgeTriggerPosition) -> Unit,
    onEdgeTriggerVisibleChange: (Boolean) -> Unit,
    onCustomStatusBarChange: (Boolean) -> Unit,
    onStatusBarStyleChange: (StatusBarStyle) -> Unit,
    onClearToast: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusToastMessage) {
        val msg = uiState.statusToastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearToast()
        }
    }

    BackHandler(
        enabled = uiState.isEditTilesOpen ||
            uiState.isSettingsOpen ||
            uiState.activeDetailTile != null ||
            uiState.isPowerMenuOpen ||
            uiState.isQuickSettingsExpanded ||
            uiState.isShadeOpen
    ) {
        when {
            uiState.activeDetailTile != null -> onCloseDetailTile()
            uiState.isPowerMenuOpen -> onOpenPowerMenu(false)
            uiState.isEditTilesOpen -> onOpenEditTiles(false)
            uiState.isSettingsOpen -> onOpenSettings(false)
            uiState.isQuickSettingsExpanded && uiState.activeMode == PanelMode.UNIFIED -> onToggleQsExpanded()
            uiState.isShadeOpen -> onSetShadeOpen(false)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Transparent
        ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_android17_wallpaper),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (uiState.systemStatus.nightLightOn) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x38FF9E40))
                )
            }

            DesktopPreviewLayer(
                uiState = uiState,
                onOpenShade = { onSetShadeOpen(true) },
                onQuickFlashlight = {
                    val flashTile = uiState.tiles.firstOrNull { it.id == TileId.FLASHLIGHT }
                    if (flashTile != null) onTileClick(flashTile)
                },
                onSendTestNotification = onSendTestNotification
            )

            AnimatedVisibility(
                visible = uiState.isShadeOpen,
                enter = slideInVertically(
                    initialOffsetY = { -it / 2 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeOut()
            ) {
                PanelShadeCoreBody(
                    activeMode = uiState.activeMode,
                    isQuickSettingsExpanded = uiState.isQuickSettingsExpanded,
                    systemStatus = uiState.systemStatus,
                    tiles = uiState.tiles,
                    notifications = uiState.notifications,
                    expandedNotificationKeys = uiState.expandedNotificationKeys,
                    mediaState = uiState.mediaState,
                    hapticsEnabled = uiState.preferences.hapticsEnabled,
                    showMediaCard = uiState.preferences.showMediaCard,
                    topContent = {
                        if (!uiState.systemStatus.hasAccessibilityAccess) {
                            AccessibilityPermissionBanner(
                                onEnableClick = onOpenAccessibilitySettings
                            )
                        }
                    },
                    onSetPanelMode = onSetPanelMode,
                    onToggleExpandQs = onToggleQsExpanded,
                    onOpenEditTiles = { onOpenEditTiles(true) },
                    onOpenSettings = { onOpenSettings(true) },
                    onOpenPowerMenu = { onOpenPowerMenu(true) },
                    onTileClick = onTileClick,
                    onTileLongClick = onTileLongClick,
                    onBrightnessChange = onBrightnessChange,
                    onMediaVolumeChange = onMediaVolumeChange,
                    onOpenVolumePanel = onOpenVolumePanel,
                    onToggleMediaPlay = onToggleMediaPlay,
                    onMediaPrev = onMediaPrev,
                    onMediaNext = onMediaNext,
                    onGrantNotificationAccess = onOpenNotificationAccess,
                    onSendTestNotification = onSendTestNotification,
                    onToggleNotificationExpand = onToggleNotificationExpanded,
                    onOpenNotification = onOpenNotification,
                    onDismissNotification = onDismissNotification,
                    onClearAllNotifications = onClearAllNotifications,
                    onCollapse = { onSetShadeOpen(false) },
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        }
    }

    if (uiState.isEditTilesOpen) {
        TileEditorSheet(
            tiles = uiState.tiles,
            systemStatus = uiState.systemStatus,
            onDismiss = { onOpenEditTiles(false) },
            onToggleSize = onToggleTileSize,
            onToggleEnabled = onToggleTileEnabled,
            onMoveTile = onMoveTile,
            onReset = onResetTiles
        )
    }

    if (uiState.isSettingsOpen) {
        PanelSettingsSheet(
            preferences = uiState.preferences,
            onDismiss = { onOpenSettings(false) },
            onThemeChange = onThemePreferenceChange,
            onDefaultModeChange = onDefaultModeChange,
            onTransparencyChange = onTransparencyChange,
            onHapticsChange = onHapticsChange,
            onShowMediaCardChange = onShowMediaCardChange,
            onEdgeTriggerPositionChange = onEdgeTriggerPositionChange,
            onEdgeTriggerVisibleChange = onEdgeTriggerVisibleChange,
            onCustomStatusBarChange = onCustomStatusBarChange,
            onStatusBarStyleChange = onStatusBarStyleChange
        )
    }

    uiState.activeDetailTile?.let { detailId ->
        TileDetailDialog(
            tileId = detailId,
            systemStatus = uiState.systemStatus,
            onDismiss = onCloseDetailTile,
            onOpenInternetPanel = onOpenInternetPanel,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onMediaVolumeChange = onMediaVolumeChange,
            onRingVolumeChange = onRingVolumeChange,
            onCycleSoundMode = onCycleSoundMode,
            onOpenVolumePanel = onOpenVolumePanel
        )
    }

    if (uiState.isPowerMenuOpen) {
        PowerAndSystemMenuDialog(
            onDismiss = { onOpenPowerMenu(false) },
            onOpenSystemSettings = onOpenSystemSettings,
            onOpenDisplaySettings = onOpenDisplaySettings,
            onOpenNotificationAccess = onOpenNotificationAccess,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onCollapseShade = { onSetShadeOpen(false) }
        )
    }
    }
}

@Composable
private fun AccessibilityPermissionBanner(
    onEnableClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.90f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accessibility_access_banner")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.accessibility_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.accessibility_banner_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
            FilledTonalButton(
                onClick = onEnableClick,
                shape = CircleShape,
                modifier = Modifier.testTag("grant_accessibility_button")
            ) {
                Text(
                    text = stringResource(R.string.accessibility_enable_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun DesktopPreviewLayer(
    uiState: PanelUiState,
    onOpenShade: () -> Unit,
    onQuickFlashlight: () -> Unit,
    onSendTestNotification: () -> Unit
) {
    val sys = uiState.systemStatus
    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 26f) {
                        onOpenShade()
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sys.timeText,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (sys.wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.SignalCellularAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                com.example.ui.components.Android17BatteryPill(
                    percent = sys.batteryPercent,
                    isCharging = sys.isCharging,
                    batterySaverOn = sys.batterySaverOn,
                    contentColor = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = sys.timeText,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Text(
                text = sys.dateText,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                onClick = onOpenShade,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f),
                modifier = Modifier.testTag("open_shade_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.desktop_pull_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onQuickFlashlight,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.testTag("desktop_flashlight_button")
            ) {
                Icon(Icons.Rounded.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.tile_flashlight))
            }

            Button(
                onClick = onOpenShade,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier.testTag("desktop_open_panel_button")
            ) {
                Text(stringResource(R.string.open_panel_button))
            }

            FilledTonalButton(
                onClick = onSendTestNotification,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.testTag("desktop_test_notification_button")
            ) {
                Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
