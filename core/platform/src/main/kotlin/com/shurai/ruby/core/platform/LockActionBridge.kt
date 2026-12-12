// Lightweight bridge between `app`'s RubyLockService and feature modules via core:platform.
// Why here: core:platform and feature modules cannot depend on `app`, yet Home needs to invoke
// GLOBAL_ACTION_LOCK_SCREEN and Settings needs to check whether the accessibility service is enabled.
//
// `app`'teki RubyLockService ile özellik modülleri arasında core:platform üzerinden hafif köprü.
// Neden burada: core:platform ve özellik modülleri `app`'e bağlanamaz; ama Ana ekran ekranı
// kilitleyebilmeli, Ayarlar ise erişilebilirlik servisinin açık olup olmadığını denetleyebilmelidir.
package com.shurai.ruby.core.platform

import android.content.ComponentName

/** Wraps the AccessibilityService component name provided by `app`. / `app` tarafından sağlanan erişilebilirlik servisi bileşen adı. */
data class LockServiceComponent(
    val componentName: ComponentName,
)

/**
 * Holds the live lock callback registered by RubyLockService while it is connected.
 * RubyLockService bağlıyken kaydettiği canlı kilitleme geri çağrısını tutar.
 */
class LockActionBridge {
    @Volatile
    private var lockHandler: (() -> Boolean)? = null

    fun attach(handler: () -> Boolean) {
        lockHandler = handler
    }

    fun detach() {
        lockHandler = null
    }

    /** Attempts to lock the screen; returns false if the service is not connected. / Ekranı kilitlemeyi dener; servis bağlı değilse false döner. */
    fun lockScreen(): Boolean = runCatching { lockHandler?.invoke() == true }.getOrDefault(false)

    val isConnected: Boolean get() = lockHandler != null
}
