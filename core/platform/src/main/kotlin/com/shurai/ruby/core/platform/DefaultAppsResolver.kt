// Finds the user's default phone, messaging, browser and camera apps for the first-run dock.
// İlk kurulum dock'u için kullanıcının varsayılan telefon, mesaj, tarayıcı ve kamera uygulamalarını bulur.
package com.shurai.ruby.core.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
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
        ).mapNotNull(::resolvePackage).distinct()
    }

    /**
     * Ignores the system chooser ("android" package): it means there is no single default app.
     * Sistem seçiciyi ("android" paketi) yok sayar: tek bir varsayılan uygulama yok demektir.
     */
    private fun resolvePackage(intent: Intent): String? {
        val info = resolve(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: resolve(intent, 0) ?: return null
        val packageName = info.activityInfo?.packageName ?: return null
        return packageName.takeUnless { it == "android" }
    }

    private fun resolve(intent: Intent, flags: Int): ResolveInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= 33) {
            packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, flags)
        }
    }.getOrNull()
}
