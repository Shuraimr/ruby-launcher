// App list from LauncherApps for every user profile, kept live by LauncherApps callbacks.
// Her kullanıcı profili için LauncherApps'ten uygulama listesi; LauncherApps geri çağrılarıyla canlı tutulur.
package com.shurai.ruby.core.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

/**
 * @param availableUsers serials of profiles that are unlocked and not paused. Only for these is a
 *   missing app really "uninstalled"; a paused work profile simply returns no apps.
 * @param mainUserSerial serial of the user RUBY runs as.
 *
 * @param availableUsers kilidi açık ve duraklatılmamış profillerin serileri. Yalnızca bunlarda eksik
 *   uygulama gerçekten "kaldırılmış"tır; duraklatılmış iş profili sadece boş liste döner.
 * @param mainUserSerial RUBY'nin çalıştığı kullanıcının serisi.
 */
data class AppsSnapshot(
    val apps: List<AppEntry>,
    val availableUsers: Set<Long>,
    val mainUserSerial: Long,
)

class AppsSource(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Emits once at start and after every package/profile change. Registration happens on IO
     * (flowOn below), so no LauncherApps call touches the main thread.
     *
     * Başta bir kez ve her paket/profil değişiminde yayar. Kayıt IO'da olur (aşağıdaki flowOn),
     * böylece hiçbir LauncherApps çağrısı ana iş parçacığına dokunmaz.
     */
    private val changes: Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))

        val profileReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply { PROFILE_ACTIONS.forEach { action -> addAction(action) } }
        ContextCompat.registerReceiver(context, profileReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        trySend(Unit)
        awaitClose {
            launcherApps.unregisterCallback(callback)
            context.unregisterReceiver(profileReceiver)
        }
    }

    /** Latest app snapshot; replayed to new collectors. / Son uygulama anlık görüntüsü; yeni dinleyicilere tekrar verilir. */
    val snapshots: SharedFlow<AppsSnapshot> = changes
        .conflate()
        .map { load() }
        .flowOn(Dispatchers.IO)
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    private fun load(): AppsSnapshot {
        val self = context.packageName
        val me = Process.myUserHandle()
        val apps = ArrayList<AppEntry>()
        val available = HashSet<Long>()
        for (user in userManager.userProfiles) {
            val serial = userManager.getSerialNumberForUser(user)
            val activities = runCatching { launcherApps.getActivityList(null, user) }.getOrNull() ?: continue
            if (userManager.isUserUnlocked(user) && !userManager.isQuietModeEnabled(user)) {
                available += serial
            }
            val work = isWorkProfile(user, me)
            for (info in activities) {
                val component = info.componentName
                // Hide RUBY itself: a launcher that lists itself is confusing. / RUBY kendini listelemez.
                if (component.packageName == self) continue
                apps += AppEntry(
                    key = AppKey(component.packageName, component.className, serial),
                    label = info.label?.toString().orEmpty(),
                    isWork = work,
                    category = classifyAppCategory(
                        packageName = component.packageName,
                        systemCategory = info.applicationInfo.category,
                    ),
                )
            }
        }
        return AppsSnapshot(apps, available, userManager.getSerialNumberForUser(me))
    }

    /**
     * API 35+: ask LauncherApps for the profile type. Older (or if that fails): any profile that is not
     * the current user counts as work.
     *
     * API 35+: profil tipini LauncherApps'e sor. Daha eski (ya da başarısızsa): mevcut kullanıcı olmayan
     * her profil iş sayılır.
     */
    private fun isWorkProfile(user: UserHandle, me: UserHandle): Boolean {
        if (user == me) return false
        if (Build.VERSION.SDK_INT >= 35) {
            val type = runCatching { launcherApps.getLauncherUserInfo(user)?.userType }.getOrNull()
            if (type != null) return type == USER_TYPE_PROFILE_MANAGED
        }
        return true
    }

    private companion object {
        // Same value as UserManager.USER_TYPE_PROFILE_MANAGED; literal to avoid SDK constant visibility issues.
        // UserManager.USER_TYPE_PROFILE_MANAGED ile aynı; SDK sabitinin görünürlük sorununa karşı düz metin.
        const val USER_TYPE_PROFILE_MANAGED = "android.os.usertype.profile.MANAGED"

        val PROFILE_ACTIONS = listOf(
            Intent.ACTION_MANAGED_PROFILE_ADDED,
            Intent.ACTION_MANAGED_PROFILE_REMOVED,
            Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNLOCKED,
        )
    }
}
