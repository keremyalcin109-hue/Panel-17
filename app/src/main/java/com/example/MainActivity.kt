package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ThemePreference
import com.example.ui.screens.Panel17RootScreen
import com.example.ui.theme.Panel17Theme
import com.example.viewmodel.PanelViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PanelViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ ->
                // Whether granted or denied, Panel 17 gracefully updates local shade & posts OS notification when granted
                viewModel.sendSampleNotification()
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> viewModel.startSystemObservers()
                        Lifecycle.Event.ON_RESUME -> viewModel.refreshSnapshot()
                        Lifecycle.Event.ON_STOP -> viewModel.stopSystemObservers()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (uiState.preferences.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
            }

            Panel17Theme(
                darkTheme = useDarkTheme,
                shadeTransparency = uiState.preferences.shadeTransparency
            ) {
                Panel17RootScreen(
                    uiState = uiState,
                    onSetShadeOpen = viewModel::setShadeOpen,
                    onToggleQsExpanded = viewModel::toggleQuickSettingsExpanded,
                    onSetPanelMode = viewModel::setPanelMode,
                    onTileClick = { tile -> viewModel.onTileClick(tile.id, systemDark) },
                    onTileLongClick = { tile -> viewModel.onTileLongClick(tile.id) },
                    onBrightnessChange = { level -> viewModel.setBrightness(this@MainActivity, level) },
                    onMediaVolumeChange = viewModel::setMediaVolume,
                    onRingVolumeChange = viewModel::setRingVolume,
                    onCycleSoundMode = viewModel::cycleSoundMode,
                    onOpenVolumePanel = viewModel::openVolumePanel,
                    onOpenInternetPanel = viewModel::openInternetPanel,
                    onOpenBluetoothSettings = viewModel::openBluetoothSettings,
                    onOpenDisplaySettings = viewModel::openDisplaySettings,
                    onOpenSystemSettings = viewModel::openSystemSettings,
                    onOpenNotificationAccess = viewModel::openNotificationListenerSettings,
                    onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                    onSendTestNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !viewModel.hasPostNotificationPermission()
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.sendSampleNotification()
                        }
                    },
                    onToggleNotificationExpanded = viewModel::toggleNotificationExpanded,
                    onOpenNotification = viewModel::openNotification,
                    onDismissNotification = viewModel::dismissNotification,
                    onClearAllNotifications = viewModel::clearAllNotifications,
                    onToggleMediaPlay = viewModel::toggleMediaPlayback,
                    onMediaPrev = viewModel::prevMediaTrack,
                    onMediaNext = viewModel::nextMediaTrack,
                    onOpenEditTiles = viewModel::setEditTilesOpen,
                    onOpenSettings = viewModel::setSettingsOpen,
                    onOpenPowerMenu = viewModel::setPowerMenuOpen,
                    onCloseDetailTile = viewModel::closeDetailTile,
                    onToggleTileSize = viewModel::toggleTileSize,
                    onToggleTileEnabled = viewModel::toggleTileEnabled,
                    onMoveTile = viewModel::moveTile,
                    onResetTiles = viewModel::resetTilesToDefault,
                    onThemePreferenceChange = viewModel::setThemePreference,
                    onDefaultModeChange = viewModel::setDefaultPanelMode,
                    onTransparencyChange = viewModel::setShadeTransparency,
                    onHapticsChange = viewModel::setHapticsEnabled,
                    onShowMediaCardChange = viewModel::setShowMediaCard,
                    onEdgeTriggerPositionChange = viewModel::setEdgeTriggerPosition,
                    onEdgeTriggerVisibleChange = viewModel::setEdgeTriggerVisible,
                    onCustomStatusBarChange = viewModel::setCustomStatusBarEnabled,
                    onStatusBarStyleChange = viewModel::setStatusBarStyle,
                    onClearToast = viewModel::clearStatusToast
                )
            }
        }
    }
}
