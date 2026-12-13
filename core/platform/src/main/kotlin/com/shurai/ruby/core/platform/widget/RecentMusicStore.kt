// Persistent storage for the last-played music track (metadata JSON + small artwork JPEG in filesDir)
// so the Music widget remembers the last track even after the player closes or the phone reboots (G3).
//
// Son çalınan müzik parçası için kalıcı depo (filesDir içinde üstveri JSON + küçük kapak JPEG);
// oynatıcı kapansa ya da telefon yeniden başlasa da Müzik widget'ı son parçayı hatırlar (G3).
package com.shurai.ruby.core.platform.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

internal data class RecentMusicRecord(
    val title: String,
    val artist: String,
    val album: String,
    val sourcePackage: String,
    val sourceAppLabel: String?,
    val positionMs: Long,
    val durationMs: Long,
)

internal class RecentMusicStore(private val context: Context) {
    private val lock = Any()
    private var loadedFromDisk = false
    private var cachedRecord: RecentMusicRecord? = null
    private var cachedArtwork: Bitmap? = null
    private var cachedArtColors: AlbumArtColors? = null
    private var lastSavedTrackKey: String? = null
    private var lastSavedArtHash: Int = 0
    private var lastSavedPositionMs: Long = -1L

    private fun dir(): File = File(context.filesDir, DIR_NAME)
    private fun metaFile(): File = File(dir(), META_FILE)
    private fun artFile(): File = File(dir(), ART_FILE)

    fun load(): Triple<RecentMusicRecord?, Bitmap?, AlbumArtColors?> = synchronized(lock) {
        if (!loadedFromDisk) {
            loadedFromDisk = true
            cachedRecord = readRecordLocked()
            val art = readArtworkLocked()
            cachedArtwork = art
            cachedArtColors = art?.let { extractAlbumArtColors(it) }
        }
        Triple(cachedRecord, cachedArtwork?.takeUnless { it.isRecycled }, cachedArtColors)
    }

    fun save(
        record: RecentMusicRecord,
        artwork: Bitmap?,
        artColors: AlbumArtColors?,
        artHash: Int,
    ): Unit = synchronized(lock) {
        val trackKey = "${record.sourcePackage}|${record.title}|${record.artist}|${record.album}"
        val sameTrack = trackKey == lastSavedTrackKey
        val posDelta = kotlin.math.abs(record.positionMs - lastSavedPositionMs)
        val artChanged = artHash != lastSavedArtHash

        cachedRecord = record
        if (artwork != null && !artwork.isRecycled) {
            cachedArtwork = artwork
            cachedArtColors = artColors
        } else if (!sameTrack) {
            cachedArtwork = null
            cachedArtColors = null
        }
        loadedFromDisk = true

        // Skip redundant disk writes on 1-second ticks; persist on track change, artwork change, or >=15s jump.
        // 1 saniyelik adımlarda gereksiz disk yazımını atla; parça/kapak değişince ya da >=15 sn farkta yaz.
        if (sameTrack && !artChanged && posDelta < POSITION_SAVE_THRESHOLD_MS) return@synchronized

        lastSavedTrackKey = trackKey
        lastSavedPositionMs = record.positionMs
        lastSavedArtHash = artHash

        runCatching {
            val targetDir = dir()
            targetDir.mkdirs()

            val json = JSONObject().apply {
                put("title", record.title)
                put("artist", record.artist)
                put("album", record.album)
                put("sourcePackage", record.sourcePackage)
                if (record.sourceAppLabel != null) put("sourceAppLabel", record.sourceAppLabel)
                put("positionMs", record.positionMs)
                put("durationMs", record.durationMs)
            }.toString()
            val tmpMeta = File(targetDir, "$META_FILE.tmp")
            tmpMeta.writeText(json, Charsets.UTF_8)
            tmpMeta.renameTo(metaFile())

            if (artChanged) {
                val targetArt = artFile()
                if (artwork != null && !artwork.isRecycled) {
                    val tmpArt = File(targetDir, "$ART_FILE.tmp")
                    val ok = FileOutputStream(tmpArt).use { out ->
                        artwork.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    }
                    if (ok) tmpArt.renameTo(targetArt) else tmpArt.delete()
                } else if (targetArt.exists()) {
                    targetArt.delete()
                }
            }
        }
        Unit
    }

    private fun readRecordLocked(): RecentMusicRecord? = runCatching {
        val file = metaFile()
        if (!file.exists()) return@runCatching null
        val obj = JSONObject(file.readText(Charsets.UTF_8))
        val title = obj.optString("title").trim()
        val pkg = obj.optString("sourcePackage").trim()
        if (title.isEmpty() || pkg.isEmpty()) return@runCatching null
        RecentMusicRecord(
            title = title,
            artist = obj.optString("artist"),
            album = obj.optString("album"),
            sourcePackage = pkg,
            sourceAppLabel = if (obj.has("sourceAppLabel") && !obj.isNull("sourceAppLabel")) {
                obj.optString("sourceAppLabel").takeIf { it.isNotBlank() }
            } else {
                null
            },
            positionMs = obj.optLong("positionMs", 0L).coerceAtLeast(0L),
            durationMs = obj.optLong("durationMs", 0L).coerceAtLeast(0L),
        )
    }.getOrNull()

    private fun readArtworkLocked(): Bitmap? = runCatching {
        val file = artFile()
        if (!file.exists()) return@runCatching null
        BitmapFactory.decodeFile(file.path)
    }.getOrNull()

    private companion object {
        const val DIR_NAME = "music"
        const val META_FILE = "recent_meta.json"
        const val ART_FILE = "recent_art.jpg"
        const val JPEG_QUALITY = 85
        const val POSITION_SAVE_THRESHOLD_MS = 15_000L
    }
}
