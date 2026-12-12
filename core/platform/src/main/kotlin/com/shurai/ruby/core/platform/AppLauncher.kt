// Starts apps, opens their info page and asks the system to uninstall them.
// Uygulamaları başlatır, bilgi sayfasını açar ve sistemden kaldırmasını ister.
package com.shurai.ruby.core.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.UserManager
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * All calls run on IO: LauncherApps is a binder service and the project rule is no LauncherApps
 * calls on the main thread. Failures (app just removed, disabled…) are swallowed and reported as false.
 *
 * Tüm çağrılar IO'da: LauncherApps bir binder servisi ve proje kuralı ana iş parçacığında LauncherApps
 * çağrısı yasak. Hatalar (uygulama az önce silindi, devre dışı…) yutulur, false döner.
 */
class AppLauncher(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    suspend fun launch(key: AppKey, sourceBounds: Rect? = null): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val user = userManager.getUserForSerialNumber(key.userSerial) ?: return@runCatching false
            launcherApps.startMainActivity(key.component(), user, sourceBounds, null)
            true
        }.getOrDefault(false)
    }

    suspend fun openAppInfo(key: AppKey): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val user = userManager.getUserForSerialNumber(key.userSerial) ?: return@runCatching false
            launcherApps.startAppDetailsActivity(key.component(), user, null, null)
            true
        }.getOrDefault(false)
    }

    /** Needs REQUEST_DELETE_PACKAGES (manifest). / REQUEST_DELETE_PACKAGES ister (manifest). */
    suspend fun uninstall(key: AppKey): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val user = userManager.getUserForSerialNumber(key.userSerial) ?: return@runCatching false
            val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", key.packageName, null))
                .putExtra(Intent.EXTRA_USER, user)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun AppKey.component() = ComponentName(packageName, className)
}
