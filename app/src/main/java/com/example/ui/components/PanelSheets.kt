package com.example.ui.components

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PanelUserPreferences
import com.example.model.EdgeTriggerPosition
import com.example.model.PanelMode
import com.example.model.QuickTileUiState
import com.example.model.StatusBarStyle
import com.example.model.SystemStatusSnapshot
import com.example.model.ThemePreference
import com.example.model.TileId
import com.example.model.TileSize
import kotlin.math.roundToInt

@Composable
private fun InWindowBottomSheetContainer(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 12.dp)
                                .size(width = 38.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        )
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun InWindowDialogContainer(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun TileEditorSheet(
    tiles: List<QuickTileUiState>,
    systemStatus: SystemStatusSnapshot,
    onDismiss: () -> Unit,
    onToggleSize: (TileId) -> Unit,
    onToggleEnabled: (TileId) -> Unit,
    onMoveTile: (TileId, Int) -> Unit,
    onReset: () -> Unit
) {
    InWindowBottomSheetContainer(visible = true, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.editor_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.editor_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("editor_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.editor_reset))
                    }
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.testTag("editor_done_button")
                    ) {
                        Text(stringResource(R.string.editor_done))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tiles, key = { _, item -> item.id.name }) { index, tile ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (tile.isEnabledInGrid) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = tileIconFor(tile.id, tile.isActive, systemStatus),
                                    contentDescription = tile.title,
                                    tint = if (tile.isEnabledInGrid) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Column {
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FilterChip(
                                        selected = tile.size == TileSize.WIDE,
                                        onClick = { onToggleSize(tile.id) },
                                        label = {
                                            Text(
                                                text = if (tile.size == TileSize.WIDE) {
                                                    stringResource(R.string.tile_size_wide)
                                                } else {
                                                    stringResource(R.string.tile_size_compact)
                                                },
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag("tile_size_chip_${tile.id.name.lowercase()}")
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMoveTile(tile.id, -1) },
                                    enabled = index > 0,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Yukarı taşı"
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveTile(tile.id, 1) },
                                    enabled = index < tiles.lastIndex,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Aşağı taşı"
                                    )
                                }
                                Switch(
                                    checked = tile.isEnabledInGrid,
                                    onCheckedChange = { onToggleEnabled(tile.id) },
                                    modifier = Modifier.testTag("tile_toggle_${tile.id.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PanelSettingsSheet(
    preferences: PanelUserPreferences,
    onDismiss: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onDefaultModeChange: (PanelMode) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onShowMediaCardChange: (Boolean) -> Unit,
    onEdgeTriggerPositionChange: (EdgeTriggerPosition) -> Unit = {},
    onEdgeTriggerVisibleChange: (Boolean) -> Unit = {},
    onCustomStatusBarChange: (Boolean) -> Unit = {},
    onStatusBarStyleChange: (StatusBarStyle) -> Unit = {}
) {
    InWindowBottomSheetContainer(visible = true, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Kapat"
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val options = listOf(
                        ThemePreference.SYSTEM to stringResource(R.string.theme_system),
                        ThemePreference.DARK to stringResource(R.string.theme_dark),
                        ThemePreference.LIGHT to stringResource(R.string.theme_light)
                    )
                    options.forEachIndexed { idx, (pref, label) ->
                        SegmentedButton(
                            selected = preferences.themePreference == pref,
                            onClick = { onThemeChange(pref) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                            modifier = Modifier.testTag("settings_theme_${pref.name.lowercase()}")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_transparency_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "%${(preferences.shadeTransparency * 100).roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = preferences.shadeTransparency,
                    onValueChange = onTransparencyChange,
                    valueRange = 0.65f..0.98f,
                    modifier = Modifier.testTag("settings_transparency_slider")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_haptics_label),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = preferences.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                    modifier = Modifier.testTag("settings_haptics_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_show_media_label),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = preferences.showMediaCard,
                    onCheckedChange = onShowMediaCardChange,
                    modifier = Modifier.testTag("settings_media_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_custom_status_bar_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_custom_status_bar_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.customStatusBarEnabled,
                    onCheckedChange = onCustomStatusBarChange,
                    modifier = Modifier.testTag("settings_custom_status_bar_switch")
                )
            }

            if (preferences.customStatusBarEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_status_bar_style_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val styles = listOf(
                            StatusBarStyle.DARK_GLASS to stringResource(R.string.status_style_dark_glass),
                            StatusBarStyle.THEME_ADAPTIVE to stringResource(R.string.status_style_adaptive),
                            StatusBarStyle.FLOATING_PILLS to stringResource(R.string.status_style_pills)
                        )
                        styles.forEachIndexed { idx, (style, label) ->
                            SegmentedButton(
                                selected = preferences.statusBarStyle == style,
                                onClick = { onStatusBarStyleChange(style) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = styles.size),
                                modifier = Modifier.testTag("settings_status_style_${style.name.lowercase()}")
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_edge_trigger_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val positions = listOf(
                            EdgeTriggerPosition.LEFT to stringResource(R.string.edge_left),
                            EdgeTriggerPosition.CENTER to stringResource(R.string.edge_center),
                            EdgeTriggerPosition.RIGHT to stringResource(R.string.edge_right)
                        )
                        positions.forEachIndexed { idx, (pos, label) ->
                            SegmentedButton(
                                selected = preferences.edgeTriggerPosition == pos,
                                onClick = { onEdgeTriggerPositionChange(pos) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = positions.size),
                                modifier = Modifier.testTag("settings_edge_${pos.name.lowercase()}")
                            ) {
                                Text(label)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_edge_visible_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = preferences.edgeTriggerVisible,
                        onCheckedChange = onEdgeTriggerVisibleChange,
                        modifier = Modifier.testTag("settings_edge_visible_switch")
                    )
                }
            }
        }
    }
}

@Composable
fun TileDetailDialog(
    tileId: TileId,
    systemStatus: SystemStatusSnapshot,
    onDismiss: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onRingVolumeChange: (Float) -> Unit,
    onCycleSoundMode: () -> Unit,
    onOpenVolumePanel: () -> Unit
) {
    InWindowDialogContainer(onDismiss = onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (tileId) {
                    TileId.INTERNET -> Icons.Rounded.Wifi
                    TileId.BLUETOOTH -> Icons.Rounded.Bluetooth
                    else -> Icons.Rounded.VolumeUp
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = when (tileId) {
                    TileId.INTERNET -> stringResource(R.string.tile_internet)
                    TileId.BLUETOOTH -> stringResource(R.string.tile_bluetooth)
                    else -> stringResource(R.string.tile_sound_mode)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (tileId) {
                TileId.INTERNET -> {
                    Text(
                        text = when {
                            systemStatus.wifiConnected -> "Wi-Fi bağlantısı aktif ve çevrimiçi."
                            systemStatus.cellularConnected -> "Mobil veri bağlantısı aktif."
                            else -> "Aktif ağ bağlantısı algılanmadı."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenInternetPanel()
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Android İnternet Panelini Aç")
                    }
                }

                TileId.BLUETOOTH -> {
                    Text(
                        text = if (systemStatus.bluetoothEnabled) {
                            "Bluetooth adaptörü şu anda açık."
                        } else {
                            "Bluetooth kapalı. Eşleştirme ve cihaz yönetimi için Bluetooth ayarlarını açabilirsiniz."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenBluetoothSettings()
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bluetooth Ayarlarını Aç")
                    }
                }

                else -> {
                    val ringerLabel = when (systemStatus.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT -> "Sessiz"
                        AudioManager.RINGER_MODE_VIBRATE -> "Titreşim"
                        else -> "Sesli"
                    }
                    FilterChip(
                        selected = true,
                        onClick = onCycleSoundMode,
                        leadingIcon = {
                            Icon(
                                imageVector = when (systemStatus.ringerMode) {
                                    AudioManager.RINGER_MODE_SILENT -> Icons.Rounded.VolumeOff
                                    AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration
                                    else -> Icons.Rounded.VolumeUp
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Mod: $ringerLabel (Değiştir)") }
                    )

                    ExpressivePillSlider(
                        value = systemStatus.mediaVolumeNormalized,
                        onValueChange = onMediaVolumeChange,
                        icon = Icons.Rounded.VolumeUp,
                        label = stringResource(R.string.media_volume_label),
                        testTag = "detail_media_volume"
                    )
                    ExpressivePillSlider(
                        value = systemStatus.ringVolumeNormalized,
                        onValueChange = onRingVolumeChange,
                        icon = Icons.Rounded.NotificationsActive,
                        label = stringResource(R.string.ring_volume_label),
                        testTag = "detail_ring_volume"
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (tileId == TileId.SOUND_MODE) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenVolumePanel()
                    }
                ) {
                    Text("Sistem Ses Paneli")
                }
            }
            TextButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tamam")
            }
        }
    }
}

@Composable
fun PowerAndSystemMenuDialog(
    onDismiss: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onCollapseShade: () -> Unit
) {
    InWindowDialogContainer(onDismiss = onDismiss) {
        Text(
            text = "Sistem ve Oturum",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PowerMenuActionItem(
                icon = Icons.Rounded.Settings,
                title = "Erişilebilirlik (Her Yerden Aç)",
                subtitle = "Uygulama dışından paneli aşağı çek",
                onClick = {
                    onDismiss()
                    onOpenAccessibilitySettings()
                }
            )
            PowerMenuActionItem(
                icon = Icons.Rounded.NotificationsActive,
                title = "Bildirim Erişimi Ayarları",
                subtitle = "Canlı bildirim köprüsünü yönet",
                onClick = {
                    onDismiss()
                    onOpenNotificationAccess()
                }
            )
            PowerMenuActionItem(
                icon = Icons.Rounded.Brightness6,
                title = "Ekran ve Parlaklık",
                subtitle = "Sistem ekran ayarlarını aç",
                onClick = {
                    onDismiss()
                    onOpenDisplaySettings()
                }
            )
            PowerMenuActionItem(
                icon = Icons.Rounded.Settings,
                title = "Android Sistem Ayarları",
                subtitle = "Tam cihaz ayarlarına git",
                onClick = {
                    onDismiss()
                    onOpenSystemSettings()
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onDismiss()
                    onCollapseShade()
                },
                shape = CircleShape
            ) {
                Text("Paneli Kapat")
            }
        }
    }
}

@Composable
private fun PowerMenuActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
