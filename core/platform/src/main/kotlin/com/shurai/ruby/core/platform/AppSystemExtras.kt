// App-level system lookups shared by home and drawer: voice search, calendar/alarms, system-app flag,
// shortcut icons and install times. Once lived as two copies inside feature modules (01b cleanup).
// Ana ekran ve çekmecenin ortak kullandığı uygulama düzeyi sistem sorguları: sesli arama, takvim/alarm,
// sistem uygulaması bayrağı, kısayol simgeleri ve kurulum zamanları. Eskiden özellik modüllerinde iki
// kopya hâlindeydi (01b temizliği).
package com.shurai.ruby.core.platform

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.ShortcutQuery
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserManager
import android.provider.AlarmClock
import android.speech.RecognizerIntent
import android.util.Log
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * All calls run on [Dispatchers.IO]. Shortcut icons come back as plain [Bitmap]s because this module has
 * no Compose; callers convert them with `asImageBitmap()`.
 *
 * Bütün çağrılar [Dispatchers.IO] üzerinde çalışır. Bu modülde Compose olmadığı için kısayol simgeleri düz
 * [Bitmap] olarak döner; çağıran taraf `asImageBitmap()` ile çevirir.
 */
class AppSystemExtras(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val densityDpi = context.resources.displayMetrics.densityDpi
    private val shortcutIconPx = (SHORTCUT_ICON_DP * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

    suspend fun resolveVoiceSearchIntent(): Intent? = withContext(Dispatchers.IO) {
        val candidates = listOf(
            Intent(RecognizerIntent.ACTION_WEB_SEARCH),
            Intent(Intent.ACTION_VOICE_COMMAND),
        )
        candidates.firstOrNull { candidate ->
            runCatching { resolveActivity(candidate) != null }.getOrDefault(false)
        }
    }

    // Each opener returns whether an activity actually started; a failure is logged instead of silently
    // swallowed (01b cleanup), so "nothing happened" on a phone can be traced in logcat.
    // Her açıcı bir etkinliğin gerçekten başlayıp başlamadığını döner; hata sessizce yutulmak yerine
    // günlüğe yazılır (01b temizliği), böylece telefonda "hiçbir şey olmadı" logcat'te izlenebilir.
    suspend fun launchVoiceSearch(intent: Intent): Boolean = withContext(Dispatchers.IO) {
        startSafely(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), "voice search")
    }

    suspend fun openCalendar(): Boolean = withContext(Dispatchers.IO) {
        val primary = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(primary, "calendar") || startSafely(fallback, "calendar fallback")
    }

    suspend fun openAlarms(): Boolean = withContext(Dispatchers.IO) {
        startSafely(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), "alarms")
    }

    private fun startSafely(intent: Intent, what: String): Boolean =
        runCatching { context.startActivity(intent) }
            .onFailure { Log.w(TAG, "Could not open $what", it) }
            .isSuccess

    /** True when the package carries FLAG_SYSTEM, so uninstall is replaced by Disable → App info. */
    suspend fun isSystemApp(key: AppKey): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val la = launcherApps ?: return@runCatching false
            val um = userManager ?: return@runCatching false
            val user = um.getUserForSerialNumber(key.userSerial) ?: return@runCatching false
            val appInfo = la.getApplicationInfo(key.packageName, 0, user)
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        }.getOrDefault(false)
    }

    /** Loads 32 dp icons for the shortcuts currently shown in the long-press menu. */
    suspend fun loadShortcutIcons(key: AppKey, ids: List<String>): Map<String, Bitmap> =
        withContext(Dispatchers.IO) {
            if (ids.isEmpty()) return@withContext emptyMap()
            runCatching {
                val la = launcherApps ?: return@runCatching emptyMap()
                val um = userManager ?: return@runCatching emptyMap()
                if (!la.hasShortcutHostPermission()) return@runCatching emptyMap()
                val user = um.getUserForSerialNumber(key.userSerial) ?: return@runCatching emptyMap()
                val query = ShortcutQuery()
                    .setPackage(key.packageName)
                    .setShortcutIds(ids)
                    .setQueryFlags(ShortcutQuery.FLAG_MATCH_MANIFEST or ShortcutQuery.FLAG_MATCH_DYNAMIC)
                val result = HashMap<String, Bitmap>(ids.size)
                la.getShortcuts(query, user).orEmpty().forEach { info ->
                    val drawable = runCatching {
                        la.getShortcutIconDrawable(info, densityDpi)
                    }.getOrNull() ?: return@forEach
                    result[info.id] = drawable.toSquareBitmap(shortcutIconPx)
                }
                result
            }.getOrDefault(emptyMap())
        }

    /** First install time per app id; used by the drawer's "newest first" sort. */
    suspend fun loadInstallTimes(keys: List<AppKey>): Map<String, Long> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext emptyMap()
        val pm = context.packageManager
        val la = launcherApps
        val um = userManager
        val byPackage = HashMap<String, Long>(keys.size)
        val result = HashMap<String, Long>(keys.size)

        for (key in keys) {
            val cached = byPackage[key.packageName]
            if (cached != null) {
                result[key.id] = cached
                continue
            }
            val pmTime = runCatching {
                if (Build.VERSION.SDK_INT >= 33) {
                    pm.getPackageInfo(key.packageName, PackageManager.PackageInfoFlags.of(0)).firstInstallTime
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(key.packageName, 0).firstInstallTime
                }
            }.getOrNull()

            val installTime = if (pmTime != null && pmTime > 0L) {
                pmTime
            } else if (la != null && um != null) {
                // Work-profile-only apps are not visible to the personal PackageManager; fall back to LauncherApps.
                // Yalnız iş profilindeki uygulamalar kişisel PackageManager'da görünmez; LauncherApps'e düş.
                runCatching {
                    val user = um.getUserForSerialNumber(key.userSerial) ?: return@runCatching null
                    la.getActivityList(key.packageName, user).firstOrNull()?.firstInstallTime
                }.getOrNull()
            } else {
                null
            }

            if (installTime != null && installTime > 0L) {
                byPackage[key.packageName] = installTime
                result[key.id] = installTime
            }
        }
        result
    }

    private fun resolveActivity(intent: Intent) =
        if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, 0)
        }

    private fun Drawable.toSquareBitmap(sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
        return bitmap
    }

    private companion object {
        const val SHORTCUT_ICON_DP = 32f
        const val TAG = "RubyExtras"
    }
}
