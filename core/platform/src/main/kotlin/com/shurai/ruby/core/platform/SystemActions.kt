// System actions: notification panel, web search, default-launcher role, app version.
// Sistem eylemleri: bildirim paneli, web araması, varsayılan launcher rolü, sürüm.
package com.shurai.ruby.core.platform

import android.app.NotificationManager
import android.app.SearchManager
import android.app.StatusBarManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SystemActions(private val context: Context) {

    /**
     * There is no public API for this; launchers use the hidden StatusBarManager method via reflection
     * (needs EXPAND_STATUS_BAR). If it is blocked on a device we silently do nothing.
     *
     * Bunun açık API'si yok; launcher'lar gizli StatusBarManager yöntemini yansımayla çağırır
     * (EXPAND_STATUS_BAR ister). Bir cihazda engelliyse sessizce hiçbir şey yapmayız.
     */
    suspend fun expandNotifications() = withContext(Dispatchers.IO) {
        runCatching {
            val manager = context.getSystemService(StatusBarManager::class.java) ?: return@runCatching
            manager.javaClass.getMethod("expandNotificationsPanel").invoke(manager)
        }
        Unit
    }

    /**
     * Expands the system Quick Settings shade via StatusBarManager reflection (needs EXPAND_STATUS_BAR).
     * StatusBarManager yansımasıyla Hızlı ayarlar panelini açar (EXPAND_STATUS_BAR ister).
     */
    suspend fun expandQuickSettings() = withContext(Dispatchers.IO) {
        runCatching {
            val manager = context.getSystemService(StatusBarManager::class.java) ?: return@runCatching
            manager.javaClass.getMethod("expandSettingsPanel").invoke(manager)
        }
        Unit
    }

    /** Opens an external HTTPS URL in the user's browser. / Dış HTTPS bağlantısını kullanıcının tarayıcısında açar. */
    suspend fun openUrl(url: String) = withContext(Dispatchers.IO) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        Unit
    }

    /** Checks whether RUBY's notification listener access is granted. / RUBY bildirim dinleyici izninin açık olup olmadığını denetler. */
    suspend fun isNotificationListenerEnabled(component: ComponentName): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return@runCatching false
            nm.isNotificationListenerAccessGranted(component)
        }.getOrDefault(false)
    }

    /** Opens notification listener detail settings (falling back to the general list). / Bildirim dinleyici ayrıntı ayarını açar. */
    suspend fun openNotificationListenerSettings(component: ComponentName) = withContext(Dispatchers.IO) {
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
            putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(detail)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        Unit
    }

    /** Checks whether RUBY's lock-only AccessibilityService is enabled. / Yalnız kilit için olan erişilebilirlik servisinin açık olup olmadığını denetler. */
    suspend fun isAccessibilityServiceEnabled(component: ComponentName): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val enabled = Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0,
            ) == 1
            if (!enabled) return@runCatching false
            val services = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
            val full = component.flattenToString()
            val short = component.flattenToShortString()
            services.split(':').any { entry ->
                entry.equals(full, ignoreCase = true) || entry.equals(short, ignoreCase = true)
            }
        }.getOrDefault(false)
    }

    /** Opens system Accessibility settings so the user can enable RUBY screen lock. / Kullanıcının ekran kilidini açabilmesi için Erişilebilirlik ayarlarını açar. */
    suspend fun openAccessibilitySettings() = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }

    suspend fun webSearch(query: String) = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH)
            .putExtra(SearchManager.QUERY, query)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            // No search app: fall back to a browser. / Arama uygulaması yoksa tarayıcıya düş.
            runCatching {
                val uri = Uri.parse(WEB_SEARCH_FALLBACK + Uri.encode(query))
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        Unit
    }

    suspend fun isDefaultHome(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val roles = context.getSystemService(RoleManager::class.java) ?: return@runCatching false
            roles.isRoleAvailable(RoleManager.ROLE_HOME) && roles.isRoleHeld(RoleManager.ROLE_HOME)
        }.getOrDefault(false)
    }

    /**
     * Intent for the system "set default home app" dialog; must be started for result by an Activity.
     * Varsayılan ana ekran sistem iletişim kutusu için intent; bir Activity sonuç için başlatmalı.
     */
    fun defaultHomeRequestIntent(): Intent? =
        context.getSystemService(RoleManager::class.java)?.createRequestRoleIntent(RoleManager.ROLE_HOME)

    /** Fallback when the role dialog is unavailable. / Rol iletişim kutusu yoksa yedek yol. */
    fun homeSettingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    suspend fun versionName(): String = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.versionName.orEmpty()
        }.getOrDefault("")
    }

    private companion object {
        const val WEB_SEARCH_FALLBACK = "https://www.google.com/search?q="
    }
}
