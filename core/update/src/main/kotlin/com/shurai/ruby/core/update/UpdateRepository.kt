// Coordinates release checks (30-minute throttle), verified APK downloads, cancellation and installer handoff.
// Sürüm denetimini (30 dakika aralıklı), doğrulanmış APK indirmeyi, iptali ve kurucu teslimini birleştirir.
package com.shurai.ruby.core.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateUiModel {
    data object Idle : UpdateUiModel

    data object Checking : UpdateUiModel

    data object UpToDate : UpdateUiModel

    data class Available(
        val version: Version,
        val notes: String,
        val apkUrl: String,
        val apkName: String,
        val sizeBytes: Long,
        val sha256: String,
    ) : UpdateUiModel

    data class Downloading(
        val available: Available,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressPercent: Int?,
        val verifying: Boolean = false,
    ) : UpdateUiModel

    data class Ready(
        val available: Available,
        val file: File,
        val needsInstallPermission: Boolean = false,
    ) : UpdateUiModel

    data class Error(
        val reason: UpdateError,
        val previousAvailable: Available? = null,
    ) : UpdateUiModel
}

class UpdateRepository(
    private val checker: UpdateChecker,
    private val downloader: UpdateDownloader,
    private val installer: UpdateInstaller,
    private val preferences: UpdatePreferences,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val nowMs: () -> Long = System::currentTimeMillis,
    private val isNetworkAllowed: suspend () -> Boolean = { true },
) {

    private val _state = MutableStateFlow<UpdateUiModel>(UpdateUiModel.Idle)
    val state: StateFlow<UpdateUiModel> = _state.asStateFlow()

    val includePrerelease: Flow<Boolean> = preferences.includePrerelease

    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    @Volatile
    private var networkGate: suspend () -> Boolean = isNetworkAllowed

    /** Installs the H5 Privacy network gate at app startup. / Uygulama açılışında H5 Gizlilik ağ kilidini bağlar. */
    fun setNetworkGate(gate: suspend () -> Boolean) {
        networkGate = gate
    }

    /**
     * Checks GitHub Releases for a newer build.
     * When [force] is false, skips the network call if less than 30 minutes have passed since the last check.
     *
     * Yeni sürüm için GitHub Releases'ı denetler.
     * [force] false iken son denetimden 30 dakika geçmediyse ağa çıkmaz.
     */
    fun check(force: Boolean = false) {
        val current = _state.value
        if (current is UpdateUiModel.Downloading) return
        if (!force && current is UpdateUiModel.Ready) return
        if (!force && checkJob?.isActive == true) return
        if (force) {
            checkJob?.cancel()
        }

        checkJob = scope.launch {
            if (!networkGate()) {
                _state.value = UpdateUiModel.Idle
                return@launch
            }
            if (!force) {
                val lastCheck = preferences.getLastCheckEpochMs()
                val elapsed = nowMs() - lastCheck
                if (lastCheck > 0L && elapsed in 0L until CHECK_INTERVAL_MS) {
                    return@launch
                }
            }

            _state.value = UpdateUiModel.Checking
            val includePre = preferences.isIncludePrerelease()
            when (val result = checker.check(includePrerelease = includePre)) {
                UpdateCheckResult.UpToDate -> {
                    preferences.setLastCheckEpochMs(nowMs())
                    _state.value = UpdateUiModel.UpToDate
                }

                is UpdateCheckResult.Available -> {
                    preferences.setLastCheckEpochMs(nowMs())
                    _state.value = UpdateUiModel.Available(
                        version = result.version,
                        notes = result.notes,
                        apkUrl = result.apkUrl,
                        apkName = result.apkName,
                        sizeBytes = result.sizeBytes,
                        sha256 = result.sha256,
                    )
                }

                is UpdateCheckResult.Error -> {
                    // Do not stamp lastCheckEpochMs on error so the next visit can retry automatically.
                    // Hatada lastCheckEpochMs güncellenmez ki sonraki açılışta otomatik tekrar denenebilsin.
                    _state.value = UpdateUiModel.Error(reason = result.reason)
                }
            }
        }
    }

    fun download() {
        val available = when (val current = _state.value) {
            is UpdateUiModel.Available -> current
            is UpdateUiModel.Error -> current.previousAvailable ?: return
            else -> return
        }

        downloadJob?.cancel()
        _state.value = UpdateUiModel.Downloading(
            available = available,
            bytesDownloaded = 0L,
            totalBytes = available.sizeBytes,
            progressPercent = if (available.sizeBytes > 0L) 0 else null,
            verifying = false,
        )

        downloadJob = scope.launch {
            try {
                downloader.download(
                    url = available.apkUrl,
                    apkName = available.apkName,
                    expectedSizeBytes = available.sizeBytes,
                    expectedSha256 = available.sha256,
                ).collect { dl ->
                    _state.value = when (dl) {
                        is DownloadState.Downloading -> {
                            val percent = if (dl.total > 0L) {
                                ((dl.bytes * 100L) / dl.total).toInt().coerceIn(0, 100)
                            } else {
                                null
                            }
                            UpdateUiModel.Downloading(
                                available = available,
                                bytesDownloaded = dl.bytes,
                                totalBytes = dl.total,
                                progressPercent = percent,
                                verifying = false,
                            )
                        }

                        DownloadState.Verifying -> UpdateUiModel.Downloading(
                            available = available,
                            bytesDownloaded = available.sizeBytes,
                            totalBytes = available.sizeBytes,
                            progressPercent = 100,
                            verifying = true,
                        )

                        is DownloadState.Ready -> UpdateUiModel.Ready(
                            available = available,
                            file = dl.file,
                            needsInstallPermission = false,
                        )

                        is DownloadState.Failed -> UpdateUiModel.Error(
                            reason = dl.reason,
                            previousAvailable = available,
                        )
                    }
                }
            } catch (e: CancellationException) {
                if (_state.value is UpdateUiModel.Downloading) {
                    _state.value = available
                }
                throw e
            }
        }
    }

    fun cancel() {
        val current = _state.value
        downloadJob?.cancel()
        downloadJob = null
        if (current is UpdateUiModel.Downloading) {
            _state.value = current.available
        }
    }

    fun install() {
        val ready = _state.value as? UpdateUiModel.Ready ?: return
        scope.launch {
            when (val result = installer.install(ready.file)) {
                InstallResult.Started -> {
                    if (ready.needsInstallPermission) {
                        _state.value = ready.copy(needsInstallPermission = false)
                    }
                }

                InstallResult.NeedsPermission -> {
                    _state.value = ready.copy(needsInstallPermission = true)
                }

                is InstallResult.Failed -> {
                    _state.value = UpdateUiModel.Error(
                        reason = result.reason,
                        previousAvailable = ready.available,
                    )
                }
            }
        }
    }

    suspend fun setIncludePrerelease(enabled: Boolean) {
        preferences.setIncludePrerelease(enabled)
        if (_state.value !is UpdateUiModel.Downloading) {
            check(force = true)
        }
    }

    private companion object {
        const val CHECK_INTERVAL_MS = 30L * 60L * 1000L
    }
}
