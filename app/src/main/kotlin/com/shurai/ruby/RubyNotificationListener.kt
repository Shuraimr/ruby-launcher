// Thin NotificationListenerService required for MediaSessionManager.getActiveSessions and
// unread contact indicators. Never logs or persists notification contents.
//
// MediaSessionManager.getActiveSessions ve okunmamış kişi göstergesi için gereken ince
// NotificationListenerService. Bildirim içeriğini asla kaydetmez ya da günlüğe yazmaz.
package com.shurai.ruby

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.shurai.ruby.core.platform.widget.NotificationBridge
import org.koin.core.context.GlobalContext
import java.util.Locale

class RubyNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        publishActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        publishActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        publishActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        bridge()?.clear()
    }

    private fun publishActiveNotifications() {
        val bridge = bridge() ?: return
        val locale = Locale.getDefault()
        val selfPkg = packageName
        val (texts, packages) = runCatching {
            val active = activeNotifications.orEmpty().filterNot { it.isOngoing }
            val textSet = active
                .flatMap { sbn ->
                    val extras = sbn.notification?.extras ?: return@flatMap emptyList()
                    listOfNotNull(
                        extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                        extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString(),
                        extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
                    )
                }
                .mapNotNull { raw -> raw.trim().takeIf { it.isNotEmpty() }?.lowercase(locale) }
                .toSet()
            val pkgSet = active
                .mapNotNull { sbn -> sbn.packageName?.takeIf { it.isNotBlank() && it != selfPkg } }
                .toSet()
            textSet to pkgSet
        }.getOrDefault(emptySet<String>() to emptySet())
        bridge.updateActiveTexts(texts)
        bridge.updateActivePackages(packages)
    }

    private fun bridge(): NotificationBridge? =
        GlobalContext.getOrNull()?.getOrNull<NotificationBridge>()
}
