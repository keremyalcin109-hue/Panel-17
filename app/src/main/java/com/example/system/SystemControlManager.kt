package com.example.system

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.PanelNotificationItem
import com.example.model.SystemStatusSnapshot
import com.example.service.AccessibilityBridge
import com.example.service.NotificationBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

class SystemControlManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val _status = MutableStateFlow(SystemStatusSnapshot())
    val status: StateFlow<SystemStatusSnapshot> = _status.asStateFlow()

    private val _localPostedNotifications =
        MutableStateFlow<List<PanelNotificationItem>>(emptyList())
    val localPostedNotifications: StateFlow<List<PanelNotificationItem>> =
        _localPostedNotifications.asStateFlow()

    private var torchCameraId: String? = null
    private var torchSupported: Boolean = false
    private var isRegistered = false
    private var ambientAudioJob: Job? = null
    private var clockJob: Job? = null
    private var testNotificationCounter = 1

    private val trLocale = Locale("tr", "TR")
    private val timeFormat = SimpleDateFormat("HH:mm", trLocale)
    private val dateFormat = SimpleDateFormat("d MMM, EEE", trLocale)

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _status.update { it.copy(flashlightOn = enabled) }
            }
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshSystemSnapshot()
        }
    }

    init {
        discoverTorchCamera()
        ensureNotificationChannel()
        refreshSystemSnapshot()
    }

    fun startObserving() {
        if (!isRegistered) {
            isRegistered = true
            runCatching {
                cameraManager.registerTorchCallback(torchCallback, null)
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction("android.media.VOLUME_CHANGED_ACTION")
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            }
            ContextCompat.registerReceiver(
                context,
                systemReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        if (clockJob == null) {
            clockJob = scope.launch {
                while (isActive) {
                    refreshSystemSnapshot()
                    delay(15_000L)
                }
            }
        }
        refreshSystemSnapshot()
    }

    fun stopObserving() {
        if (isRegistered) {
            isRegistered = false
            runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
            runCatching { context.unregisterReceiver(systemReceiver) }
        }
        clockJob?.cancel()
        clockJob = null
        stopAmbientPreview()
    }

    fun refreshSystemSnapshot() {
        val now = Date()
        val timeText = timeFormat.format(now)
        val dateText = dateFormat.format(now)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 85
        val statusExtra = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = statusExtra == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusExtra == BatteryManager.BATTERY_STATUS_FULL

        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
        val wifiConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellularConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val bluetoothEnabled = runCatching {
            bluetoothManager?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val maxMedia = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curMedia = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxRing = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val curRing = audioManager.getStreamVolume(AudioManager.STREAM_RING)

        val locationEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { locationManager.isLocationEnabled }.getOrDefault(false)
        } else {
            runCatching {
                Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE) !=
                    Settings.Secure.LOCATION_MODE_OFF
            }.getOrDefault(false)
        }

        val airplaneMode = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val autoRotate = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                0
            ) != 0
        }.getOrDefault(false)

        val dndActive = notificationManager.currentInterruptionFilter !=
            NotificationManager.INTERRUPTION_FILTER_ALL

        val sysBrightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
        }.getOrDefault(180)

        _status.update { prev ->
            prev.copy(
                timeText = timeText,
                dateText = dateText,
                batteryPercent = batteryPct.coerceIn(0, 100),
                isCharging = isCharging,
                wifiConnected = wifiConnected,
                cellularConnected = cellularConnected,
                bluetoothEnabled = bluetoothEnabled,
                ringerMode = audioManager.ringerMode,
                brightnessNormalized = if (prev.brightnessNormalized > 0f) {
                    prev.brightnessNormalized
                } else {
                    (sysBrightness / 255f).coerceIn(0.05f, 1f)
                },
                mediaVolumeNormalized = (curMedia.toFloat() / maxMedia).coerceIn(0f, 1f),
                ringVolumeNormalized = (curRing.toFloat() / maxRing).coerceIn(0f, 1f),
                batterySaverOn = powerManager.isPowerSaveMode,
                locationEnabled = locationEnabled,
                airplaneModeOn = airplaneMode,
                autoRotateOn = autoRotate,
                dndActive = dndActive,
                hasNotificationAccess = NotificationBridge.isNotificationAccessEnabled(context),
                hasAccessibilityAccess = AccessibilityBridge.isAccessibilityEnabled(context)
            )
        }
    }

    fun isTorchAvailable(): Boolean = torchSupported

    fun toggleFlashlight(): Boolean {
        val camId = torchCameraId
        val next = !_status.value.flashlightOn
        if (camId != null && torchSupported) {
            val toggled = runCatching {
                cameraManager.setTorchMode(camId, next)
                true
            }.getOrDefault(false)
            if (toggled) {
                _status.update { it.copy(flashlightOn = next) }
                return true
            }
        }
        // Graceful fallback indicator on emulators without physical camera flash
        _status.update { it.copy(flashlightOn = next) }
        return false
    }

    fun setWindowBrightness(activity: Activity?, normalized: Float) {
        val clamped = normalized.coerceIn(0.05f, 1f)
        _status.update { it.copy(brightnessNormalized = clamped) }
        if (activity != null) {
            activity.window?.let { window ->
                val lp = window.attributes
                lp.screenBrightness = clamped
                window.attributes = lp
            }
        } else if (Settings.System.canWrite(context)) {
            runCatching {
                val target = (clamped * 255f).toInt().coerceIn(10, 255)
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    target
                )
            }
        }
    }

    fun setMediaVolume(normalized: Float) {
        val clamped = normalized.coerceIn(0f, 1f)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * max).toInt().coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        _status.update { it.copy(mediaVolumeNormalized = clamped) }
    }

    fun setRingVolume(normalized: Float) {
        val clamped = normalized.coerceIn(0f, 1f)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val target = (clamped * max).toInt().coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_RING, target, 0)
        }
        _status.update { it.copy(ringVolumeNormalized = clamped) }
    }

    fun cycleSoundMode() {
        val current = audioManager.ringerMode
        val next = when (current) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        val applied = runCatching {
            audioManager.ringerMode = next
            true
        }.getOrDefault(false)

        if (applied) {
            _status.update { it.copy(ringerMode = audioManager.ringerMode) }
        } else {
            // Silent mode requires DND policy access on newer Android versions; fallback to Vibrate/Normal
            val safeNext = if (current == AudioManager.RINGER_MODE_NORMAL) {
                AudioManager.RINGER_MODE_VIBRATE
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
            runCatching { audioManager.ringerMode = safeNext }
            _status.update { it.copy(ringerMode = audioManager.ringerMode) }
        }
    }

    fun toggleNightLightOverlay() {
        _status.update { it.copy(nightLightOn = !it.nightLightOn) }
    }

    fun toggleHotspotDisplay() {
        _status.update { it.copy(hotspotOn = !it.hotspotOn) }
    }

    fun openInternetPanel() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        launchSettingsIntent(intent)
    }

    fun openBluetoothSettings() = launchSettingsIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openDisplaySettings() = launchSettingsIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    fun openBatterySaverSettings() = launchSettingsIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    fun openLocationSettings() = launchSettingsIntent(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    fun openAirplaneSettings() = launchSettingsIntent(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun openDndSettings() = launchSettingsIntent(Intent(Settings.ACTION_SOUND_SETTINGS))
    fun openVolumePanel() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_VOLUME)
        } else {
            Intent(Settings.ACTION_SOUND_SETTINGS)
        }
        launchSettingsIntent(intent)
    }

    fun openHotspotSettings() {
        val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
        launchSettingsIntent(intent)
    }

    fun openSystemSettings() = launchSettingsIntent(Intent(Settings.ACTION_SETTINGS))

    fun openNotificationListenerSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openAccessibilitySettings() {
        launchSettingsIntent(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postSampleSystemNotification() {
        val index = testNotificationCounter++
        val templates = listOf(
            Triple(
                "Android Sistemi",
                "Pil optimizasyonu hazır",
                "Uyarlanabilir pil ve arka plan denetimleri etkinleştirildi."
            ),
            Triple(
                "Güvenlik Merkezi",
                "Cihaz koruması güncel",
                "Son güvenlik taraması tamamlandı. Herhangi bir risk bulunamadı."
            ),
            Triple(
                "Takvim",
                "Akşam Toplantısı · 19:00",
                "15 dakika sonra başlıyor · Çevrimiçi bağlantı hazır"
            )
        )
        val (appTitle, title, body) = templates[(index - 1) % templates.size]
        val key = "local_panel17_$index"

        if (hasPostNotificationPermission()) {
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                index,
                tapIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("$appTitle · $title")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            runCatching { notificationManager.notify(1000 + index, notification) }
        }

        // Also show immediately inside Panel 17 if NotificationListenerService is not connected
        if (!NotificationBridge.isConnected.value) {
            val item = PanelNotificationItem(
                key = key,
                packageName = context.packageName,
                appName = appTitle,
                title = title,
                text = body,
                bigText = "$body\n\nDokunarak kapatabilir veya kaydırarak silebilirsiniz.",
                timestampMillis = System.currentTimeMillis(),
                isOngoing = false,
                isLocalTest = true
            )
            _localPostedNotifications.update { listOf(item) + it }
        }
    }

    fun dismissLocalNotification(key: String) {
        _localPostedNotifications.update { list -> list.filterNot { it.key == key } }
    }

    fun clearLocalNotifications() {
        _localPostedNotifications.value = emptyList()
    }

    fun startAmbientPreview(onProgressTick: (Float) -> Unit) {
        if (ambientAudioJob?.isActive == true) return
        ambientAudioJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val bufferSamples = sampleRate / 10
            val audioTrack = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSamples * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            runCatching { audioTrack?.play() }
            val pcm = ShortArray(bufferSamples)
            var phase1 = 0.0
            var phase2 = 0.0
            var elapsed = 0f

            while (isActive) {
                for (i in pcm.indices) {
                    val sample = (sin(phase1) * 0.45 + sin(phase2) * 0.30) * 2800.0
                    pcm[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    phase1 += 2.0 * PI * 220.0 / sampleRate
                    phase2 += 2.0 * PI * 329.63 / sampleRate
                }
                runCatching { audioTrack?.write(pcm, 0, pcm.size) }
                elapsed = (elapsed + 0.008f) % 1.0f
                onProgressTick(elapsed)
                if (audioTrack == null) delay(100L)
            }

            runCatching {
                audioTrack?.stop()
                audioTrack?.release()
            }
        }
    }

    fun stopAmbientPreview() {
        ambientAudioJob?.cancel()
        ambientAudioJob = null
    }

    private fun discoverTorchCamera() {
        runCatching {
            for (id in cameraManager.cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id
                    torchSupported = true
                    return
                }
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Panel 17 Bildirimleri",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Panel 17 test ve sistem bildirim kanalı"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun launchSettingsIntent(intent: Intent) {
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    companion object {
        private const val CHANNEL_ID = "panel17_channel"
    }
}
