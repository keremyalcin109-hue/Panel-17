package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PanelPreferencesRepository
import com.example.data.PanelUserPreferences
import com.example.model.EdgeTriggerPosition
import com.example.model.MediaPreviewState
import com.example.model.PanelMode
import com.example.model.PanelNotificationItem
import com.example.model.QuickTileConfig
import com.example.model.QuickTileUiState
import com.example.model.StatusBarStyle
import com.example.model.SystemStatusSnapshot
import com.example.model.ThemePreference
import com.example.model.TileId
import com.example.model.TileSize
import com.example.service.AccessibilityBridge
import com.example.service.NotificationBridge
import com.example.system.SystemControlManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PanelUiState(
    val isShadeOpen: Boolean = true,
    val isQuickSettingsExpanded: Boolean = false,
    val activeMode: PanelMode = PanelMode.UNIFIED,
    val preferences: PanelUserPreferences = PanelUserPreferences(),
    val systemStatus: SystemStatusSnapshot = SystemStatusSnapshot(),
    val tiles: List<QuickTileUiState> = emptyList(),
    val allTileConfigs: List<QuickTileConfig> = emptyList(),
    val notifications: List<PanelNotificationItem> = emptyList(),
    val expandedNotificationKeys: Set<String> = emptySet(),
    val mediaState: MediaPreviewState = MediaPreviewState(),
    val isEditTilesOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val activeDetailTile: TileId? = null,
    val isPowerMenuOpen: Boolean = false,
    val statusToastMessage: String? = null
)

class PanelViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepo = PanelPreferencesRepository(application)
    private val systemControlManager = SystemControlManager(application, viewModelScope)

    private val isShadeOpen = MutableStateFlow(true)
    private val isQsExpanded = MutableStateFlow(false)
    private val selectedModeOverride = MutableStateFlow<PanelMode?>(null)
    private val expandedNotificationKeys = MutableStateFlow<Set<String>>(emptySet())
    private val mediaState = MutableStateFlow(MediaPreviewState())
    private val isEditTilesOpen = MutableStateFlow(false)
    private val isSettingsOpen = MutableStateFlow(false)
    private val activeDetailTile = MutableStateFlow<TileId?>(null)
    private val isPowerMenuOpen = MutableStateFlow(false)
    private val statusToastMessage = MutableStateFlow<String?>(null)

    private val trackLibrary = listOf(
        "Android 17 Sistem Ambiyansı" to "Material You Ses Stüdyosu",
        "Gece Safir Rezonansı" to "AOSP Akustik Katmanı",
        "Odak Dalgaları 432 Hz" to "Panel 17 Sentezleyici"
    )
    private var currentTrackIndex = 0

    private val mergedNotifications = combine(
        NotificationBridge.liveNotifications,
        NotificationBridge.isConnected,
        systemControlManager.localPostedNotifications
    ) { live, connected, local ->
        if (connected) {
            live
        } else {
            local
        }
    }

    private val modalUiFlow = combine(
        isEditTilesOpen,
        isSettingsOpen,
        activeDetailTile,
        isPowerMenuOpen,
        statusToastMessage
    ) { editOpen, settingsOpen, detailTile, powerOpen, toast ->
        ModalUiBundle(editOpen, settingsOpen, detailTile, powerOpen, toast)
    }

    private val layoutUiFlow = combine(
        isShadeOpen,
        isQsExpanded,
        selectedModeOverride,
        expandedNotificationKeys,
        mediaState
    ) { shadeOpen, qsExpanded, modeOverride, expandedKeys, media ->
        LayoutUiBundle(shadeOpen, qsExpanded, modeOverride, expandedKeys, media)
    }

    val uiState: StateFlow<PanelUiState> = combine(
        preferencesRepo.preferencesFlow,
        combine(
            systemControlManager.status,
            AccessibilityBridge.isConnected
        ) { sys, accConnected ->
            sys.copy(hasAccessibilityAccess = sys.hasAccessibilityAccess || accConnected)
        },
        mergedNotifications,
        layoutUiFlow,
        modalUiFlow
    ) { prefs, sysStatus, notifications, layout, modals ->
        val activeMode = PanelMode.UNIFIED
        val tileStates = buildTileStates(
            configs = prefs.tileConfigs,
            sys = sysStatus,
            themePref = prefs.themePreference
        )
        PanelUiState(
            isShadeOpen = layout.shadeOpen,
            isQuickSettingsExpanded = layout.qsExpanded || activeMode == PanelMode.CONTROLS,
            activeMode = activeMode,
            preferences = prefs,
            systemStatus = sysStatus,
            tiles = tileStates,
            allTileConfigs = prefs.tileConfigs.sortedBy { it.order },
            notifications = notifications,
            expandedNotificationKeys = layout.expandedKeys,
            mediaState = layout.media,
            isEditTilesOpen = modals.editOpen,
            isSettingsOpen = modals.settingsOpen,
            activeDetailTile = modals.detailTile,
            isPowerMenuOpen = modals.powerOpen,
            statusToastMessage = modals.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PanelUiState()
    )

    fun startSystemObservers() {
        systemControlManager.startObserving()
    }

    fun stopSystemObservers() {
        systemControlManager.stopObserving()
        mediaState.update { it.copy(isPlaying = false) }
    }

    fun refreshSnapshot() {
        systemControlManager.refreshSystemSnapshot()
    }

    fun setShadeOpen(open: Boolean) {
        isShadeOpen.value = open
        if (!open) {
            isQsExpanded.value = false
            activeDetailTile.value = null
            isPowerMenuOpen.value = false
        }
    }

    fun toggleQuickSettingsExpanded() {
        isQsExpanded.update { !it }
    }

    fun setPanelMode(mode: PanelMode) {
        selectedModeOverride.value = mode
        if (mode == PanelMode.CONTROLS) {
            isQsExpanded.value = true
        }
    }

    fun onTileClick(tileId: TileId, isSystemDark: Boolean) {
        when (tileId) {
            TileId.INTERNET -> systemControlManager.openInternetPanel()
            TileId.BLUETOOTH -> systemControlManager.openBluetoothSettings()
            TileId.FLASHLIGHT -> {
                val hardwareUsed = systemControlManager.toggleFlashlight()
                if (!hardwareUsed) {
                    statusToastMessage.value = "Bu cihazda fiziksel flaş algılanmadı (simge durumu güncellendi)"
                }
            }
            TileId.DND -> systemControlManager.openDndSettings()
            TileId.DARK_THEME -> {
                val nextTheme = when (uiState.value.preferences.themePreference) {
                    ThemePreference.SYSTEM -> if (isSystemDark) ThemePreference.LIGHT else ThemePreference.DARK
                    ThemePreference.DARK -> ThemePreference.LIGHT
                    ThemePreference.LIGHT -> ThemePreference.DARK
                }
                viewModelScope.launch { preferencesRepo.setThemePreference(nextTheme) }
            }
            TileId.SOUND_MODE -> systemControlManager.cycleSoundMode()
            TileId.AUTO_ROTATE -> systemControlManager.openDisplaySettings()
            TileId.BATTERY_SAVER -> systemControlManager.openBatterySaverSettings()
            TileId.LOCATION -> systemControlManager.openLocationSettings()
            TileId.AIRPLANE -> systemControlManager.openAirplaneSettings()
            TileId.HOTSPOT -> {
                systemControlManager.toggleHotspotDisplay()
                systemControlManager.openHotspotSettings()
            }
            TileId.NIGHT_LIGHT -> systemControlManager.toggleNightLightOverlay()
        }
    }

    fun onTileLongClick(tileId: TileId) {
        when (tileId) {
            TileId.INTERNET, TileId.BLUETOOTH, TileId.SOUND_MODE -> {
                activeDetailTile.value = tileId
            }
            TileId.FLASHLIGHT -> onTileClick(tileId, false)
            TileId.DARK_THEME -> isSettingsOpen.value = true
            TileId.AUTO_ROTATE -> systemControlManager.openDisplaySettings()
            TileId.BATTERY_SAVER -> systemControlManager.openBatterySaverSettings()
            TileId.LOCATION -> systemControlManager.openLocationSettings()
            TileId.AIRPLANE -> systemControlManager.openAirplaneSettings()
            TileId.HOTSPOT -> systemControlManager.openHotspotSettings()
            TileId.DND -> systemControlManager.openDndSettings()
            TileId.NIGHT_LIGHT -> systemControlManager.openDisplaySettings()
        }
    }

    fun closeDetailTile() {
        activeDetailTile.value = null
    }

    fun setBrightness(activity: Activity?, normalized: Float) {
        systemControlManager.setWindowBrightness(activity, normalized)
    }

    fun setMediaVolume(normalized: Float) {
        systemControlManager.setMediaVolume(normalized)
    }

    fun setRingVolume(normalized: Float) {
        systemControlManager.setRingVolume(normalized)
    }

    fun cycleSoundMode() {
        systemControlManager.cycleSoundMode()
    }

    fun openVolumePanel() = systemControlManager.openVolumePanel()
    fun openInternetPanel() = systemControlManager.openInternetPanel()
    fun openBluetoothSettings() = systemControlManager.openBluetoothSettings()
    fun openDisplaySettings() = systemControlManager.openDisplaySettings()
    fun openSystemSettings() = systemControlManager.openSystemSettings()
    fun openNotificationListenerSettings() = systemControlManager.openNotificationListenerSettings()
    fun openAccessibilitySettings() = systemControlManager.openAccessibilitySettings()

    fun hasPostNotificationPermission(): Boolean =
        systemControlManager.hasPostNotificationPermission()

    fun sendSampleNotification() {
        systemControlManager.postSampleSystemNotification()
    }

    fun toggleNotificationExpanded(key: String) {
        expandedNotificationKeys.update { current ->
            if (key in current) current - key else current + key
        }
    }

    fun openNotification(item: PanelNotificationItem) {
        if (item.isLocalTest) {
            toggleNotificationExpanded(item.key)
        } else {
            val opened = NotificationBridge.openNotification(item.key)
            if (!opened) toggleNotificationExpanded(item.key)
        }
    }

    fun dismissNotification(item: PanelNotificationItem) {
        if (item.isLocalTest) {
            systemControlManager.dismissLocalNotification(item.key)
        } else {
            NotificationBridge.dismissNotification(item.key)
        }
    }

    fun clearAllNotifications() {
        systemControlManager.clearLocalNotifications()
        NotificationBridge.clearAllClearable()
    }

    fun toggleMediaPlayback() {
        val nextPlaying = !mediaState.value.isPlaying
        if (nextPlaying) {
            mediaState.update { it.copy(isPlaying = true) }
            systemControlManager.startAmbientPreview { progress ->
                val totalSeconds = 160
                val curSec = (progress * totalSeconds).toInt()
                val elapsed = "%02d:%02d".format(curSec / 60, curSec % 60)
                mediaState.update {
                    it.copy(progress = progress, elapsedLabel = elapsed)
                }
            }
        } else {
            systemControlManager.stopAmbientPreview()
            mediaState.update { it.copy(isPlaying = false) }
        }
    }

    fun nextMediaTrack() {
        currentTrackIndex = (currentTrackIndex + 1) % trackLibrary.size
        val (title, artist) = trackLibrary[currentTrackIndex]
        mediaState.update {
            it.copy(trackTitle = title, artist = artist, progress = 0.08f, elapsedLabel = "00:12")
        }
    }

    fun prevMediaTrack() {
        currentTrackIndex = (currentTrackIndex - 1 + trackLibrary.size) % trackLibrary.size
        val (title, artist) = trackLibrary[currentTrackIndex]
        mediaState.update {
            it.copy(trackTitle = title, artist = artist, progress = 0.0f, elapsedLabel = "00:00")
        }
    }

    fun setEditTilesOpen(open: Boolean) {
        isEditTilesOpen.value = open
    }

    fun setSettingsOpen(open: Boolean) {
        isSettingsOpen.value = open
    }

    fun setPowerMenuOpen(open: Boolean) {
        isPowerMenuOpen.value = open
    }

    fun clearStatusToast() {
        statusToastMessage.value = null
    }

    fun toggleTileSize(tileId: TileId) {
        val updated = uiState.value.allTileConfigs.map { cfg ->
            if (cfg.id == tileId) {
                cfg.copy(size = if (cfg.size == TileSize.WIDE) TileSize.COMPACT else TileSize.WIDE)
            } else cfg
        }
        viewModelScope.launch { preferencesRepo.saveTileConfigs(updated) }
    }

    fun toggleTileEnabled(tileId: TileId) {
        val enabledCount = uiState.value.allTileConfigs.count { it.isEnabled }
        val target = uiState.value.allTileConfigs.firstOrNull { it.id == tileId } ?: return
        if (target.isEnabled && enabledCount <= 4) {
            statusToastMessage.value = "En az 4 hızlı ayar karesi aktif kalmalıdır"
            return
        }
        val updated = uiState.value.allTileConfigs.map { cfg ->
            if (cfg.id == tileId) cfg.copy(isEnabled = !cfg.isEnabled) else cfg
        }
        viewModelScope.launch { preferencesRepo.saveTileConfigs(updated) }
    }

    fun moveTile(tileId: TileId, delta: Int) {
        val sorted = uiState.value.allTileConfigs.sortedBy { it.order }.toMutableList()
        val index = sorted.indexOfFirst { it.id == tileId }
        val targetIndex = (index + delta).coerceIn(0, sorted.lastIndex)
        if (index < 0 || index == targetIndex) return
        val item = sorted.removeAt(index)
        sorted.add(targetIndex, item)
        val reindexed = sorted.mapIndexed { idx, cfg -> cfg.copy(order = idx) }
        viewModelScope.launch { preferencesRepo.saveTileConfigs(reindexed) }
    }

    fun resetTilesToDefault() {
        viewModelScope.launch { preferencesRepo.resetTileConfigs() }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch { preferencesRepo.setThemePreference(preference) }
    }

    fun setDefaultPanelMode(mode: PanelMode) {
        selectedModeOverride.value = null
        viewModelScope.launch { preferencesRepo.setDefaultPanelMode(mode) }
    }

    fun setShadeTransparency(alpha: Float) {
        viewModelScope.launch { preferencesRepo.setShadeTransparency(alpha) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setHapticsEnabled(enabled) }
    }

    fun setShowMediaCard(show: Boolean) {
        viewModelScope.launch { preferencesRepo.setShowMediaCard(show) }
    }

    fun setEdgeTriggerPosition(position: EdgeTriggerPosition) {
        viewModelScope.launch { preferencesRepo.setEdgeTriggerPosition(position) }
    }

    fun setEdgeTriggerVisible(visible: Boolean) {
        viewModelScope.launch { preferencesRepo.setEdgeTriggerVisible(visible) }
    }

    fun setCustomStatusBarEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setCustomStatusBarEnabled(enabled) }
    }

    fun setStatusBarStyle(style: StatusBarStyle) {
        viewModelScope.launch { preferencesRepo.setStatusBarStyle(style) }
    }

    private fun buildTileStates(
        configs: List<QuickTileConfig>,
        sys: SystemStatusSnapshot,
        themePref: ThemePreference
    ): List<QuickTileUiState> {
        return configs.sortedBy { it.order }.map { cfg ->
            val (title, subtitle, active, supported) = when (cfg.id) {
                TileId.INTERNET -> Quad(
                    "İnternet",
                    when {
                        sys.wifiConnected -> "Wi-Fi bağlı"
                        sys.cellularConnected -> "Mobil veri (5G)"
                        sys.airplaneModeOn -> "Uçak modu"
                        else -> "Bağlı değil"
                    },
                    sys.wifiConnected || sys.cellularConnected,
                    true
                )
                TileId.BLUETOOTH -> Quad(
                    "Bluetooth",
                    if (sys.bluetoothEnabled) "Açık" else "Kapalı",
                    sys.bluetoothEnabled,
                    true
                )
                TileId.FLASHLIGHT -> Quad(
                    "Fener",
                    if (sys.flashlightOn) "Açık" else "Kapalı",
                    sys.flashlightOn,
                    systemControlManager.isTorchAvailable()
                )
                TileId.DND -> Quad(
                    "Rahatsız Etmeyin",
                    if (sys.dndActive) "Etkin" else "Kapalı",
                    sys.dndActive,
                    true
                )
                TileId.DARK_THEME -> Quad(
                    "Karanlık tema",
                    when (themePref) {
                        ThemePreference.SYSTEM -> "Sistem"
                        ThemePreference.DARK -> "Açık"
                        ThemePreference.LIGHT -> "Kapalı"
                    },
                    themePref == ThemePreference.DARK,
                    true
                )
                TileId.SOUND_MODE -> Quad(
                    "Ses modu",
                    when (sys.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT -> "Sessiz"
                        AudioManager.RINGER_MODE_VIBRATE -> "Titreşim"
                        else -> "Sesli"
                    },
                    sys.ringerMode == AudioManager.RINGER_MODE_NORMAL,
                    true
                )
                TileId.AUTO_ROTATE -> Quad(
                    "Otomatik döndür",
                    if (sys.autoRotateOn) "Açık" else "Kapalı",
                    sys.autoRotateOn,
                    true
                )
                TileId.BATTERY_SAVER -> Quad(
                    "Pil tasarrufu",
                    if (sys.batterySaverOn) "Etkin · %${sys.batteryPercent}" else "%${sys.batteryPercent}",
                    sys.batterySaverOn,
                    true
                )
                TileId.LOCATION -> Quad(
                    "Konum",
                    if (sys.locationEnabled) "Açık" else "Kapalı",
                    sys.locationEnabled,
                    true
                )
                TileId.AIRPLANE -> Quad(
                    "Uçak modu",
                    if (sys.airplaneModeOn) "Açık" else "Kapalı",
                    sys.airplaneModeOn,
                    true
                )
                TileId.HOTSPOT -> Quad(
                    "Ortak erişim",
                    if (sys.hotspotOn) "Açık" else "Kapalı",
                    sys.hotspotOn,
                    true
                )
                TileId.NIGHT_LIGHT -> Quad(
                    "Gece ışığı",
                    if (sys.nightLightOn) "Sıcak ton" else "Kapalı",
                    sys.nightLightOn,
                    true
                )
            }
            QuickTileUiState(
                id = cfg.id,
                title = title,
                subtitle = subtitle,
                isActive = active,
                size = cfg.size,
                isEnabledInGrid = cfg.isEnabled,
                order = cfg.order,
                isSupported = supported,
                hasDetailSheet = cfg.id.hasDetailSheet
            )
        }
    }

    private data class Quad(
        val title: String,
        val subtitle: String,
        val active: Boolean,
        val supported: Boolean
    )

    private data class ModalUiBundle(
        val editOpen: Boolean,
        val settingsOpen: Boolean,
        val detailTile: TileId?,
        val powerOpen: Boolean,
        val toast: String?
    )

    private data class LayoutUiBundle(
        val shadeOpen: Boolean,
        val qsExpanded: Boolean,
        val modeOverride: PanelMode?,
        val expandedKeys: Set<String>,
        val media: MediaPreviewState
    )
}
