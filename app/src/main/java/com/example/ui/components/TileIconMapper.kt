package com.example.ui.components

import android.media.AudioManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.SystemStatusSnapshot
import com.example.model.TileId

fun tileIconFor(id: TileId, isActive: Boolean, status: SystemStatusSnapshot): ImageVector {
    return when (id) {
        TileId.INTERNET -> if (isActive) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
        TileId.BLUETOOTH -> if (isActive) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled
        TileId.FLASHLIGHT -> if (isActive) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff
        TileId.DND -> if (isActive) Icons.Rounded.DoNotDisturbOn else Icons.Rounded.DoNotDisturbOff
        TileId.DARK_THEME -> if (isActive) Icons.Rounded.DarkMode else Icons.Rounded.LightMode
        TileId.SOUND_MODE -> when (status.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> Icons.AutoMirrored.Rounded.VolumeOff
            AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration
            else -> Icons.AutoMirrored.Rounded.VolumeUp
        }
        TileId.AUTO_ROTATE -> if (isActive) Icons.Rounded.ScreenRotation else Icons.Rounded.ScreenLockRotation
        TileId.BATTERY_SAVER -> Icons.Rounded.BatterySaver
        TileId.LOCATION -> if (isActive) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff
        TileId.AIRPLANE -> if (isActive) Icons.Rounded.AirplanemodeActive else Icons.Rounded.AirplanemodeInactive
        TileId.HOTSPOT -> if (isActive) Icons.Rounded.WifiTethering else Icons.Rounded.WifiTetheringOff
        TileId.NIGHT_LIGHT -> Icons.Rounded.Bedtime
    }
}
