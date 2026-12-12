// App shortcuts for the long-press menu (only when RUBY is the default launcher, as Android requires).
// Uzun basma menüsü için uygulama kısayolları (Android'in istediği gibi yalnızca RUBY varsayılan launcher ise).
package com.shurai.ruby.core.platform

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.ShortcutQuery
import android.os.UserManager
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShortcutsSource(context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    /** Manifest + dynamic shortcuts of the activity, at most [MAX]. Empty without host permission. */
    suspend fun shortcutsFor(key: AppKey): List<AppShortcut> = withContext(Dispatchers.IO) {
        runCatching<List<AppShortcut>> {
            if (!launcherApps.hasShortcutHostPermission()) return@runCatching emptyList()
            val user = userManager.getUserForSerialNumber(key.userSerial) ?: return@runCatching emptyList()
            val query = ShortcutQuery()
                .setPackage(key.packageName)
                .setActivity(ComponentName(key.packageName, key.className))
                .setQueryFlags(ShortcutQuery.FLAG_MATCH_MANIFEST or ShortcutQuery.FLAG_MATCH_DYNAMIC)
            launcherApps.getShortcuts(query, user).orEmpty()
                .filter { it.isEnabled }
                .sortedWith(compareBy({ !it.isDeclaredInManifest }, { it.rank }))
                .take(MAX)
                .map { info ->
                    AppShortcut(
                        id = info.id,
                        packageName = key.packageName,
                        userSerial = key.userSerial,
                        label = (info.shortLabel ?: info.longLabel)?.toString().orEmpty(),
                    )
                }
        }.getOrDefault(emptyList())
    }

    suspend fun start(shortcut: AppShortcut): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val user = userManager.getUserForSerialNumber(shortcut.userSerial) ?: return@runCatching false
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
            true
        }.getOrDefault(false)
    }

    private companion object {
        const val MAX = 4
    }
}
