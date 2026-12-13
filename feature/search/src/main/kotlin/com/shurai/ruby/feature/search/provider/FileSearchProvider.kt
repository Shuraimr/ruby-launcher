// MediaStore.Files search provider with Turkish folding, category filters and recent files lookup.
// Why MediaStore.Files: indexes images, video, audio, documents and downloads without blocking disk walks,
// using parameterized `DISPLAY_NAME LIKE ?` plus TurkishNormalizer post-filtering.
//
// Türkçe katlamalı, kategori süzgeçli ve son dosyalar destekli MediaStore.Files arama sağlayıcısı.
// Neden MediaStore.Files: diski elle taramadan görsel, video, ses, belge ve indirilenleri dizinler;
// parametreli `DISPLAY_NAME LIKE ?` ve TurkishNormalizer son süzmesiyle çalışır.
package com.shurai.ruby.feature.search.provider

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.shurai.ruby.core.model.AppMatcher
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.TurkishNormalizer
import com.shurai.ruby.core.platform.FilePermissionState
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.Locale

class FileSearchProvider(
    private val context: Context,
    private val systemActions: SystemActions,
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_files

    fun permissionState(): FilePermissionState = systemActions.checkFilePermissions()

    override fun search(query: String): Flow<List<SearchResult>> = searchFiltered(query, category = null)

    /**
     * Searches files optionally constrained to [category]. Emits [SearchResult.FilesPermissionPrompt]
     * when neither media nor all-files access has been granted yet.
     *
     * Dosyaları isteğe bağlı [category] ile arar. Medya veya tüm dosyalar izni yoksa
     * [SearchResult.FilesPermissionPrompt] satırını yayar.
     */
    fun searchFiltered(
        query: String,
        category: FileCategory?,
        allowEmptyBrowse: Boolean = false,
    ): Flow<List<SearchResult>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty() && !allowEmptyBrowse) {
            emit(emptyList())
            return@flow
        }
        val perms = permissionState()
        if (!perms.hasAnyFileAccess) {
            emit(listOf(SearchResult.FilesPermissionPrompt))
            return@flow
        }
        if (trimmed.isEmpty()) {
            emit(queryFiles(query = null, category = category, limit = MAX_RESULTS))
        } else {
            emit(queryFiles(query = trimmed, category = category, limit = MAX_RESULTS))
        }
    }.flowOn(Dispatchers.IO)

    /** Loads up to [limit] most recently modified files for the empty-query view. / Boş sorguda en son değiştirilen en çok [limit] dosyayı getirir. */
    suspend fun loadRecentFiles(limit: Int = RECENT_LIMIT): List<SearchResult.FileItem> = withContext(Dispatchers.IO) {
        if (!permissionState().hasAnyFileAccess) return@withContext emptyList()
        queryFiles(query = null, category = null, limit = limit)
    }

    private fun queryFiles(
        query: String?,
        category: FileCategory?,
        limit: Int,
    ): List<SearchResult.FileItem> = runCatching {
        val resolver = context.contentResolver
        val externalUri = MediaStore.Files.getContentUri("external")

        val selectionParts = ArrayList<String>(3)
        val selectionArgs = ArrayList<String>(2)

        // Exclude zero-byte placeholder entries and directories (which lack a display name or size <= 0).
        // Boş klasör/yer tutucu kayıtları dışarıda tut.
        selectionParts += "${MediaStore.Files.FileColumns.DISPLAY_NAME} IS NOT NULL"
        selectionParts += "${MediaStore.Files.FileColumns.SIZE} > 0"

        if (!query.isNullOrBlank()) {
            selectionParts += "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
            selectionArgs += buildTurkishLikePattern(query)
        }

        val selection = selectionParts.joinToString(" AND ")
        val argsArray = if (selectionArgs.isEmpty()) null else selectionArgs.toTypedArray()
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

        val normQuery = query?.let { TurkishNormalizer.normalize(it.trim()) }.orEmpty()
        val matches = ArrayList<SearchResult.FileItem>(limit)

        resolver.query(externalUri, PROJECTION, selection, argsArray, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
            val dateCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)
            val pathCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
            val mediaTypeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)
            if (idCol < 0 || nameCol < 0) return@use

            var scanned = 0
            while (cursor.moveToNext() && matches.size < limit && scanned < MAX_CURSOR_SCAN) {
                scanned++
                val name = cursor.getString(nameCol)?.trim().orEmpty()
                if (name.isEmpty()) continue

                val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                val relativePath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty().trimEnd('/') else ""
                val mediaType = if (mediaTypeCol >= 0) cursor.getInt(mediaTypeCol) else MediaStore.Files.FileColumns.MEDIA_TYPE_NONE
                val fileCategory = classifyFile(name, mime, mediaType, relativePath)

                if (category != null && !matchesCategoryFilter(fileCategory, relativePath, category)) {
                    continue
                }

                val score = if (normQuery.isNotEmpty()) {
                    val normName = TurkishNormalizer.normalize(name)
                    if (!normName.contains(normQuery)) {
                        val matcherScore = AppMatcher.score(name, query!!)
                        if (matcherScore <= 0) continue
                        matcherScore
                    } else {
                        AppMatcher.score(name, query!!).coerceAtLeast(AppMatcher.SCORE_CONTAINS)
                    }
                } else {
                    0
                }

                val fileId = cursor.getLong(idCol)
                val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val dateModified = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                val uri = contentUriFor(fileId, mediaType)

                matches += SearchResult.FileItem(
                    fileId = fileId,
                    name = name,
                    mimeType = mime.ifBlank { guessMimeType(name) },
                    sizeBytes = sizeBytes,
                    dateModifiedSeconds = dateModified,
                    relativePath = relativePath,
                    contentUri = uri.toString(),
                    category = fileCategory,
                    score = score,
                )
            }
        }
        matches
    }.getOrDefault(emptyList())

    private fun contentUriFor(fileId: Long, mediaType: Int): Uri {
        val base = when (mediaType) {
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            else -> MediaStore.Files.getContentUri("external")
        }
        return ContentUris.withAppendedId(base, fileId)
    }

    private fun matchesCategoryFilter(
        classified: FileCategory,
        relativePath: String,
        filter: FileCategory,
    ): Boolean = when (filter) {
        FileCategory.DOWNLOADS -> relativePath.startsWith("Download", ignoreCase = true)
        else -> classified == filter
    }

    companion object {
        const val ID = SearchProviderIds.FILES
        const val ORDER = 15
        const val MAX_RESULTS = 30
        const val RECENT_LIMIT = 3
        private const val MAX_CURSOR_SCAN = 500

        private val PROJECTION = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.RELATIVE_PATH,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
        )

        /**
         * Builds a safe SQLite LIKE argument (`%...%`) replacing Turkish-foldable characters with
         * single-character wildcard `_` so SQL pre-filtering never misses accented filenames before
         * [TurkishNormalizer] validates the exact match.
         *
         * Türkçe katlanabilir harfleri tek karakter joker `_` ile değiştirerek güvenli SQLite LIKE
         * argümanı (`%...%`) üretir; böylece SQL ön süzmesi aksanlı dosya adlarını kaçırmaz, ardından
         * [TurkishNormalizer] tam doğrulama yapar.
         */
        internal fun buildTurkishLikePattern(query: String): String {
            val trimmed = query.trim()
            val sb = StringBuilder(trimmed.length + 2)
            sb.append('%')
            for (ch in trimmed) {
                when (ch) {
                    '%', '_' -> sb.append('_')
                    'i', 'I', 'İ', 'ı',
                    's', 'S', 'ş', 'Ş',
                    'g', 'G', 'ğ', 'Ğ',
                    'u', 'U', 'ü', 'Ü',
                    'o', 'O', 'ö', 'Ö',
                    'c', 'C', 'ç', 'Ç',
                    -> sb.append('_')
                    else -> sb.append(ch)
                }
            }
            sb.append('%')
            return sb.toString()
        }

        internal fun classifyFile(
            name: String,
            mimeType: String,
            mediaType: Int,
            relativePath: String,
        ): FileCategory {
            val lowerMime = mimeType.lowercase(Locale.ROOT)
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when {
                mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE || lowerMime.startsWith("image/") ->
                    FileCategory.IMAGES
                mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO || lowerMime.startsWith("video/") ->
                    FileCategory.VIDEO
                mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO || lowerMime.startsWith("audio/") ->
                    FileCategory.AUDIO
                ext in DOCUMENT_EXTENSIONS || lowerMime.startsWith("text/") || lowerMime == "application/pdf" ||
                    lowerMime.contains("document") || lowerMime.contains("sheet") || lowerMime.contains("presentation") ->
                    FileCategory.DOCUMENTS
                relativePath.startsWith("Download", ignoreCase = true) ->
                    FileCategory.DOWNLOADS
                else -> FileCategory.DOCUMENTS
            }
        }

        private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "pdf" -> "application/pdf"
            "txt", "md", "log" -> "text/plain"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "ogg" -> "audio/ogg"
            "flac" -> "audio/flac"
            "zip" -> "application/zip"
            "apk" -> "application/vnd.android.package-archive"
            else -> "*/*"
        }

        private val DOCUMENT_EXTENSIONS = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "odt", "ods", "odp", "txt", "md", "rtf", "csv", "epub", "json", "xml",
        )
    }
}
