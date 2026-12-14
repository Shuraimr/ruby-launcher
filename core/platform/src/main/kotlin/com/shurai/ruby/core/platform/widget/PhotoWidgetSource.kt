// Photo widget source: imports downscaled copies of user-picked photos into filesDir, extracts
// EXIF/MediaStore capture dates, rotates daily, and computes "X year(s) ago today" memory tags.
//
// Fotoğraf widget'ı kaynağı: kullanıcının seçtiği fotoğrafları küçültüp filesDir'e kopyalar,
// EXIF/MediaStore çekim tarihini okur, günde bir değiştirir ve "X yıl önce bugün" etiketini üretir.
package com.shurai.ruby.core.platform.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

data class StoredPhotoEntry(
    val fileName: String,
    /** Capture date as ISO `YYYY-MM-DD`, or null when EXIF/MediaStore had no timestamp. */
    val takenDateIso: String? = null,
)

data class PhotoSelection(
    val entry: StoredPhotoEntry,
    /** Positive year delta when the photo's month & day match today from an earlier year. */
    val yearsAgoToday: Int? = null,
)

data class PhotoWidgetSnapshot(
    val photoPath: String? = null,
    val photoVersion: Long = 0L,
    val totalCount: Int = 0,
    val yearsAgoToday: Int? = null,
)

object PhotoDaySelector {
    /**
     * Picks one photo for [today]: prefers any photo taken on the same month & day in an earlier
     * year ("On this day"), otherwise rotates deterministically by [LocalDate.toEpochDay].
     *
     * [today] için tek fotoğraf seçer: önceki yıllarda aynı gün/ayda çekilmiş fotoğraf varsa onu
     * öne alır ("Bugün"), yoksa [LocalDate.toEpochDay] ile günde bir sırayla değiştirir.
     */
    fun select(entries: List<StoredPhotoEntry>, today: LocalDate): PhotoSelection? {
        if (entries.isEmpty()) return null
        val onThisDay = entries.mapNotNull { entry ->
            val date = entry.takenDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: return@mapNotNull null
            val yearsAgo = today.year - date.year
            if (yearsAgo >= 1 && date.monthValue == today.monthValue && date.dayOfMonth == today.dayOfMonth) {
                PhotoSelection(entry = entry, yearsAgoToday = yearsAgo)
            } else {
                null
            }
        }
        if (onThisDay.isNotEmpty()) {
            val idx = ((today.toEpochDay() % onThisDay.size) + onThisDay.size).toInt() % onThisDay.size
            return onThisDay[idx]
        }
        val idx = ((today.toEpochDay() % entries.size) + entries.size).toInt() % entries.size
        return PhotoSelection(entry = entries[idx], yearsAgoToday = null)
    }
}

class PhotoWidgetSource(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(PhotoWidgetSnapshot())
    val state: StateFlow<PhotoWidgetSnapshot> = _state.asStateFlow()

    private val storageDir: File get() = File(context.filesDir, DIR_NAME)
    private val manifestFile: File get() = File(storageDir, MANIFEST_NAME)

    init {
        scope.launch { reloadFromDisk() }
    }

    fun refresh() {
        scope.launch { reloadFromDisk() }
    }

    /**
     * Imports user-picked photos into `filesDir/photo_widget`, downscaling each copy to at most
     * [MAX_EDGE_PX] so the launcher never holds multi-megabyte originals or depends on temporary URI grants.
     *
     * Seçilen fotoğrafları en çok [MAX_EDGE_PX] kenar uzunluğuna küçülterek `filesDir/photo_widget`
     * altına kopyalar; geçici URI izinlerine bağlı kalmaz.
     */
    suspend fun importPhotos(uris: List<Uri>): Boolean = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext false
        val dir = storageDir
        dir.mkdirs()

        val stamp = System.currentTimeMillis()
        val imported = ArrayList<StoredPhotoEntry>(uris.size)
        uris.take(MAX_PHOTOS).forEachIndexed { idx, uri ->
            val takenIso = readTakenDateIso(uri)
            val fileName = "photo_${stamp}_$idx.jpg"
            val dest = File(dir, fileName)
            if (decodeAndSaveDownscaled(uri, dest)) {
                imported += StoredPhotoEntry(fileName = fileName, takenDateIso = takenIso)
            }
        }
        if (imported.isEmpty()) return@withContext false

        // Remove previous copies after the new batch succeeded.
        // Yeni kopyalar başarıyla kaydedildikten sonra eski kopyaları temizle.
        val keepNames = imported.mapTo(HashSet()) { it.fileName }
        dir.listFiles()?.forEach { file ->
            if (file.name != MANIFEST_NAME && file.name !in keepNames) {
                runCatching { file.delete() }
            }
        }
        writeManifest(imported)
        reloadFromDisk(version = stamp)
        true
    }

    private fun reloadFromDisk(version: Long = System.currentTimeMillis()) {
        val entries = readManifest().filter { File(storageDir, it.fileName).exists() }
        val selected = PhotoDaySelector.select(entries, LocalDate.now())
        _state.value = if (selected != null) {
            PhotoWidgetSnapshot(
                photoPath = File(storageDir, selected.entry.fileName).absolutePath,
                photoVersion = version,
                totalCount = entries.size,
                yearsAgoToday = selected.yearsAgoToday,
            )
        } else {
            PhotoWidgetSnapshot(photoVersion = version)
        }
    }

    private fun decodeAndSaveDownscaled(uri: Uri, dest: File): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sampleSize = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / (sampleSize * 2) >= MAX_EDGE_PX) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return false

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val finalBitmap = applyExifOrientation(decoded, orientation)
        try {
            FileOutputStream(dest).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
        } finally {
            if (finalBitmap !== decoded) decoded.recycle()
            finalBitmap.recycle()
        }
        true
    }.getOrDefault(false)

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun readTakenDateIso(uri: Uri): String? {
        // 1. Prefer EXIF original capture date (YYYY:MM:DD HH:MM:SS).
        // 1. Önce EXIF orijinal çekim tarihini dene (YYYY:MM:DD HH:MM:SS).
        val exifDate = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                parseExifDate(raw)
            }
        }.getOrNull()
        if (exifDate != null) return exifDate

        // 2. Fallback to MediaStore DATE_TAKEN (epoch ms).
        // 2. Yedek olarak MediaStore DATE_TAKEN alanını oku.
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.Media.DATE_TAKEN),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) {
                    val millis = cursor.getLong(0)
                    if (millis > 0L) {
                        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun parseExifDate(raw: String?): String? {
        if (raw.isNullOrBlank() || raw.length < 10) return null
        val iso = raw.substring(0, 10).replace(':', '-')
        return runCatching { LocalDate.parse(iso).toString() }.getOrNull()
    }

    private fun readManifest(): List<StoredPhotoEntry> = runCatching {
        val file = manifestFile
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText(Charsets.UTF_8))
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("fileName", "")
                if (name.isNotEmpty()) {
                    val taken = if (obj.isNull("takenDateIso")) null else obj.optString("takenDateIso", "").ifEmpty { null }
                    add(StoredPhotoEntry(fileName = name, takenDateIso = taken))
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun writeManifest(entries: List<StoredPhotoEntry>) {
        runCatching {
            val arr = JSONArray()
            for (entry in entries) {
                arr.put(
                    JSONObject().apply {
                        put("fileName", entry.fileName)
                        if (entry.takenDateIso != null) put("takenDateIso", entry.takenDateIso)
                    },
                )
            }
            val tmp = File(storageDir, "$MANIFEST_NAME.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            tmp.renameTo(manifestFile)
        }
    }

    private companion object {
        const val DIR_NAME = "photo_widget"
        const val MANIFEST_NAME = "manifest.json"
        const val MAX_EDGE_PX = 1080
        const val JPEG_QUALITY = 86
        const val MAX_PHOTOS = 30
    }
}
