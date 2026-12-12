// Queries GitHub Releases for a newer signed APK and requires a verifiable SHA-256 digest.
// Daha yeni imzalı APK için GitHub Releases'ı sorgular ve doğrulanabilir bir SHA-256 özeti şart koşar.
package com.shurai.ruby.core.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.Locale

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult

    data class Available(
        val version: Version,
        val notes: String,
        val apkUrl: String,
        val apkName: String,
        val sizeBytes: Long,
        val sha256: String,
    ) : UpdateCheckResult

    data class Error(val reason: UpdateError) : UpdateCheckResult
}

class UpdateChecker(private val context: Context) {

    suspend fun check(includePrerelease: Boolean): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = currentVersionName().let(Version::parse)
            ?: return@withContext UpdateCheckResult.Error(UpdateError.VersionUnknown)

        var connection: HttpURLConnection? = null
        try {
            val url = URI.create(RELEASES_URL).toURL()
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                // No personal or device-identifying data in headers. / Başlıklarda kişisel veya cihaz tanımlayıcı bilgi yok.
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }

            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseReleasesJson(body, currentVersion, includePrerelease)
                }

                HttpURLConnection.HTTP_FORBIDDEN, HTTP_TOO_MANY_REQUESTS -> {
                    UpdateCheckResult.Error(UpdateError.RateLimited)
                }

                else -> UpdateCheckResult.Error(UpdateError.Http(code))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            UpdateCheckResult.Error(UpdateError.Network)
        } catch (_: JSONException) {
            UpdateCheckResult.Error(UpdateError.InvalidResponse)
        } finally {
            connection?.disconnect()
        }
    }

    private fun currentVersionName(): String = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName.orEmpty()
    }.getOrDefault("")

    private data class Candidate(
        val version: Version,
        val notes: String,
        val apkUrl: String,
        val apkName: String,
        val sizeBytes: Long,
        val assetDigest: String?,
    )

    internal fun parseReleasesJson(
        json: String,
        currentVersion: Version,
        includePrerelease: Boolean,
    ): UpdateCheckResult {
        val array = JSONArray(json)
        var newest: Candidate? = null

        for (i in 0 until array.length()) {
            val release = array.optJSONObject(i) ?: continue
            if (release.optBoolean("draft", false)) continue

            val tagName = release.optNonNullString("tag_name") ?: continue
            val version = Version.parse(tagName) ?: continue

            val isPre = release.optBoolean("prerelease", false) || version.isPrerelease
            if (!includePrerelease && isPre) continue
            if (version <= currentVersion) continue

            val assets = release.optJSONArray("assets") ?: continue
            val apkAsset = findFirstApkAsset(assets) ?: continue

            val apkName = apkAsset.optNonNullString("name") ?: continue
            val apkUrl = apkAsset.optNonNullString("browser_download_url") ?: continue
            val sizeBytes = apkAsset.optLong("size", 0L).coerceAtLeast(0L)
            val assetDigest = apkAsset.optNonNullString("digest")
            val notes = release.optNonNullString("body").orEmpty().trim()

            if (newest == null || version > newest.version) {
                newest = Candidate(
                    version = version,
                    notes = notes,
                    apkUrl = apkUrl,
                    apkName = apkName,
                    sizeBytes = sizeBytes,
                    assetDigest = assetDigest,
                )
            }
        }

        val selected = newest ?: return UpdateCheckResult.UpToDate

        if (!UpdateDownloader.isAllowedInitialUrl(selected.apkUrl)) {
            return UpdateCheckResult.Error(UpdateError.UntrustedUrl)
        }

        // Refuse updates without a SHA-256 checksum: downloading unverified APKs is unsafe.
        // SHA-256 özeti olmayan güncellemeleri reddet: doğrulanmamış APK indirmek güvenli değil.
        val sha256 = extractSha256(
            assetDigest = selected.assetDigest,
            releaseNotes = selected.notes,
            apkName = selected.apkName,
        ) ?: return UpdateCheckResult.Error(UpdateError.MissingChecksum)

        return UpdateCheckResult.Available(
            version = selected.version,
            notes = selected.notes,
            apkUrl = selected.apkUrl,
            apkName = selected.apkName,
            sizeBytes = selected.sizeBytes,
            sha256 = sha256,
        )
    }

    private fun findFirstApkAsset(assets: JSONArray): JSONObject? {
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optNonNullString("name") ?: continue
            if (name.endsWith(".apk", ignoreCase = true)) {
                return asset
            }
        }
        return null
    }

    private fun JSONObject.optNonNullString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    companion object {
        internal const val RELEASES_URL =
            "https://api.github.com/repos/Shuraimr/ruby-launcher/releases?per_page=15"
        internal const val USER_AGENT = "RUBY-launcher"
        private const val TIMEOUT_MS = 15_000
        private const val HTTP_TOO_MANY_REQUESTS = 429

        private val DIGEST_SHA256_PATTERN = Regex("""^sha256:([0-9a-fA-F]{64})$""", RegexOption.IGNORE_CASE)
        private val HEX_SHA256_PATTERN = Regex("""(?<![0-9a-fA-F])([0-9a-fA-F]{64})(?![0-9a-fA-F])""")

        /**
         * Extracts SHA-256 first from the GitHub asset `digest` field (`sha256:<hex>`), falling back to a 64-hex
         * digest on any release-notes line that mentions [apkName].
         *
         * Önce GitHub varlığının `digest` alanından (`sha256:<hex>`), yoksa sürüm notlarında [apkName] geçen
         * bir satırdaki 64 haneli hex değerden SHA-256 çıkarır.
         */
        internal fun extractSha256(
            assetDigest: String?,
            releaseNotes: String,
            apkName: String,
        ): String? {
            if (!assetDigest.isNullOrBlank()) {
                val match = DIGEST_SHA256_PATTERN.matchEntire(assetDigest.trim())
                if (match != null) {
                    return match.groupValues[1].lowercase(Locale.ROOT)
                }
            }

            if (releaseNotes.isBlank() || apkName.isBlank()) return null

            for (line in releaseNotes.lineSequence()) {
                if (line.contains(apkName, ignoreCase = false)) {
                    val match = HEX_SHA256_PATTERN.find(line)
                    if (match != null) {
                        return match.groupValues[1].lowercase(Locale.ROOT)
                    }
                }
            }
            for (line in releaseNotes.lineSequence()) {
                if (line.contains(apkName, ignoreCase = true)) {
                    val match = HEX_SHA256_PATTERN.find(line)
                    if (match != null) {
                        return match.groupValues[1].lowercase(Locale.ROOT)
                    }
                }
            }
            return null
        }
    }
}
