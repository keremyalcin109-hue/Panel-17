package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EdgeTriggerPosition
import com.example.model.PanelMode
import com.example.model.QuickTileConfig
import com.example.model.StatusBarStyle
import com.example.model.ThemePreference
import com.example.model.TileId
import com.example.model.TileSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.panelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "panel17_preferences"
)

data class PanelUserPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val defaultPanelMode: PanelMode = PanelMode.UNIFIED,
    val shadeTransparency: Float = 0.88f,
    val hapticsEnabled: Boolean = true,
    val showMediaCard: Boolean = true,
    val edgeTriggerPosition: EdgeTriggerPosition = EdgeTriggerPosition.CENTER,
    val edgeTriggerVisible: Boolean = true,
    val customStatusBarEnabled: Boolean = true,
    val statusBarStyle: StatusBarStyle = StatusBarStyle.DARK_GLASS,
    val tileConfigs: List<QuickTileConfig> = defaultTileConfigs()
)

fun defaultTileConfigs(): List<QuickTileConfig> =
    TileId.entries.map { id ->
        QuickTileConfig(
            id = id,
            size = id.defaultSize,
            isEnabled = true,
            order = id.defaultOrder
        )
    }

class PanelPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val DEFAULT_PANEL_MODE = stringPreferencesKey("default_panel_mode")
        val SHADE_TRANSPARENCY = floatPreferencesKey("shade_transparency")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHOW_MEDIA_CARD = booleanPreferencesKey("show_media_card")
        val EDGE_TRIGGER_POSITION = stringPreferencesKey("edge_trigger_position")
        val EDGE_TRIGGER_VISIBLE = booleanPreferencesKey("edge_trigger_visible")
        val CUSTOM_STATUS_BAR_ENABLED = booleanPreferencesKey("custom_status_bar_enabled")
        val STATUS_BAR_STYLE = stringPreferencesKey("status_bar_style")
        val TILE_CONFIGS = stringPreferencesKey("tile_configs")
    }

    val preferencesFlow: Flow<PanelUserPreferences> = context.panelDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_PREFERENCE]?.let {
            runCatching { ThemePreference.valueOf(it) }.getOrNull()
        } ?: ThemePreference.SYSTEM

        val mode = prefs[Keys.DEFAULT_PANEL_MODE]?.let {
            runCatching { PanelMode.valueOf(it) }.getOrNull()
        } ?: PanelMode.UNIFIED

        val edgePos = prefs[Keys.EDGE_TRIGGER_POSITION]?.let {
            runCatching { EdgeTriggerPosition.valueOf(it) }.getOrNull()
        } ?: EdgeTriggerPosition.CENTER

        val statusStyle = prefs[Keys.STATUS_BAR_STYLE]?.let {
            runCatching { StatusBarStyle.valueOf(it) }.getOrNull()
        } ?: StatusBarStyle.DARK_GLASS

        val transparency = prefs[Keys.SHADE_TRANSPARENCY] ?: 0.88f
        val haptics = prefs[Keys.HAPTICS_ENABLED] ?: true
        val showMedia = prefs[Keys.SHOW_MEDIA_CARD] ?: true
        val edgeVisible = prefs[Keys.EDGE_TRIGGER_VISIBLE] ?: true
        val customStatusBar = prefs[Keys.CUSTOM_STATUS_BAR_ENABLED] ?: true
        val tiles = decodeTileConfigs(prefs[Keys.TILE_CONFIGS])

        PanelUserPreferences(
            themePreference = theme,
            defaultPanelMode = mode,
            shadeTransparency = transparency.coerceIn(0.65f, 0.98f),
            hapticsEnabled = haptics,
            showMediaCard = showMedia,
            edgeTriggerPosition = edgePos,
            edgeTriggerVisible = edgeVisible,
            customStatusBarEnabled = customStatusBar,
            statusBarStyle = statusStyle,
            tileConfigs = tiles
        )
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.panelDataStore.edit { it[Keys.THEME_PREFERENCE] = preference.name }
    }

    suspend fun setDefaultPanelMode(mode: PanelMode) {
        context.panelDataStore.edit { it[Keys.DEFAULT_PANEL_MODE] = mode.name }
    }

    suspend fun setShadeTransparency(alpha: Float) {
        context.panelDataStore.edit { it[Keys.SHADE_TRANSPARENCY] = alpha.coerceIn(0.65f, 0.98f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.panelDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setShowMediaCard(show: Boolean) {
        context.panelDataStore.edit { it[Keys.SHOW_MEDIA_CARD] = show }
    }

    suspend fun setEdgeTriggerPosition(position: EdgeTriggerPosition) {
        context.panelDataStore.edit { it[Keys.EDGE_TRIGGER_POSITION] = position.name }
    }

    suspend fun setEdgeTriggerVisible(visible: Boolean) {
        context.panelDataStore.edit { it[Keys.EDGE_TRIGGER_VISIBLE] = visible }
    }

    suspend fun setCustomStatusBarEnabled(enabled: Boolean) {
        context.panelDataStore.edit { it[Keys.CUSTOM_STATUS_BAR_ENABLED] = enabled }
    }

    suspend fun setStatusBarStyle(style: StatusBarStyle) {
        context.panelDataStore.edit { it[Keys.STATUS_BAR_STYLE] = style.name }
    }

    suspend fun saveTileConfigs(configs: List<QuickTileConfig>) {
        val encoded = configs.sortedBy { it.order }.joinToString("|") { cfg ->
            "${cfg.id.name}:${cfg.size.name}:${cfg.isEnabled}:${cfg.order}"
        }
        context.panelDataStore.edit { it[Keys.TILE_CONFIGS] = encoded }
    }

    suspend fun resetTileConfigs() {
        saveTileConfigs(defaultTileConfigs())
    }

    private fun decodeTileConfigs(raw: String?): List<QuickTileConfig> {
        if (raw.isNullOrBlank()) return defaultTileConfigs()
        val parsed = raw.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 4) return@mapNotNull null
            val id = runCatching { TileId.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val size = runCatching { TileSize.valueOf(parts[1]) }.getOrNull() ?: id.defaultSize
            val enabled = parts[2].toBooleanStrictOrNull() ?: true
            val order = parts[3].toIntOrNull() ?: id.defaultOrder
            QuickTileConfig(id = id, size = size, isEnabled = enabled, order = order)
        }
        if (parsed.isEmpty()) return defaultTileConfigs()
        val existingIds = parsed.map { it.id }.toSet()
        val missing = TileId.entries.filterNot { it in existingIds }.mapIndexed { index, id ->
            QuickTileConfig(
                id = id,
                size = id.defaultSize,
                isEnabled = true,
                order = parsed.size + index
            )
        }
        return (parsed + missing).sortedBy { it.order }
    }
}
