package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.model.PanelNotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

object NotificationBridge {
    private val _liveNotifications = MutableStateFlow<List<PanelNotificationItem>>(emptyList())
    val liveNotifications: StateFlow<List<PanelNotificationItem>> = _liveNotifications.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var serviceRef: WeakReference<PanelNotificationListenerService>? = null
    private val intentMap = mutableMapOf<String, PendingIntent>()

    internal fun attachService(service: PanelNotificationListenerService) {
        serviceRef = WeakReference(service)
        _isConnected.value = true
        refreshFromService(service)
    }

    internal fun detachService() {
        serviceRef = null
        _isConnected.value = false
    }

    internal fun refreshFromService(service: PanelNotificationListenerService) {
        val active = runCatching { service.activeNotifications?.toList().orEmpty() }
            .getOrDefault(emptyList())
        val pm = service.packageManager
        val newIntentMap = mutableMapOf<String, PendingIntent>()
        val items = active
            .filter { sbn ->
                // Filter out group summary duplicates without content
                val flags = sbn.notification.flags
                val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isGroupSummary
            }
            .sortedByDescending { it.postTime }
            .map { sbn ->
                sbn.notification.contentIntent?.let { newIntentMap[sbn.key] = it }
                sbn.toPanelItem(pm)
            }
        intentMap.clear()
        intentMap.putAll(newIntentMap)
        _liveNotifications.value = items
    }

    fun dismissNotification(key: String): Boolean {
        val service = serviceRef?.get() ?: return false
        return runCatching {
            service.cancelNotification(key)
            true
        }.getOrDefault(false)
    }

    fun clearAllClearable(): Boolean {
        val service = serviceRef?.get() ?: return false
        return runCatching {
            service.cancelAllNotifications()
            true
        }.getOrDefault(false)
    }

    fun openNotification(key: String): Boolean {
        val pendingIntent = intentMap[key] ?: return false
        return runCatching {
            pendingIntent.send()
            true
        }.getOrDefault(false)
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val component = ComponentName(context, PanelNotificationListenerService::class.java)
        return flat.split(":").any {
            ComponentName.unflattenFromString(it) == component
        }
    }

    private fun StatusBarNotification.toPanelItem(pm: PackageManager): PanelNotificationItem {
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val appLabel = runCatching {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrElse { packageName.substringAfterLast('.') }

        return PanelNotificationItem(
            key = key,
            packageName = packageName,
            appName = appLabel,
            title = title.ifBlank { appLabel },
            text = text.ifBlank { bigText.orEmpty() },
            bigText = bigText,
            timestampMillis = postTime,
            isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0,
            isLocalTest = false
        )
    }
}

class PanelNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationBridge.attachService(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationBridge.detachService()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        NotificationBridge.refreshFromService(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        NotificationBridge.refreshFromService(this)
    }
}
