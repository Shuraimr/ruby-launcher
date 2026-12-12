// Local platform helpers for drawer (voice search check, system app flag, shortcut icons).
// Why local: core:platform is frozen during this task and feature modules never import each other.
// Çekmeceye özgü yerel platform yardımcıları (sesli arama kontrolü, sistem bayrağı, kısayol simgeleri).
// Neden yerel: bu görevde core:platform değişmiyor ve özellik modülleri birbirini import etmez.
package com.shurai.ruby.feature.drawer.platform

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
import android.speech.RecognizerIntent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class DrawerSystemExtras(private val context: Context) {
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

    suspend fun launchVoiceSearch(intent: Intent) = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Unit
    }

    suspend fun isSystemApp(key: AppKey): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val la = launcherApps ?: return@runCatching false
            val um = userManager ?: return@runCatching false
            val user = um.getUserForSerialNumber(key.userSerial) ?: return@runCatching false
            val appInfo = la.getApplicationInfo(key.packageName, 0, user)
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        }.getOrDefault(false)
    }

    suspend fun loadShortcutIcons(key: AppKey, ids: List<String>): Map<String, ImageBitmap> =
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
                val result = HashMap<String, ImageBitmap>(ids.size)
                la.getShortcuts(query, user).orEmpty().forEach { info ->
                    val drawable = runCatching {
                        la.getShortcutIconDrawable(info, densityDpi)
                    }.getOrNull() ?: return@forEach
                    result[info.id] = drawable.toSquareBitmap(shortcutIconPx).asImageBitmap()
                }
                result
            }.getOrDefault(emptyMap())
        }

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
    }
}
