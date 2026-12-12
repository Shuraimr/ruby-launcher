// Contacts search provider: emits a permission prompt row until READ_CONTACTS is granted, then queries ContactsContract.
// Kişiler arama sağlayıcısı: READ_CONTACTS izni yoksa izin satırı gösterir; varsa ContactsContract'tan en çok 4 kişi getirir.
package com.shurai.ruby.feature.search.provider

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class ContactsSearchProvider(
    private val context: Context,
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_contacts

    private val photoCache = LruCache<String, ImageBitmap>(PHOTO_CACHE_MAX)

    fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    override fun search(query: String): Flow<List<SearchResult>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        if (!hasPermission()) {
            emit(listOf(SearchResult.ContactsPermissionPrompt))
            return@flow
        }
        emit(queryContacts(trimmed))
    }.flowOn(Dispatchers.IO)

    /** Memory cache only, never blocks the main thread. / Yalnızca bellek önbelleği, ana iş parçacığını bekletmez. */
    fun peekPhoto(photoUri: String): ImageBitmap? = photoCache.get(photoUri)

    /** Decodes a contact thumbnail URI on IO and caches its ImageBitmap. */
    suspend fun loadPhoto(photoUri: String): ImageBitmap? {
        photoCache.get(photoUri)?.let { return it }
        return withContext(Dispatchers.IO) {
            photoCache.get(photoUri) ?: runCatching {
                context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()?.also { photoCache.put(photoUri, it) }
        }
    }

    private fun queryContacts(query: String): List<SearchResult.Contact> = runCatching {
        val resolver = context.contentResolver
        val filterUri = Uri.withAppendedPath(
            ContactsContract.Contacts.CONTENT_FILTER_URI,
            Uri.encode(query),
        )
        val results = ArrayList<SearchResult.Contact>(MAX_RESULTS)

        resolver.query(filterUri, CONTACT_PROJECTION, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(ContactsContract.Contacts._ID)
            val lookupCol = cursor.getColumnIndex(ContactsContract.Contacts.LOOKUP_KEY)
            val nameCol = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val photoCol = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
            val hasPhoneCol = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
            if (idCol < 0 || nameCol < 0) return@use

            var rank = MAX_RESULTS
            while (cursor.moveToNext() && results.size < MAX_RESULTS) {
                val displayName = cursor.getString(nameCol)?.trim().orEmpty()
                if (displayName.isEmpty()) continue

                val contactId = cursor.getLong(idCol)
                val lookupKey = if (lookupCol >= 0) cursor.getString(lookupCol) else null
                val photoUri = if (photoCol >= 0) cursor.getString(photoCol) else null
                val hasPhone = hasPhoneCol >= 0 && cursor.getInt(hasPhoneCol) > 0

                val lookupUri = if (!lookupKey.isNullOrEmpty()) {
                    ContactsContract.Contacts.getLookupUri(contactId, lookupKey)?.toString()
                } else {
                    null
                } ?: ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId).toString()

                val phone = if (hasPhone) firstPhoneNumber(contactId) else null
                results += SearchResult.Contact(
                    contactId = contactId,
                    displayName = displayName,
                    phoneNumber = phone,
                    lookupUri = lookupUri,
                    photoUri = photoUri,
                    score = rank--,
                )
            }
        }
        results
    }.getOrDefault(emptyList())

    private fun firstPhoneNumber(contactId: Long): String? = runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            PHONE_PROJECTION,
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC",
        )?.use { cursor ->
            val numberCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val number = cursor.getString(numberCol)?.trim()
                if (!number.isNullOrEmpty()) return@use number
            }
            null
        }
    }.getOrNull()

    companion object {
        const val ID = "contacts"
        const val ORDER = 20
        private const val MAX_RESULTS = 4
        private const val PHOTO_CACHE_MAX = 32

        private val CONTACT_PROJECTION = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
            ContactsContract.Contacts.HAS_PHONE_NUMBER,
        )

        private val PHONE_PROJECTION = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
    }
}
