// Platform intent launchers and clipboard helper for search results; all activity starts run on IO.
// Arama sonuçları için platform intent başlatıcıları ve pano yardımcısı; tüm etkinlik başlatmaları IO'da çalışır.
package com.shurai.ruby.feature.search.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SearchActions(private val context: Context) {

    suspend fun openWebUrl(url: String): Boolean = startActivityOnIo(
        Intent(Intent.ACTION_VIEW, Uri.parse(url)),
    )

    suspend fun openPlayStore(query: String): Boolean = startActivityOnIo(
        Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=${Uri.encode(query)}")),
    )

    suspend fun openSettings(action: String): Boolean = startActivityOnIo(
        Intent(action),
    )

    suspend fun openContact(lookupUri: String): Boolean = startActivityOnIo(
        Intent(Intent.ACTION_VIEW, Uri.parse(lookupUri)),
    )

    /** Opens the dialer pre-filled with [phoneNumber]; does not require CALL_PHONE permission. */
    suspend fun dialPhone(phoneNumber: String): Boolean = startActivityOnIo(
        Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phoneNumber, null)),
    )

    suspend fun sendSms(phoneNumber: String): Boolean = startActivityOnIo(
        Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", phoneNumber, null)),
    )

    suspend fun openOwnAppSettings(): Boolean = startActivityOnIo(
        Intent(
            AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ),
    )

    suspend fun copyToClipboard(label: String, text: String): Boolean = withContext(Dispatchers.Main.immediate) {
        runCatching {
            val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }

    private suspend fun startActivityOnIo(intent: Intent): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
