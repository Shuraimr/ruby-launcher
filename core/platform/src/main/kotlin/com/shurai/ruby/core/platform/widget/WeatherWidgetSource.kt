// Open-Meteo weather widget source using LocationManager (ACCESS_COARSE_LOCATION only),
// Geocoder for optional city name, HttpURLConnection via WeatherFetcher, filesDir JSON cache,
// 30-minute refresh throttle only while visible, and strict H5 network-off enforcement.
//
// Yalnızca LocationManager (ACCESS_COARSE_LOCATION), isteğe bağlı şehir adı için Geocoder,
// WeatherFetcher üzerinden HttpURLConnection, filesDir JSON önbelleği, yalnız görünürken 30 dk
// yenileme sınırı ve H5 internet-kapalı kuralıyla Open-Meteo hava durumu kaynağı.
package com.shurai.ruby.core.platform.widget

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.shurai.ruby.core.model.WeatherCoordinatePrivacy
import com.shurai.ruby.core.model.WeatherData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

data class WeatherSnapshot(
    val networkEnabled: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val data: WeatherData? = null,
    /** True when the last fetch failed and [data] comes from the cached copy. / Son yenileme başarısız olup önbellek gösteriliyorsa true. */
    val isStale: Boolean = false,
    val isLoading: Boolean = false,
)

class WeatherWidgetSource(
    private val context: Context,
    private val fetcher: WeatherFetcher = WeatherFetcher(),
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val networkEnabledFlow = MutableStateFlow(false)
    private val refreshTriggers = MutableSharedFlow<Boolean>(extraBufferCapacity = 2)

    private val cacheFile: File
        get() = File(File(context.filesDir, CACHE_DIR), CACHE_FILE_NAME)

    val state: StateFlow<WeatherSnapshot> = callbackFlow {
        var cached: WeatherData? = readCache()
        var lastAttemptMs = 0L

        suspend fun load(force: Boolean) {
            val netEnabled = networkEnabledFlow.value
            val hasPerm = hasLocationPermission()
            if (!netEnabled) {
                // H5: never touch LocationManager or network when disabled.
                // H5: kapalıyken konuma veya ağa hiç dokunulmaz.
                trySend(
                    WeatherSnapshot(
                        networkEnabled = false,
                        hasLocationPermission = hasPerm,
                        data = null,
                        isStale = false,
                        isLoading = false,
                    ),
                )
                return
            }
            if (!hasPerm) {
                trySend(
                    WeatherSnapshot(
                        networkEnabled = true,
                        hasLocationPermission = false,
                        data = cached,
                        isStale = false,
                        isLoading = false,
                    ),
                )
                return
            }

            val now = nowMs()
            val cacheFresh = cached != null && (now - cached!!.fetchedAtEpochMs) in 0L until REFRESH_INTERVAL_MS
            val recentAttempt = !force && lastAttemptMs > 0L && (now - lastAttemptMs) in 0L until REFRESH_INTERVAL_MS
            if (!force && (cacheFresh || recentAttempt)) {
                trySend(
                    WeatherSnapshot(
                        networkEnabled = true,
                        hasLocationPermission = true,
                        data = cached,
                        isStale = cached != null && !cacheFresh,
                        isLoading = false,
                    ),
                )
                return
            }

            lastAttemptMs = now
            trySend(
                WeatherSnapshot(
                    networkEnabled = true,
                    hasLocationPermission = true,
                    data = cached,
                    isStale = false,
                    isLoading = cached == null,
                ),
            )

            val location = obtainCoarseLocation()
            if (location == null) {
                trySend(
                    WeatherSnapshot(
                        networkEnabled = true,
                        hasLocationPermission = true,
                        data = cached,
                        isStale = cached != null,
                        isLoading = false,
                    ),
                )
                return
            }

            val roundedLat = WeatherCoordinatePrivacy.roundToCoarse(location.latitude)
            val roundedLon = WeatherCoordinatePrivacy.roundToCoarse(location.longitude)
            val city = resolveCityName(roundedLat, roundedLon)
            val fresh = fetcher.fetch(
                networkEnabled = networkEnabledFlow.value,
                latitude = roundedLat,
                longitude = roundedLon,
                cityName = city,
            )
            if (fresh != null) {
                cached = fresh
                writeCache(fresh)
                trySend(
                    WeatherSnapshot(
                        networkEnabled = true,
                        hasLocationPermission = true,
                        data = fresh,
                        isStale = false,
                        isLoading = false,
                    ),
                )
            } else {
                trySend(
                    WeatherSnapshot(
                        networkEnabled = true,
                        hasLocationPermission = true,
                        data = cached,
                        isStale = true,
                        isLoading = false,
                    ),
                )
            }
        }

        val netJob = launch {
            networkEnabledFlow.collect {
                load(force = false)
            }
        }
        val triggerJob = launch {
            refreshTriggers.collect { force ->
                load(force = force)
            }
        }
        // Periodic refresh at most once every 30 minutes ONLY while a Weather/Glance widget is subscribed.
        // Yalnızca Hava/Bir bakışta widget'ı görünürken en çok 30 dakikada bir yeniler.
        val tickerJob = launch {
            while (true) {
                delay(REFRESH_INTERVAL_MS)
                load(force = false)
            }
        }

        awaitClose {
            netJob.cancel()
            triggerJob.cancel()
            tickerJob.cancel()
        }
    }.flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), WeatherSnapshot())

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    /** Syncs the H5 Privacy toggle from Settings. / H5 Gizlilik anahtarını Ayarlar'dan eşitler. */
    fun setNetworkEnabled(enabled: Boolean) {
        networkEnabledFlow.value = enabled
    }

    fun refresh(force: Boolean = false) {
        refreshTriggers.tryEmit(force)
    }

    @SuppressLint("MissingPermission")
    private suspend fun obtainCoarseLocation(): Location? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val candidates = listOfNotNull(
            LocationManager.NETWORK_PROVIDER,
            if (Build.VERSION.SDK_INT >= 31) LocationManager.FUSED_PROVIDER else null,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER,
        )
        var best: Location? = null
        for (provider in candidates) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        if (best != null) return best

        // No cached system fix: request one single coarse update with a short timeout.
        // Son bilinen konum yoksa kısa zaman aşımıyla tek seferlik güncelleme iste.
        val activeProvider = candidates.firstOrNull { provider ->
            runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: return null

        return withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    lm.getCurrentLocation(
                        activeProvider,
                        signal,
                        context.mainExecutor,
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private suspend fun resolveCityName(lat: Double, lon: Double): String {
        if (!Geocoder.isPresent()) return ""
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= 33) {
            withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lon, 1) { addresses ->
                            val addr = addresses.firstOrNull()
                            val name = addr?.locality
                                ?: addr?.subAdminArea
                                ?: addr?.adminArea
                                ?: ""
                            if (cont.isActive) cont.resume(name)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume("")
                    }
                }
            }.orEmpty()
        } else {
            runCatching {
                @Suppress("DEPRECATION")
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: ""
            }.getOrDefault("")
        }
    }

    private fun readCache(): WeatherData? = runCatching {
        val file = cacheFile
        if (!file.exists()) return null
        OpenMeteoParser.deserializeCache(file.readText(Charsets.UTF_8))
    }.getOrNull()

    private fun writeCache(data: WeatherData) {
        runCatching {
            val file = cacheFile
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(OpenMeteoParser.serializeCache(data), Charsets.UTF_8)
            tmp.renameTo(file)
        }
    }

    private companion object {
        const val CACHE_DIR = "weather"
        const val CACHE_FILE_NAME = "cache.json"
        const val REFRESH_INTERVAL_MS = 30L * 60L * 1000L
        const val LOCATION_TIMEOUT_MS = 6_000L
        const val GEOCODER_TIMEOUT_MS = 3_000L
    }
}
