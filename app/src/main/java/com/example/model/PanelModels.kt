package com.example.model

enum class PanelMode {
    UNIFIED,
    CONTROLS,
    NOTIFICATIONS
}

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT
}

enum class EdgeTriggerPosition {
    CENTER,
    RIGHT,
    LEFT
}

enum class StatusBarStyle {
    DARK_GLASS,
    THEME_ADAPTIVE,
    FLOATING_PILLS
}

enum class TileSize {
    WIDE,    // Android 17 Expressive 2x1 pill tile
    COMPACT  // Android 17 Expressive 1x1 squircle tile
}

enum class TileId(
    val defaultSize: TileSize,
    val defaultOrder: Int,
    val hasDetailSheet: Boolean = false
) {
    INTERNET(TileSize.WIDE, 0, hasDetailSheet = true),
    BLUETOOTH(TileSize.WIDE, 1, hasDetailSheet = true),
    FLASHLIGHT(TileSize.COMPACT, 2),
    DND(TileSize.COMPACT, 3),
    DARK_THEME(TileSize.WIDE, 4),
    SOUND_MODE(TileSize.WIDE, 5, hasDetailSheet = true),
    AUTO_ROTATE(TileSize.COMPACT, 6),
    BATTERY_SAVER(TileSize.COMPACT, 7),
    LOCATION(TileSize.COMPACT, 8),
    AIRPLANE(TileSize.COMPACT, 9),
    HOTSPOT(TileSize.COMPACT, 10),
    NIGHT_LIGHT(TileSize.COMPACT, 11)
}

data class QuickTileConfig(
    val id: TileId,
    val size: TileSize,
    val isEnabled: Boolean,
    val order: Int
)

data class QuickTileUiState(
    val id: TileId,
    val title: String,
    val subtitle: String,
    val isActive: Boolean,
    val size: TileSize,
    val isEnabledInGrid: Boolean,
    val order: Int,
    val isSupported: Boolean = true,
    val hasDetailSheet: Boolean = false
)

data class PanelNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val bigText: String?,
    val timestampMillis: Long,
    val isOngoing: Boolean = false,
    val isLocalTest: Boolean = false
)

data class SystemStatusSnapshot(
    val timeText: String = "08:51",
    val dateText: String = "13 Ara, Paz",
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val wifiConnected: Boolean = true,
    val wifiSsid: String? = null,
    val cellularConnected: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val flashlightOn: Boolean = false,
    val ringerMode: Int = 2, // AudioManager.RINGER_MODE_NORMAL
    val brightnessNormalized: Float = 0.72f,
    val mediaVolumeNormalized: Float = 0.60f,
    val ringVolumeNormalized: Float = 0.75f,
    val batterySaverOn: Boolean = false,
    val locationEnabled: Boolean = true,
    val airplaneModeOn: Boolean = false,
    val autoRotateOn: Boolean = false,
    val dndActive: Boolean = false,
    val nightLightOn: Boolean = false,
    val hotspotOn: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasAccessibilityAccess: Boolean = false
)

data class MediaPreviewState(
    val trackTitle: String = "Android 17 Sistem Ambiyansı",
    val artist: String = "Material You Ses Stüdyosu",
    val isPlaying: Boolean = false,
    val progress: Float = 0.34f,
    val durationLabel: String = "02:40",
    val elapsedLabel: String = "00:54",
    val outputDevice: String = "Telefon hoparlörü"
)
