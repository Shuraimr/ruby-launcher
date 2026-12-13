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

    /** Opens a MediaStore file with ACTION_VIEW + MIME + read URI permission grant. / Bir MediaStore dosyasını uygun MIME ve okuma izniyle açar. */
    suspend fun openFile(contentUri: String, mimeType: String): Boolean = startActivityOnIo(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(contentUri), mimeType.ifBlank { "*/*" })
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
    )

    /** Shares a MediaStore file via the system chooser with read URI permission grant. / Bir MediaStore dosyasını sistem paylaşım sayfasıyla paylaşır. */
    suspend fun shareFile(contentUri: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(contentUri)
            val send = Intent(Intent.ACTION_SEND)
                .setType(mimeType.ifBlank { "*/*" })
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val chooser = Intent.createChooser(send, null)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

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
