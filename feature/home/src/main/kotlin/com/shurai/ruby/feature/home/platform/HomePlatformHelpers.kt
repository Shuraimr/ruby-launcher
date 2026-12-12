// Local platform helpers for home-only system integrations (at-a-glance, voice search, shortcut icons, system flag).
// Why here: core:platform is frozen during this task; these should move into core:platform later.
// Ana ekrana özgü sistem yardımcıları (bir bakışta, sesli arama, kısayol simgeleri, sistem uygulaması bayrağı).
// Neden burada: bu görevde core:platform değiştirilmiyor; bunlar sonra core:platform'a taşınmalı.
package com.shurai.ruby.feature.home.platform

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.text.format.DateFormat
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Snapshot shown in the top-left at-a-glance area. / Sol üst bir bakışta alanında gösterilen özet. */
data class AtAGlanceInfo(
    val formattedDate: String = "",
    val nextAlarmText: String? = null,
)

/**
 * Observes date and next-alarm changes via system broadcasts rather than ticking every minute.
 * Why: zero idle work on the home screen (avoids waking up or redrawing every minute).
 *
 * Tarih ve sıradaki alarm değişimlerini dakikada bir değil sistem yayınlarıyla izler.
 * Neden: ana ekranda boşta sıfır iş (her dakika uyanma ya da yeniden çizim olmaz).
 */
class HomeAtAGlanceSource(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    val info: Flow<AtAGlanceInfo> = callbackFlow {
        trySend(readSnapshot())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(readSnapshot())
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun readSnapshot(): AtAGlanceInfo {
        val locale = Locale.getDefault()
        val rawDate = LocalDate.now().format(DateTimeFormatter.ofPattern(DATE_PATTERN, locale))
        val formattedDate = rawDate.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
        val triggerTime = runCatching { alarmManager?.nextAlarmClock?.triggerTime }.getOrNull()
        val alarmText = triggerTime?.let { millis ->
            DateFormat.getTimeFormat(context).format(Date(millis))
        }
        return AtAGlanceInfo(formattedDate = formattedDate, nextAlarmText = alarmText)
    }

    private companion object {
        const val DATE_PATTERN = "EEEE, d MMMM"
    }
}

/**
 * Home-specific platform lookups and intents, all kept off the main thread.
 * Ana ekrana özgü sistem sorguları ve intent'leri; hepsi ana iş parçacığı dışında çalışır.
 */
class HomeSystemExtras(private val context: Context) {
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
            val launch = Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
        }
        Unit
    }

    suspend fun openCalendar() = withContext(Dispatchers.IO) {
        val primary = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(primary)
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                val fallback = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
        Unit
    }

    suspend fun openAlarms() = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(
                Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }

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
