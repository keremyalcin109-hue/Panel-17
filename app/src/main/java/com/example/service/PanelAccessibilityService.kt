package com.example.service

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.PanelPreferencesRepository
import com.example.data.PanelUserPreferences
import com.example.model.EdgeTriggerPosition
import com.example.model.MediaPreviewState
import com.example.model.PanelMode
import com.example.model.QuickTileConfig
import com.example.model.QuickTileUiState
import com.example.model.SystemStatusSnapshot
import com.example.model.ThemePreference
import com.example.model.TileId
import com.example.system.SystemControlManager
import com.example.ui.components.Android17StatusBarOverlay
import com.example.ui.components.PanelShadeCoreBody
import com.example.ui.components.PowerAndSystemMenuDialog
import com.example.ui.components.TileDetailDialog
import com.example.ui.theme.Panel17Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

object AccessibilityBridge {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isOverlayOpen = MutableStateFlow(false)
    val isOverlayOpen: StateFlow<Boolean> = _isOverlayOpen.asStateFlow()

    private var serviceRef: WeakReference<PanelAccessibilityService>? = null

    internal fun attach(service: PanelAccessibilityService) {
        serviceRef = WeakReference(service)
        _isConnected.value = true
    }

    internal fun detach() {
        serviceRef = null
        _isConnected.value = false
        _isOverlayOpen.value = false
    }

    internal fun setOverlayOpenState(open: Boolean) {
        _isOverlayOpen.value = open
    }

    fun openOverlay(): Boolean {
        val service = serviceRef?.get() ?: return false
        service.showShadeOverlay()
        return true
    }

    fun closeOverlay(): Boolean {
        val service = serviceRef?.get() ?: return false
        service.hideShadeOverlay()
        return true
    }

    fun toggleOverlay(): Boolean {
        val service = serviceRef?.get() ?: return false
        if (_isOverlayOpen.value) {
            service.hideShadeOverlay()
        } else {
            service.showShadeOverlay()
        }
        return true
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (_isConnected.value) return true
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val target = ComponentName(context, PanelAccessibilityService::class.java)
        return enabledServices.split(':').any {
            ComponentName.unflattenFromString(it) == target
        }
    }
}

private class ServiceComposeOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    fun onCreate() {
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}

class PanelAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var preferencesRepo: PanelPreferencesRepository
    private lateinit var systemControlManager: SystemControlManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var triggerOwner: ServiceComposeOwner? = null
    private var triggerView: ComposeView? = null
    private var triggerLayoutParams: WindowManager.LayoutParams? = null

    private var shadeOwner: ServiceComposeOwner? = null
    private var shadeView: ComposeView? = null

    private var accessibilityButtonCallback: Any? = null

    private val currentPreferences = MutableStateFlow(PanelUserPreferences())
    private val overlayMediaState = MutableStateFlow(MediaPreviewState())
    private val overlayExpandedKeys = MutableStateFlow<Set<String>>(emptySet())
    private var overlayTrackIndex = 0
    private val trackLibrary = listOf(
        "Android 17 Sistem Ambiyansı" to "Material You Ses Stüdyosu",
        "Gece Safir Rezonansı" to "AOSP Akustik Katmanı",
        "Odak Dalgaları 432 Hz" to "Panel 17 Sentezleyici"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        preferencesRepo = PanelPreferencesRepository(this)
        systemControlManager = SystemControlManager(this, serviceScope)
        systemControlManager.startObserving()

        AccessibilityBridge.attach(this)
        attachEdgeTriggerHandle()

        serviceScope.launch {
            preferencesRepo.preferencesFlow.collectLatest { prefs ->
                currentPreferences.value = prefs
                updateEdgeTriggerLayout(prefs)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val callback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
                override fun onClicked(controller: AccessibilityButtonController?) {
                    AccessibilityBridge.toggleOverlay()
                }
            }
            accessibilityButtonCallback = callback
            runCatching {
                accessibilityButtonController.registerAccessibilityButtonCallback(callback)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally minimal: we never inspect or collect user screen content.
    }

    override fun onInterrupt() {
        hideShadeOverlay()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val cb = accessibilityButtonCallback as? AccessibilityButtonController.AccessibilityButtonCallback
            if (cb != null) {
                runCatching { accessibilityButtonController.unregisterAccessibilityButtonCallback(cb) }
            }
        }
        hideShadeOverlay()
        detachEdgeTriggerHandle()
        systemControlManager.stopObserving()
        serviceScope.cancel()
        AccessibilityBridge.detach()
    }

    private fun attachEdgeTriggerHandle() {
        if (triggerView != null) return
        val owner = ServiceComposeOwner().also { it.onCreate() }
        triggerOwner = owner

        val params = buildTriggerLayoutParams(currentPreferences.value)
        triggerLayoutParams = params

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val prefs by currentPreferences.collectAsState()
                val sys by systemControlManager.status.collectAsState()
                val liveNotifications by NotificationBridge.liveNotifications.collectAsState()
                val localNotifications by systemControlManager.localPostedNotifications.collectAsState()
                val bridgeConnected by NotificationBridge.isConnected.collectAsState()
                val overlayOpen by AccessibilityBridge.isOverlayOpen.collectAsState()

                val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
                val useDark = when (prefs.themePreference) {
                    ThemePreference.SYSTEM -> systemDark
                    ThemePreference.DARK -> true
                    ThemePreference.LIGHT -> false
                }

                if (!overlayOpen) {
                    if (prefs.customStatusBarEnabled) {
                        val notifications = if (bridgeConnected) liveNotifications else localNotifications
                        Panel17Theme(
                            darkTheme = useDark,
                            shadeTransparency = prefs.shadeTransparency
                        ) {
                            Android17StatusBarOverlay(
                                status = sys,
                                notifications = notifications,
                                style = prefs.statusBarStyle,
                                onPullDownOrTap = { showShadeOverlay() },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        EdgeTriggerPill(
                            visiblePill = prefs.edgeTriggerVisible,
                            onPullDownOrTap = { showShadeOverlay() }
                        )
                    }
                }
            }
        }
        triggerView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun buildTriggerLayoutParams(prefs: PanelUserPreferences): WindowManager.LayoutParams {
        val isFullStatusBar = prefs.customStatusBarEnabled
        return WindowManager.LayoutParams(
            if (isFullStatusBar) WindowManager.LayoutParams.MATCH_PARENT else dpToPx(124),
            if (isFullStatusBar) resolveStatusBarHeightPx() else dpToPx(24),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (isFullStatusBar) {
                Gravity.TOP or Gravity.START
            } else {
                gravityFor(prefs.edgeTriggerPosition)
            }
            y = if (isFullStatusBar) 0 else dpToPx(2)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun updateEdgeTriggerLayout(prefs: PanelUserPreferences) {
        val view = triggerView ?: return
        val updated = buildTriggerLayoutParams(prefs)
        val current = triggerLayoutParams
        if (current == null ||
            current.width != updated.width ||
            current.height != updated.height ||
            current.gravity != updated.gravity ||
            current.y != updated.y
        ) {
            triggerLayoutParams = updated
            if (view.isAttachedToWindow) {
                runCatching { windowManager.updateViewLayout(view, updated) }
            }
        }
    }

    private fun resolveStatusBarHeightPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val dimenPx = if (resId > 0) resources.getDimensionPixelSize(resId) else 0
        return dimenPx.coerceAtLeast(dpToPx(34))
    }

    private fun gravityFor(position: EdgeTriggerPosition): Int {
        return Gravity.TOP or when (position) {
            EdgeTriggerPosition.CENTER -> Gravity.CENTER_HORIZONTAL
            EdgeTriggerPosition.RIGHT -> Gravity.END
            EdgeTriggerPosition.LEFT -> Gravity.START
        }
    }

    private fun detachEdgeTriggerHandle() {
        triggerView?.let { view ->
            view.disposeComposition()
            if (view.isAttachedToWindow) {
                runCatching { windowManager.removeView(view) }
            }
        }
        triggerView = null
        triggerOwner?.onDestroy()
        triggerOwner = null
        triggerLayoutParams = null
    }

    fun showShadeOverlay() {
        if (shadeView != null) return
        systemControlManager.refreshSystemSnapshot()
        AccessibilityBridge.setOverlayOpenState(true)

        val owner = ServiceComposeOwner().also { it.onCreate() }
        shadeOwner = owner

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = ComposeView(this).apply {
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    hideShadeOverlay()
                    true
                } else {
                    false
                }
            }
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                OverlayShadeRoot()
            }
        }
        shadeView = view
        runCatching {
            windowManager.addView(view, params)
            view.requestFocus()
        }
    }

    fun hideShadeOverlay() {
        shadeView?.let { view ->
            view.disposeComposition()
            if (view.isAttachedToWindow) {
                runCatching { windowManager.removeView(view) }
            }
        }
        shadeView = null
        shadeOwner?.onDestroy()
        shadeOwner = null
        AccessibilityBridge.setOverlayOpenState(false)
    }

    @Composable
    private fun OverlayShadeRoot() {
        val prefs by currentPreferences.collectAsState()
        val sys by systemControlManager.status.collectAsState()
        val liveNotifications by NotificationBridge.liveNotifications.collectAsState()
        val localNotifications by systemControlManager.localPostedNotifications.collectAsState()
        val bridgeConnected by NotificationBridge.isConnected.collectAsState()
        val mediaState by overlayMediaState.collectAsState()
        val expandedKeys by overlayExpandedKeys.collectAsState()

        val notifications = if (bridgeConnected) liveNotifications else localNotifications
        var activeMode by remember { mutableStateOf(PanelMode.UNIFIED) }
        var isQsExpanded by remember { mutableStateOf(false) }
        var detailTile by remember { mutableStateOf<TileId?>(null) }
        var isPowerMenuOpen by remember { mutableStateOf(false) }

        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val useDark = when (prefs.themePreference) {
            ThemePreference.SYSTEM -> systemDark
            ThemePreference.DARK -> true
            ThemePreference.LIGHT -> false
        }

        val tiles = remember(prefs.tileConfigs, sys, prefs.themePreference) {
            buildOverlayTileStates(prefs.tileConfigs, sys, prefs.themePreference)
        }

        Panel17Theme(
            darkTheme = useDark,
            shadeTransparency = prefs.shadeTransparency
        ) {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(
                    initialOffsetY = { -it / 3 },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    PanelShadeCoreBody(
                        activeMode = activeMode,
                        isQuickSettingsExpanded = isQsExpanded || activeMode == PanelMode.CONTROLS,
                        systemStatus = sys,
                        tiles = tiles,
                        notifications = notifications,
                        expandedNotificationKeys = expandedKeys,
                        mediaState = mediaState,
                        hapticsEnabled = prefs.hapticsEnabled,
                        showMediaCard = prefs.showMediaCard,
                        showEditorAndSettingsButtons = false,
                        onSetPanelMode = { mode ->
                            activeMode = mode
                            if (mode == PanelMode.CONTROLS) isQsExpanded = true
                        },
                        onToggleExpandQs = { isQsExpanded = !isQsExpanded },
                        onOpenEditTiles = {
                            hideShadeOverlay()
                            openMainApp()
                        },
                        onOpenSettings = {
                            hideShadeOverlay()
                            openMainApp()
                        },
                        onOpenPowerMenu = { isPowerMenuOpen = true },
                        onTileClick = { tile -> handleOverlayTileClick(tile.id, systemDark) },
                        onTileLongClick = { tile ->
                            when (tile.id) {
                                TileId.INTERNET, TileId.BLUETOOTH, TileId.SOUND_MODE -> detailTile = tile.id
                                else -> handleOverlayTileClick(tile.id, systemDark)
                            }
                        },
                        onBrightnessChange = { level -> systemControlManager.setWindowBrightness(null, level) },
                        onMediaVolumeChange = systemControlManager::setMediaVolume,
                        onOpenVolumePanel = {
                            hideShadeOverlay()
                            systemControlManager.openVolumePanel()
                        },
                        onToggleMediaPlay = {
                            val next = !overlayMediaState.value.isPlaying
                            if (next) {
                                overlayMediaState.update { it.copy(isPlaying = true) }
                                systemControlManager.startAmbientPreview { p ->
                                    val sec = (p * 160).toInt()
                                    overlayMediaState.update {
                                        it.copy(progress = p, elapsedLabel = "%02d:%02d".format(sec / 60, sec % 60))
                                    }
                                }
                            } else {
                                systemControlManager.stopAmbientPreview()
                                overlayMediaState.update { it.copy(isPlaying = false) }
                            }
                        },
                        onMediaPrev = {
                            overlayTrackIndex = (overlayTrackIndex - 1 + trackLibrary.size) % trackLibrary.size
                            val (t, a) = trackLibrary[overlayTrackIndex]
                            overlayMediaState.update { it.copy(trackTitle = t, artist = a, progress = 0f, elapsedLabel = "00:00") }
                        },
                        onMediaNext = {
                            overlayTrackIndex = (overlayTrackIndex + 1) % trackLibrary.size
                            val (t, a) = trackLibrary[overlayTrackIndex]
                            overlayMediaState.update { it.copy(trackTitle = t, artist = a, progress = 0.08f, elapsedLabel = "00:12") }
                        },
                        onGrantNotificationAccess = {
                            hideShadeOverlay()
                            systemControlManager.openNotificationListenerSettings()
                        },
                        onSendTestNotification = systemControlManager::postSampleSystemNotification,
                        onToggleNotificationExpand = { key ->
                            overlayExpandedKeys.update { cur -> if (key in cur) cur - key else cur + key }
                        },
                        onOpenNotification = { item ->
                            if (item.isLocalTest) {
                                overlayExpandedKeys.update { cur ->
                                    if (item.key in cur) cur - item.key else cur + item.key
                                }
                            } else {
                                hideShadeOverlay()
                                NotificationBridge.openNotification(item.key)
                            }
                        },
                        onDismissNotification = { item ->
                            if (item.isLocalTest) {
                                systemControlManager.dismissLocalNotification(item.key)
                            } else {
                                NotificationBridge.dismissNotification(item.key)
                            }
                        },
                        onClearAllNotifications = {
                            systemControlManager.clearLocalNotifications()
                            NotificationBridge.clearAllClearable()
                        },
                        onCollapse = { hideShadeOverlay() }
                    )
                }
            }

            detailTile?.let { id ->
                TileDetailDialog(
                    tileId = id,
                    systemStatus = sys,
                    onDismiss = { detailTile = null },
                    onOpenInternetPanel = {
                        hideShadeOverlay()
                        systemControlManager.openInternetPanel()
                    },
                    onOpenBluetoothSettings = {
                        hideShadeOverlay()
                        systemControlManager.openBluetoothSettings()
                    },
                    onMediaVolumeChange = systemControlManager::setMediaVolume,
                    onRingVolumeChange = systemControlManager::setRingVolume,
                    onCycleSoundMode = systemControlManager::cycleSoundMode,
                    onOpenVolumePanel = {
                        hideShadeOverlay()
                        systemControlManager.openVolumePanel()
                    }
                )
            }

            if (isPowerMenuOpen) {
                PowerAndSystemMenuDialog(
                    onDismiss = { isPowerMenuOpen = false },
                    onOpenSystemSettings = {
                        hideShadeOverlay()
                        systemControlManager.openSystemSettings()
                    },
                    onOpenDisplaySettings = {
                        hideShadeOverlay()
                        systemControlManager.openDisplaySettings()
                    },
                    onOpenNotificationAccess = {
                        hideShadeOverlay()
                        systemControlManager.openNotificationListenerSettings()
                    },
                    onOpenAccessibilitySettings = {
                        hideShadeOverlay()
                        systemControlManager.openAccessibilitySettings()
                    },
                    onCollapseShade = { hideShadeOverlay() }
                )
            }
        }
    }

    private fun handleOverlayTileClick(tileId: TileId, isSystemDark: Boolean) {
        when (tileId) {
            TileId.INTERNET -> {
                hideShadeOverlay()
                systemControlManager.openInternetPanel()
            }
            TileId.BLUETOOTH -> {
                hideShadeOverlay()
                systemControlManager.openBluetoothSettings()
            }
            TileId.FLASHLIGHT -> systemControlManager.toggleFlashlight()
            TileId.DND -> {
                hideShadeOverlay()
                systemControlManager.openDndSettings()
            }
            TileId.DARK_THEME -> {
                val nextTheme = when (currentPreferences.value.themePreference) {
                    ThemePreference.SYSTEM -> if (isSystemDark) ThemePreference.LIGHT else ThemePreference.DARK
                    ThemePreference.DARK -> ThemePreference.LIGHT
                    ThemePreference.LIGHT -> ThemePreference.DARK
                }
                serviceScope.launch { preferencesRepo.setThemePreference(nextTheme) }
            }
            TileId.SOUND_MODE -> systemControlManager.cycleSoundMode()
            TileId.AUTO_ROTATE -> {
                hideShadeOverlay()
                systemControlManager.openDisplaySettings()
            }
            TileId.BATTERY_SAVER -> {
                hideShadeOverlay()
                systemControlManager.openBatterySaverSettings()
            }
            TileId.LOCATION -> {
                hideShadeOverlay()
                systemControlManager.openLocationSettings()
            }
            TileId.AIRPLANE -> {
                hideShadeOverlay()
                systemControlManager.openAirplaneSettings()
            }
            TileId.HOTSPOT -> {
                hideShadeOverlay()
                systemControlManager.openHotspotSettings()
            }
            TileId.NIGHT_LIGHT -> systemControlManager.toggleNightLightOverlay()
        }
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    private fun buildOverlayTileStates(
        configs: List<QuickTileConfig>,
        sys: SystemStatusSnapshot,
        themePref: ThemePreference
    ): List<QuickTileUiState> {
        return configs.sortedBy { it.order }.map { cfg ->
            val (title, subtitle, active) = when (cfg.id) {
                TileId.INTERNET -> Triple(
                    "İnternet",
                    when {
                        sys.wifiConnected -> "Wi-Fi bağlı"
                        sys.cellularConnected -> "Mobil veri (5G)"
                        sys.airplaneModeOn -> "Uçak modu"
                        else -> "Bağlı değil"
                    },
                    sys.wifiConnected || sys.cellularConnected
                )
                TileId.BLUETOOTH -> Triple("Bluetooth", if (sys.bluetoothEnabled) "Açık" else "Kapalı", sys.bluetoothEnabled)
                TileId.FLASHLIGHT -> Triple("Fener", if (sys.flashlightOn) "Açık" else "Kapalı", sys.flashlightOn)
                TileId.DND -> Triple("Rahatsız Etmeyin", if (sys.dndActive) "Etkin" else "Kapalı", sys.dndActive)
                TileId.DARK_THEME -> Triple(
                    "Karanlık tema",
                    when (themePref) {
                        ThemePreference.SYSTEM -> "Sistem"
                        ThemePreference.DARK -> "Açık"
                        ThemePreference.LIGHT -> "Kapalı"
                    },
                    themePref == ThemePreference.DARK
                )
                TileId.SOUND_MODE -> Triple(
                    "Ses modu",
                    when (sys.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT -> "Sessiz"
                        AudioManager.RINGER_MODE_VIBRATE -> "Titreşim"
                        else -> "Sesli"
                    },
                    sys.ringerMode == AudioManager.RINGER_MODE_NORMAL
                )
                TileId.AUTO_ROTATE -> Triple("Otomatik döndür", if (sys.autoRotateOn) "Açık" else "Kapalı", sys.autoRotateOn)
                TileId.BATTERY_SAVER -> Triple(
                    "Pil tasarrufu",
                    if (sys.batterySaverOn) "Etkin · %${sys.batteryPercent}" else "%${sys.batteryPercent}",
                    sys.batterySaverOn
                )
                TileId.LOCATION -> Triple("Konum", if (sys.locationEnabled) "Açık" else "Kapalı", sys.locationEnabled)
                TileId.AIRPLANE -> Triple("Uçak modu", if (sys.airplaneModeOn) "Açık" else "Kapalı", sys.airplaneModeOn)
                TileId.HOTSPOT -> Triple("Ortak erişim", if (sys.hotspotOn) "Açık" else "Kapalı", sys.hotspotOn)
                TileId.NIGHT_LIGHT -> Triple("Gece ışığı", if (sys.nightLightOn) "Sıcak ton" else "Kapalı", sys.nightLightOn)
            }
            QuickTileUiState(
                id = cfg.id,
                title = title,
                subtitle = subtitle,
                isActive = active,
                size = cfg.size,
                isEnabledInGrid = cfg.isEnabled,
                order = cfg.order,
                hasDetailSheet = cfg.id.hasDetailSheet
            )
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}

@Composable
private fun EdgeTriggerPill(
    visiblePill: Boolean,
    onPullDownOrTap: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 14f) {
                        onPullDownOrTap()
                    }
                }
            }
            .clickable(onClick = onPullDownOrTap)
            .padding(top = 4.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        if (visiblePill) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.65f))
            )
        }
    }
}
