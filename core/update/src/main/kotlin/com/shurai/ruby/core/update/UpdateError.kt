// Typed updater errors so UI layers can render localized messages without hardcoded text.
// Arayüz katmanlarının sabit metin olmadan yerelleştirilmiş iletiler göstermesi için tipli güncelleme hataları.
package com.shurai.ruby.core.update

sealed interface UpdateError {
    data object Network : UpdateError
    data object RateLimited : UpdateError
    data class Http(val code: Int) : UpdateError
    data object InvalidResponse : UpdateError
    data object MissingChecksum : UpdateError
    data object ChecksumMismatch : UpdateError
    data object UntrustedUrl : UpdateError
    data object Storage : UpdateError
    data object VersionUnknown : UpdateError
    data object InstallerUnavailable : UpdateError
}
