// Starred contacts source (4x1): up to 4 starred contacts with thumbnail photo, phone number and unread dot.
// Listens to ContactsContract + NotificationBridge ONLY while subscribed (WhileSubscribed(5000)).
//
// Yıldızlı kişiler kaynağı (4x1): en çok 4 yıldızlı kişi; küçük fotoğraf, telefon numarası ve okunmamış nokta.
// Yalnız abonesi varken (WhileSubscribed(5000)) ContactsContract + NotificationBridge'i dinler.
package com.shurai.ruby.core.platform.widget

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class StarredContactInfo(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumber: String?,
    val photo: Bitmap?,
    val hasUnread: Boolean = false,
)

data class ContactsSnapshot(
    val hasPermission: Boolean = false,
    val contacts: List<StarredContactInfo> = emptyList(),
)

class ContactsWidgetSource(
    private val context: Context,
    private val notificationBridge: NotificationBridge,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshTriggers = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val rawContacts = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())

        fun reload() {
            scope.launch { trySend(readContacts()) }
        }

        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) = reload()
        }

        var observerRegistered = false
        fun ensureObserver() {
            if (!observerRegistered && hasPermission()) {
                observerRegistered = runCatching {
                    context.contentResolver.registerContentObserver(
                        ContactsContract.Contacts.CONTENT_URI,
                        true,
                        observer,
                    )
                    true
                }.getOrDefault(false)
            }
        }

        ensureObserver()
        reload()

        val refreshJob = launch {
            refreshTriggers.collect {
                ensureObserver()
                reload()
            }
        }

        awaitClose {
            refreshJob.cancel()
            if (observerRegistered) {
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
        }
    }.flowOn(Dispatchers.IO)

    val state: StateFlow<ContactsSnapshot> = combine(
        rawContacts,
        notificationBridge.activeTexts,
    ) { snapshot, activeTexts ->
        if (!snapshot.hasPermission || snapshot.contacts.isEmpty() || activeTexts.isEmpty()) {
            snapshot
        } else {
            val locale = Locale.getDefault()
            snapshot.copy(
                contacts = snapshot.contacts.map { contact ->
                    val nameLower = contact.displayName.trim().lowercase(locale)
                    val matched = nameLower.length >= 2 && activeTexts.any { text -> nameLower in text }
                    contact.copy(hasUnread = matched)
                },
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), ContactsSnapshot())

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun refresh() {
        refreshTriggers.tryEmit(Unit)
    }

    suspend fun dial(phoneNumber: String) = withContext(Dispatchers.IO) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        Unit
    }

    suspend fun sms(phoneNumber: String) = withContext(Dispatchers.IO) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        Unit
    }

    suspend fun openContact(id: Long, lookupKey: String) = withContext(Dispatchers.IO) {
        runCatching {
            val uri = ContactsContract.Contacts.getLookupUri(id, lookupKey)
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Unit
    }

    suspend fun openContactsApp() = withContext(Dispatchers.IO) {
        runCatching {
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        Unit
    }

    private fun readContacts(): ContactsSnapshot {
        if (!hasPermission()) return ContactsSnapshot(hasPermission = false)

        val result = ArrayList<StarredContactInfo>(MAX_CONTACTS)
        runCatching {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                CONTACT_PROJECTION,
                "${ContactsContract.Contacts.STARRED} = 1",
                null,
                "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC",
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val idxLookup = cursor.getColumnIndex(ContactsContract.Contacts.LOOKUP_KEY)
                val idxName = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                val idxPhoto = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                val idxHasPhone = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

                while (cursor.moveToNext() && result.size < MAX_CONTACTS) {
                    val id = if (idxId >= 0) cursor.getLong(idxId) else continue
                    val lookup = if (idxLookup >= 0) cursor.getString(idxLookup).orEmpty() else ""
                    val name = if (idxName >= 0) cursor.getString(idxName).orEmpty().trim() else ""
                    if (name.isEmpty()) continue
                    val photoUri = if (idxPhoto >= 0) cursor.getString(idxPhoto) else null
                    val hasPhone = idxHasPhone >= 0 && cursor.getInt(idxHasPhone) > 0
                    val phone = if (hasPhone) queryFirstPhone(id) else null
                    val photo = photoUri?.let { loadThumbnail(it) }
                    result += StarredContactInfo(
                        id = id,
                        lookupKey = lookup,
                        displayName = name,
                        phoneNumber = phone,
                        photo = photo,
                    )
                }
            }
        }
        return ContactsSnapshot(hasPermission = true, contacts = result)
    }

    private fun queryFirstPhone(contactId: Long): String? = runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC",
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.ifEmpty { null } else null
        }
    }.getOrNull()

    private fun loadThumbnail(uriString: String): Bitmap? = runCatching {
        context.contentResolver.openInputStream(Uri.parse(uriString))?.use { stream ->
            val decoded = BitmapFactory.decodeStream(stream) ?: return@use null
            val scaled = downscaleBitmap(decoded, MAX_PHOTO_PX)
            if (scaled !== decoded) decoded.recycle()
            scaled
        }
    }.getOrNull()

    private companion object {
        const val MAX_CONTACTS = 4
        const val MAX_PHOTO_PX = 128

        val CONTACT_PROJECTION = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
            ContactsContract.Contacts.HAS_PHONE_NUMBER,
        )
    }
}
