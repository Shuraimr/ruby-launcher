// Wallpaper helper: observes system wallpaper colors (read-only) and copies picked photos into RUBY.
// Duvar kâğıdı yardımcısı: sistem duvar kâğıdı renklerini (yalnız okuyarak) izler, seçilen fotoğrafı RUBY'ye kopyalar.
package com.shurai.ruby.core.platform

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WallpaperScrollMode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * ARGB colors extracted from WallpaperManager.getWallpaperColors(FLAG_SYSTEM).
 * No storage permission is required and the wallpaper bitmap itself is never read.
 *
 * WallpaperManager.getWallpaperColors(FLAG_SYSTEM)'dan okunan ARGB renkleri.
 * Depolama izni gerekmez ve duvar kâğıdı görüntüsünün kendisi asla okunmaz.
 */
data class SystemWallpaperColors(
    val primary: Int? = null,
    val secondary: Int? = null,
    val tertiary: Int? = null,
)

class WallpaperSource(private val context: Context) {
    private val wallpaperManager = WallpaperManager.getInstance(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _colors = MutableStateFlow(SystemWallpaperColors())
    private val syncLock = Any()

    @Volatile
    private var lastSelfWriteElapsedMs: Long = 0L

    @Volatile
    private var lastSyncedInputHash: String? = null

    val colors: StateFlow<SystemWallpaperColors> = _colors.asStateFlow()

    init {
        // Read initial colors and register the listener off the main thread.
        // İlk renkleri okuma ve dinleyici kaydı ana iş parçacığı dışında yapılır.
        scope.launch {
            lastSyncedInputHash = readPersistedSyncHash()
            _colors.value = readColorsLocked()
            runCatching {
                wallpaperManager.addOnColorsChangedListener(
                    { wallpaperColors, which ->
                        if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                            // Ignore color-change callbacks caused by RUBY's own FLAG_SYSTEM sync write
                            // so auto-palette matching never enters a feedback loop (G5).
                            // RUBY'nin kendi sistem duvar kâğıdı yazımının tetiklediği geri çağrıları
                            // yok say; otomatik palet eşleyicisi döngüye girmesin (G5).
                            val elapsedSinceSelfWrite = SystemClock.elapsedRealtime() - lastSelfWriteElapsedMs
                            if (lastSelfWriteElapsedMs > 0L && elapsedSinceSelfWrite in 0L..SELF_WRITE_IGNORE_WINDOW_MS) {
                                return@addOnColorsChangedListener
                            }
                            _colors.value = wallpaperColors.toSystemColors()
                        }
                    },
                    Handler(Looper.getMainLooper()),
                )
            }
        }
    }

    /** True when [inputHash] matches the last bitmap RUBY already wrote to the system wallpaper. / Aynı içerik zaten yazıldıysa true. */
    fun isAlreadySynced(inputHash: String): Boolean {
        val current = lastSyncedInputHash ?: readPersistedSyncHash().also { lastSyncedInputHash = it }
        return current == inputHash
    }

    /**
     * Writes [bitmap] to the system home wallpaper only (`FLAG_SYSTEM`, never touches lock screen),
     * skipping duplicate writes via [inputHash] and guarding [colors] against self-trigger loops (G5).
     *
     * [bitmap]'i yalnızca ana ekran sistem duvar kâğıdına (`FLAG_SYSTEM`, kilit ekranına dokunmadan)
     * yazar; [inputHash] ile aynı içeriği tekrar yazmaz ve döngüyü engeller (G5).
     */
    suspend fun applySystemWallpaperBitmap(bitmap: Bitmap, inputHash: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(syncLock) {
            if (isAlreadySynced(inputHash)) return@synchronized false
            lastSelfWriteElapsedMs = SystemClock.elapsedRealtime()
            val applied = runCatching {
                wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                true
            }.getOrDefault(false)
            if (applied) {
                // Refresh timestamp after setBitmap returns because OnColorsChangedListener fires asynchronously.
                // OnColorsChangedListener asenkron geldiği için yazım sonrası zaman damgasını yenile.
                lastSelfWriteElapsedMs = SystemClock.elapsedRealtime()
                lastSyncedInputHash = inputHash
                writePersistedSyncHash(inputHash)
            }
            applied
        }
    }

    suspend fun refreshColors() = withContext(Dispatchers.IO) {
        _colors.value = readColorsLocked()
    }

    /**
     * Loads the user's imported photo copy downsampled to 48×48 ARGB pixels on IO for fast
     * OKLab color matching without keeping a full-resolution bitmap in memory.
     *
     * Kullanıcının fotoğraf kopyasını IO üzerinde 48×48 ARGB piksel olarak okur; tam çözünürlüklü
     * bitmap'i bellekte tutmadan hızlı OKLab renk eşlemesi sağlar.
     */
    suspend fun readPhotoSamplePixels(sampleSize: Int = 48): IntArray? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, WallpaperKind.PHOTO_PATH)
            if (!file.exists()) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return@runCatching null
            var sample = 1
            while ((rawW / (sample * 2)) >= sampleSize && (rawH / (sample * 2)) >= sampleSize) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                file.path,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            ) ?: return@runCatching null
            val scaled = if (decoded.width == sampleSize && decoded.height == sampleSize) {
                decoded
            } else {
                Bitmap.createScaledBitmap(decoded, sampleSize, sampleSize, true)
            }
            try {
                IntArray(sampleSize * sampleSize).also { pixels ->
                    scaled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
                }
            } finally {
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()
            }
        }.getOrNull()
    }

    /**
     * Updates the system wallpaper horizontal offset according to [scrollMode] (best-effort;
     * ignored silently if the window token is detached or the system wallpaper does not scroll).
     *
     * Sistem duvar kâğıdının yatay kaydırmasını [scrollMode]'a göre günceller (pencere belirteci
     * yoksa ya da sistem duvar kâğıdı desteklemiyorsa sessizce yoksayılır).
     */
    fun updateSystemWallpaperOffset(
        windowToken: IBinder?,
        scrollProgress: Float,
        currentPage: Int,
        pageCount: Int,
        scrollMode: WallpaperScrollMode,
    ) {
        if (windowToken == null) return
        val safePages = pageCount.coerceAtLeast(1)
        val xOffset = when (scrollMode) {
            WallpaperScrollMode.FIXED -> 0.5f
            WallpaperScrollMode.PARALLAX -> (0.5f + (scrollProgress.coerceIn(0f, 1f) - 0.5f) * 0.30f).coerceIn(0f, 1f)
            WallpaperScrollMode.PAGE -> if (safePages <= 1) 0.5f else (currentPage.toFloat() / (safePages - 1).toFloat()).coerceIn(0f, 1f)
        }
        runCatching {
            val step = if (safePages <= 1) 1f else 1f / (safePages - 1).toFloat()
            wallpaperManager.setWallpaperOffsetSteps(step, 1f)
            wallpaperManager.setWallpaperOffsets(windowToken, xOffset, 0.5f)
        }
    }

    /**
     * Copies a picked photo into RUBY's own files (center-cropped to the screen, EXIF-rotated,
     * re-encoded so no location/camera metadata is kept). The system wallpaper is never touched:
     * the user tries RUBY like an app and their real launcher must stay as it was.
     *
     * Seçilen fotoğrafı RUBY'nin kendi dosyalarına kopyalar (ekrana göre ortadan kırpılır, EXIF'e göre
     * döndürülür, yeniden kodlandığı için konum/kamera üstverisi kalmaz). Sistem duvar kâğıdına asla
     * dokunulmaz: kullanıcı RUBY'yi uygulama gibi deniyor, asıl launcher'ı olduğu gibi kalmalı.
     */
    suspend fun importPhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val (screenW, screenH) = screenDimensions()
            val orientation = readExifOrientation(uri)
            val decoded = decodeSampledBitmap(uri, screenW, screenH) ?: return@runCatching false
            var oriented: Bitmap? = null
            var cropped: Bitmap? = null
            var finalBitmap: Bitmap? = null
            try {
                oriented = applyExifOrientation(decoded, orientation)
                cropped = centerCropToAspect(oriented, screenW, screenH)
                finalBitmap = scaleDownIfNeeded(cropped, screenW, screenH)

                // Write to a temp file and rename, so a crash never leaves a half-written wallpaper.
                // Önce geçici dosyaya yazıp yeniden adlandır; çökme yarım yazılmış duvar kâğıdı bırakmaz.
                val target = File(context.filesDir, WallpaperKind.PHOTO_PATH)
                target.parentFile?.mkdirs()
                val temp = File(target.parentFile, target.name + ".tmp")
                val ok = FileOutputStream(temp).use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                ok && temp.renameTo(target)
            } finally {
                if (finalBitmap != null && finalBitmap !== cropped && finalBitmap !== oriented && finalBitmap !== decoded) {
                    finalBitmap.recycle()
                }
                if (cropped != null && cropped !== oriented && cropped !== decoded) {
                    cropped.recycle()
                }
                if (oriented != null && oriented !== decoded) {
                    oriented.recycle()
                }
                decoded.recycle()
            }
        }.getOrDefault(false)
    }

    private fun readColorsLocked(): SystemWallpaperColors =
        runCatching { wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }
            .getOrNull()
            .toSystemColors()

    private fun WallpaperColors?.toSystemColors(): SystemWallpaperColors {
        if (this == null) return SystemWallpaperColors()
        return SystemWallpaperColors(
            primary = primaryColor.toArgb(),
            secondary = secondaryColor?.toArgb(),
            tertiary = tertiaryColor?.toArgb(),
        )
    }

    fun screenDimensions(): Pair<Int, Int> {
        val bounds = runCatching {
            context.getSystemService(WindowManager::class.java)?.maximumWindowMetrics?.bounds
        }.getOrNull()
        val width = (bounds?.width() ?: context.resources.displayMetrics.widthPixels).coerceAtLeast(1)
        val height = (bounds?.height() ?: context.resources.displayMetrics.heightPixels).coerceAtLeast(1)
        return width to height
    }

    private fun readExifOrientation(uri: Uri): Int = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun decodeSampledBitmap(uri: Uri, targetW: Int, targetH: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        val minTarget = min(targetW, targetH).coerceAtLeast(1)
        val maxTarget = max(targetW, targetH).coerceAtLeast(1)
        var sample = 1
        while ((min(rawW, rawH) / (sample * 2)) >= minTarget &&
            (max(rawW, rawH) / (sample * 2)) >= maxTarget
        ) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun applyExifOrientation(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return source
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun centerCropToAspect(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val srcW = source.width
        val srcH = source.height
        val targetAspect = targetW.toFloat() / targetH.toFloat()
        val srcAspect = srcW.toFloat() / srcH.toFloat()

        val cropW: Int
        val cropH: Int
        if (srcAspect > targetAspect) {
            cropH = srcH
            cropW = (srcH * targetAspect).roundToInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetAspect).roundToInt().coerceIn(1, srcH)
        }
        if (cropW == srcW && cropH == srcH) return source
        val left = ((srcW - cropW) / 2).coerceAtLeast(0)
        val top = ((srcH - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxW: Int, maxH: Int): Bitmap {
        if (source.width <= maxW && source.height <= maxH) return source
        return Bitmap.createScaledBitmap(source, maxW, maxH, true)
    }

    private fun readPersistedSyncHash(): String? = runCatching {
        val file = File(context.filesDir, SYNC_HASH_PATH)
        if (!file.exists()) null else file.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun writePersistedSyncHash(hash: String) {
        runCatching {
            val file = File(context.filesDir, SYNC_HASH_PATH)
            file.parentFile?.mkdirs()
            file.writeText(hash, Charsets.UTF_8)
        }
    }

    private companion object {
        const val JPEG_QUALITY = 92
        const val SYNC_HASH_PATH = "wallpaper/last_sync_hash.txt"
        const val SELF_WRITE_IGNORE_WINDOW_MS = 5_000L
    }
}
