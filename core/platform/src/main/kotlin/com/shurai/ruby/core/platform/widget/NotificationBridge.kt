// Lightweight bridge between app's NotificationListenerService and core:platform widget sources.
// Why here: core:platform cannot depend on `app`, yet Music needs the service's ComponentName and
// Contacts needs active notification titles to show unread dots.
//
// app'teki NotificationListenerService ile core:platform widget kaynakları arasında hafif köprü.
// Neden burada: core:platform `app`'e bağlanamaz; ama Müzik servisin ComponentName'ine, Kişiler ise
// okunmamış noktası için etkin bildirim başlıklarına ihtiyaç duyar.
package com.shurai.ruby.core.platform.widget

import android.content.ComponentName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Wraps the NotificationListenerService component name provided by `app`. / `app` tarafından verilen servis bileşen adı. */
data class NotificationListenerComponent(
    val componentName: ComponentName,
)

/**
 * Holds lowercase text snippets and active package names from status-bar notifications so widgets
 * (Contacts unread) and app icons (notification dots) stay decoupled from the listener service.
 *
 * Etkin bildirimlerden küçük harfli metin parçaları ve paket adlarını tutar; widget'lar (Kişiler)
 * ve uygulama simgeleri (bildirim noktaları) dinleyici servise doğrudan bağlanmadan çalışır.
 */
class NotificationBridge {
    private val _activeTexts = MutableStateFlow<Set<String>>(emptySet())
    val activeTexts: StateFlow<Set<String>> = _activeTexts.asStateFlow()

    private val _activePackages = MutableStateFlow<Set<String>>(emptySet())
    val activePackages: StateFlow<Set<String>> = _activePackages.asStateFlow()

    fun updateActiveTexts(texts: Set<String>) {
        _activeTexts.value = texts
    }

    fun updateActivePackages(packages: Set<String>) {
        _activePackages.value = packages
    }

    fun clear() {
        _activeTexts.value = emptySet()
        _activePackages.value = emptySet()
    }
}
