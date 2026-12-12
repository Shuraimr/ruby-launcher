// Hands a verified APK file to the Android package installer via FileProvider, requesting install permission first if needed.
// Doğrulanmış APK dosyasını FileProvider üzerinden Android paket kurucusuna verir; gerekirse önce kurulum iznini ister.
package com.shurai.ruby.core.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed interface InstallResult {
    data object Started : InstallResult
    data object NeedsPermission : InstallResult
    data class Failed(val reason: UpdateError) : InstallResult
}

class UpdateInstaller(private val context: Context) {

    suspend fun canRequestPackageInstalls(): Boolean = withContext(Dispatchers.IO) {
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    suspend fun install(apkFile: File): InstallResult = withContext(Dispatchers.IO) {
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            return@withContext InstallResult.Failed(UpdateError.Storage)
        }

        if (!context.packageManager.canRequestPackageInstalls()) {
            val permissionIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            return@withContext try {
                context.startActivity(permissionIntent)
                InstallResult.NeedsPermission
            } catch (_: ActivityNotFoundException) {
                InstallResult.Failed(UpdateError.InstallerUnavailable)
            }
        }

        val authority = "${context.packageName}.updates"
        val contentUri = try {
            FileProvider.getUriForFile(context, authority, apkFile)
        } catch (_: IllegalArgumentException) {
            return@withContext InstallResult.Failed(UpdateError.Storage)
        } catch (_: NullPointerException) {
            // FileProvider throws NPE if the manifest provider declaration is missing.
            // Manifestte sağlayıcı tanımı eksikse FileProvider NPE fırlatır.
            return@withContext InstallResult.Failed(UpdateError.InstallerUnavailable)
        }

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(installIntent)
            InstallResult.Started
        } catch (_: ActivityNotFoundException) {
            InstallResult.Failed(UpdateError.InstallerUnavailable)
        }
    }

    private companion object {
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
