// Finds the user's default phone, messaging, browser and camera apps for the first-run dock.
// İlk kurulum dock'u için kullanıcının varsayılan telefon, mesaj, tarayıcı ve kamera uygulamalarını bulur.
package com.shurai.ruby.core.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.content.pm.ApplicationInfo
import android.provider.AlarmClock
import android.provider.Settings
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DefaultAppsResolver(context: Context) {
    private val packageManager = context.packageManager

    /** Package names in dock order; missing ones are skipped. / Dock sırasıyla paket adları; bulunamayan atlanır. */
    suspend fun dockPackages(): List<String> = withContext(Dispatchers.IO) {
        listOf(
            Intent(Intent.ACTION_DIAL),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
        ).mapNotNull(::resolvePackage).distinct()
    }

    /**
     * Everyday apps for the first home page, in the design's order (calendar, clock, gallery, maps /
     * mail, music, contacts, settings). Missing ones are skipped.
     *
     * İlk ana ekran sayfası için gündelik uygulamalar, tasarımdaki sırayla (takvim, saat, galeri, harita /
     * posta, müzik, kişiler, ayarlar). Bulunamayan atlanır.
     */
    suspend fun homePackages(): List<String> = withContext(Dispatchers.IO) {
        listOf(
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS),
            Intent(Settings.ACTION_SETTINGS),
        ).mapNotNull(::resolvePackage).distinct()
    }

    /**
     * When there is no single default (the system chooser, "android", answers), takes the first
     * preinstalled handler instead of skipping: phones with two messaging apps (Xiaomi) otherwise
     * ended up with a half-empty dock.
     *
     * Tek bir varsayılan yoksa (sistem seçici "android" yanıtlıyorsa) atlamak yerine ilk hazır yüklü
     * uygulamayı alır: iki mesaj uygulamalı telefonlarda (Xiaomi) dock yarı boş kalıyordu.
     */
    private fun resolvePackage(intent: Intent): String? {
        val info = resolve(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: resolve(intent, 0)
        val packageName = info?.activityInfo?.packageName
        if (packageName != null && packageName != "android") return packageName
        val handlers = query(intent).mapNotNull { it.activityInfo }.filter { it.packageName != "android" }
        return (handlers.firstOrNull { (it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 } ?: handlers.firstOrNull())
            ?.packageName
    }

    private fun query(intent: Intent): List<ResolveInfo> = runCatching {
        if (Build.VERSION.SDK_INT >= 33) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }.getOrDefault(emptyList())

    private fun resolve(intent: Intent, flags: Int): ResolveInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= 33) {
            packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, flags)
        }
    }.getOrNull()
}
