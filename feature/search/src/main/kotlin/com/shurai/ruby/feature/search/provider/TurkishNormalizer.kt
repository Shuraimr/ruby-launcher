// Compatibility delegate: TurkishNormalizer now lives in core:model so Search and Drawer share it.
// Uyumluluk yönlendirmesi: Arama ve Çekmece ortak kullansın diye TurkishNormalizer artık core:model içinde.
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.core.model.TurkishNormalizer as CoreTurkishNormalizer

object TurkishNormalizer {
    fun normalize(input: String): String = CoreTurkishNormalizer.normalize(input)
}
