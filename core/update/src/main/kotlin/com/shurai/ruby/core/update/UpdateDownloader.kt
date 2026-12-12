// Downloads a release APK into cacheDir/updates/ with strict redirect allow-listing and streaming SHA-256 verification.
// Sürüm APK'sını sıkı yönlendirme beyaz listesi ve akış halinde SHA-256 doğrulamasıyla cacheDir/updates/ altına indirir.
package com.shurai.ruby.core.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

sealed interface DownloadState {
    data class Downloading(val bytes: Long, val total: Long) : DownloadState
    data object Verifying : DownloadState
    data class Ready(val file: File) : DownloadState
    data class Failed(val reason: UpdateError) : DownloadState
}

class UpdateDownloader(private val context: Context) {

    fun download(
        url: String,
        apkName: String,
        expectedSizeBytes: Long,
        expectedSha256: String,
    ): Flow<DownloadState> = flow {
        val normalizedExpectedSha = expectedSha256.trim().lowercase(Locale.ROOT)
        if (!SHA256_HEX_PATTERN.matches(normalizedExpectedSha)) {
            emit(DownloadState.Failed(UpdateError.MissingChecksum))
            return@flow
        }

        if (!isAllowedInitialUrl(url)) {
            emit(DownloadState.Failed(UpdateError.UntrustedUrl))
            return@flow
        }

        val updatesDir = File(context.cacheDir, UPDATES_DIR_NAME)
        clearOldUpdates(updatesDir)
        if (!updatesDir.exists() && !updatesDir.mkdirs()) {
            emit(DownloadState.Failed(UpdateError.Storage))
            return@flow
        }

        val safeName = sanitizeApkName(apkName)
        val partFile = File(updatesDir, "$safeName.part")
        val finalFile = File(updatesDir, safeName)

        // Disconnect the active socket on coroutine cancellation so blocking read() exits promptly.
        // Coroutine iptalinde etkin soketi kes ki bloke olan read() gecikmeden çıksın.
        val activeConnection = AtomicReference<HttpURLConnection?>(null)
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { activeConnection.getAndSet(null)?.disconnect() }
            }
        }

        var completed = false
        try {
            val connectionResult = openVerifiedConnection(url, activeConnection)
            val connection = when (connectionResult) {
                is ConnectionResult.Success -> connectionResult.connection
                is ConnectionResult.Failure -> {
                    emit(DownloadState.Failed(connectionResult.reason))
                    return@flow
                }
            }

            val contentLength = connection.contentLengthLong
            val totalBytes = when {
                contentLength > 0L -> contentLength
                expectedSizeBytes > 0L -> expectedSizeBytes
                else -> -1L
            }

            emit(DownloadState.Downloading(bytes = 0L, total = totalBytes))

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE)
            var downloaded = 0L
            var lastEmitBytes = 0L
            var lastEmitTimeMs = System.nanoTime() / 1_000_000L

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        try {
                            output.write(buffer, 0, read)
                        } catch (_: IOException) {
                            emit(DownloadState.Failed(UpdateError.Storage))
                            return@flow
                        }
                        digest.update(buffer, 0, read)
                        downloaded += read

                        val nowMs = System.nanoTime() / 1_000_000L
                        if (downloaded - lastEmitBytes >= PROGRESS_BYTE_STEP ||
                            nowMs - lastEmitTimeMs >= PROGRESS_TIME_STEP_MS
                        ) {
                            emit(DownloadState.Downloading(bytes = downloaded, total = totalBytes))
                            lastEmitBytes = downloaded
                            lastEmitTimeMs = nowMs
                        }
                    }
                    output.flush()
                }
            }

            currentCoroutineContext().ensureActive()
            emit(DownloadState.Downloading(bytes = downloaded, total = totalBytes))
            emit(DownloadState.Verifying)

            val actualSha256 = digest.digest().joinToString(separator = "") { byte ->
                "%02x".format(Locale.ROOT, byte)
            }
            val matches = MessageDigest.isEqual(
                actualSha256.toByteArray(Charsets.US_ASCII),
                normalizedExpectedSha.toByteArray(Charsets.US_ASCII),
            )
            if (!matches) {
                partFile.delete()
                emit(DownloadState.Failed(UpdateError.ChecksumMismatch))
                return@flow
            }

            if (finalFile.exists()) {
                finalFile.delete()
            }
            if (!partFile.renameTo(finalFile)) {
                partFile.delete()
                emit(DownloadState.Failed(UpdateError.Storage))
                return@flow
            }

            completed = true
            emit(DownloadState.Ready(finalFile))
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (_: IOException) {
            partFile.delete()
            emit(DownloadState.Failed(UpdateError.Network))
        } finally {
            cancelHandle?.dispose()
            runCatching { activeConnection.getAndSet(null)?.disconnect() }
            if (!completed) {
                partFile.delete()
            }
        }
    }.flowOn(Dispatchers.IO)

    private sealed interface ConnectionResult {
        data class Success(val connection: HttpURLConnection) : ConnectionResult
        data class Failure(val reason: UpdateError) : ConnectionResult
    }

    /**
     * Follows redirects manually up to [MAX_REDIRECTS] hops, verifying every destination host and scheme.
     * En çok [MAX_REDIRECTS] yönlendirmeyi elle izler ve her hedef ana makine ile şemayı doğrular.
     */
    private suspend fun openVerifiedConnection(
        initialUrl: String,
        activeConnection: AtomicReference<HttpURLConnection?>,
    ): ConnectionResult {
        var currentUri = parseSafeUri(initialUrl) ?: return ConnectionResult.Failure(UpdateError.UntrustedUrl)

        for (hop in 0..MAX_REDIRECTS) {
            currentCoroutineContext().ensureActive()

            val conn = (currentUri.toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", UpdateChecker.USER_AGENT)
            }
            activeConnection.set(conn)

            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> return ConnectionResult.Success(conn)

                HttpURLConnection.HTTP_MOVED_PERM,
                HttpURLConnection.HTTP_MOVED_TEMP,
                HttpURLConnection.HTTP_SEE_OTHER,
                HTTP_TEMPORARY_REDIRECT,
                HTTP_PERMANENT_REDIRECT,
                -> {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    activeConnection.compareAndSet(conn, null)

                    if (hop == MAX_REDIRECTS || location.isNullOrBlank()) {
                        return ConnectionResult.Failure(UpdateError.UntrustedUrl)
                    }

                    val nextUri = runCatching { currentUri.resolve(location.trim()) }.getOrNull()
                        ?: return ConnectionResult.Failure(UpdateError.UntrustedUrl)
                    if (!isAllowedRedirectUri(nextUri)) {
                        return ConnectionResult.Failure(UpdateError.UntrustedUrl)
                    }
                    currentUri = nextUri
                }

                HttpURLConnection.HTTP_FORBIDDEN, HTTP_TOO_MANY_REQUESTS -> {
                    conn.disconnect()
                    activeConnection.compareAndSet(conn, null)
                    return ConnectionResult.Failure(UpdateError.RateLimited)
                }

                else -> {
                    conn.disconnect()
                    activeConnection.compareAndSet(conn, null)
                    return ConnectionResult.Failure(UpdateError.Http(code))
                }
            }
        }

        return ConnectionResult.Failure(UpdateError.UntrustedUrl)
    }

    private fun clearOldUpdates(updatesDir: File) {
        if (!updatesDir.isDirectory) return
        updatesDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                file.delete()
            }
        }
    }

    companion object {
        private const val UPDATES_DIR_NAME = "updates"
        private const val ALLOWED_DOWNLOAD_PREFIX =
            "https://github.com/Shuraimr/ruby-launcher/releases/download/"
        private const val ALLOWED_GITHUB_PATH_PREFIX = "/Shuraimr/ruby-launcher/releases/download/"
        private val ALLOWED_CDN_HOSTS = setOf(
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
        )
        private const val MAX_REDIRECTS = 5
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val BUFFER_SIZE = 16 * 1024
        private const val PROGRESS_BYTE_STEP = 64 * 1024L
        private const val PROGRESS_TIME_STEP_MS = 100L
        private const val HTTP_TEMPORARY_REDIRECT = 307
        private const val HTTP_PERMANENT_REDIRECT = 308
        private const val HTTP_TOO_MANY_REQUESTS = 429

        private val SHA256_HEX_PATTERN = Regex("""^[0-9a-f]{64}$""")
        private val SAFE_FILENAME_CHARS = Regex("""[^A-Za-z0-9._-]""")

        internal fun isAllowedInitialUrl(url: String): Boolean {
            if (!url.startsWith(ALLOWED_DOWNLOAD_PREFIX)) return false
            val uri = parseSafeUri(url) ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            if (!uri.host.equals("github.com", ignoreCase = true)) return false
            if (uri.userInfo != null) return false
            val normalized = uri.normalize()
            val path = normalized.path ?: return false
            val rawPath = normalized.rawPath ?: return false
            return path.startsWith(ALLOWED_GITHUB_PATH_PREFIX) &&
                !path.contains("..") &&
                !rawPath.contains("..")
        }

        internal fun isAllowedRedirectUri(uri: URI): Boolean {
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            if (uri.userInfo != null) return false
            val host = uri.host?.lowercase(Locale.ROOT) ?: return false
            if (host in ALLOWED_CDN_HOSTS) return true
            if (host == "github.com") {
                val normalized = uri.normalize()
                val path = normalized.path ?: return false
                val rawPath = normalized.rawPath ?: return false
                return path.startsWith(ALLOWED_GITHUB_PATH_PREFIX) &&
                    !path.contains("..") &&
                    !rawPath.contains("..")
            }
            return false
        }

        private fun parseSafeUri(raw: String): URI? = runCatching { URI(raw.trim()) }.getOrNull()

        internal fun sanitizeApkName(rawName: String): String {
            val base = File(rawName).name.replace(SAFE_FILENAME_CHARS, "_")
            val cleaned = base.trimStart('.')
            return when {
                cleaned.isEmpty() -> "ruby-update.apk"
                cleaned.endsWith(".apk", ignoreCase = true) -> cleaned
                else -> "$cleaned.apk"
            }
        }
    }
}
