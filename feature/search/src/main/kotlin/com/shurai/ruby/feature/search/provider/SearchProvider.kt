// SearchProvider contract and unified SearchResult hierarchy.
// Adding a new source (files, contacts, settings, plugins) requires one SearchProvider class + one Koin binding.
// SearchProvider sözleşmesi ve birleşik SearchResult hiyerarşisi.
// Yeni bir kaynak (dosyalar, kişiler, ayarlar, eklentiler) eklemek tek SearchProvider sınıfı + tek Koin satırı ister.
package com.shurai.ruby.feature.search.provider

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.shurai.ruby.core.model.AppEntry
import kotlinx.coroutines.flow.Flow

interface SearchProvider {
    val id: String

    /** Default fallback order when a provider is absent from Settings.searchProviderOrder. */
    val order: Int

    /** Uppercase section header string resource rendered above this provider's results. */
    @get:StringRes
    val sectionTitleRes: Int

    fun search(query: String): Flow<List<SearchResult>>
}

/** Category filter chips shown inside the Files scope. / Dosyalar kapsamında gösterilen alt süzgeç kategorileri. */
enum class FileCategory {
    IMAGES,
    VIDEO,
    AUDIO,
    DOCUMENTS,
    DOWNLOADS,
}

@Immutable
sealed interface SearchResult {
    val id: String
    val score: Int

    @Immutable
    data class Calculator(
        val expression: String,
        val formattedValue: String,
        override val score: Int = 1_000,
    ) : SearchResult {
        override val id: String get() = "calc:$expression"
    }

    @Immutable
    data class App(
        val entry: AppEntry,
        override val score: Int,
    ) : SearchResult {
        override val id: String get() = "app:${entry.key.id}"
    }

    @Immutable
    data class Shortcut(
        val shortcutId: String,
        val packageName: String,
        val userSerial: Long,
        val label: String,
        val appLabel: String,
        override val score: Int,
    ) : SearchResult {
        val cacheKey: String get() = "$packageName/$shortcutId#$userSerial"
        override val id: String get() = "shortcut:$cacheKey"
    }

    @Immutable
    data class FileItem(
        val fileId: Long,
        val name: String,
        val mimeType: String,
        val sizeBytes: Long,
        val dateModifiedSeconds: Long,
        val relativePath: String,
        val contentUri: String,
        val category: FileCategory,
        override val score: Int = 0,
    ) : SearchResult {
        override val id: String get() = "file:$fileId"
    }

    /** Shown in place of Files results when neither media nor all-files permission is granted. */
    @Immutable
    data object FilesPermissionPrompt : SearchResult {
        override val id: String get() = "files:permission"
        override val score: Int get() = 0
    }

    @Immutable
    data class Contact(
        val contactId: Long,
        val displayName: String,
        val phoneNumber: String?,
        val lookupUri: String,
        val photoUri: String?,
        override val score: Int,
    ) : SearchResult {
        override val id: String get() = "contact:$contactId"
    }

    /** Shown in place of the Contacts section when READ_CONTACTS has not been granted yet. */
    @Immutable
    data object ContactsPermissionPrompt : SearchResult {
        override val id: String get() = "contacts:permission"
        override val score: Int get() = 0
    }

    @Immutable
    data class Setting(
        val key: String,
        val title: String,
        val action: String,
        override val score: Int,
    ) : SearchResult {
        override val id: String get() = "setting:$key"
    }

    @Immutable
    data class Web(
        val query: String,
        override val score: Int = 10,
    ) : SearchResult {
        override val id: String get() = "web:$query"
    }

    @Immutable
    data class WebSuggestion(
        val suggestion: String,
        override val score: Int = 5,
    ) : SearchResult {
        override val id: String get() = "websug:$suggestion"
    }

    @Immutable
    data class PlayStore(
        val query: String,
        override val score: Int = -1,
    ) : SearchResult {
        override val id: String get() = "playstore:$query"
    }
}
