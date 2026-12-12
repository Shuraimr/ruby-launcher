// Search text normalisation shared by the drawer filter and the search feature.
// Çekmece süzgeci ve arama özelliğinin paylaştığı arama metni normalleştirmesi.
package com.shurai.ruby.core.model

import java.text.Normalizer
import java.util.Locale

object SearchText {
    private val MARKS = Regex("\\p{Mn}+")

    /**
     * Case- and accent-insensitive form. Why this order: lowercasing "İ" gives "i" + combining dot,
     * NFD + mark removal then drops every accent (ş→s, ğ→g, ü→u, ö→o, ç→c), and dotless "ı" has no
     * decomposition, so it is mapped by hand. Result: I/ı/i/İ all become "i".
     *
     * Büyük/küçük harf ve aksan duyarsız biçim. Neden bu sıra: "İ" küçültülünce "i" + birleşen nokta olur,
     * NFD + işaret silme tüm aksanları atar (ş→s, ğ→g, ü→u, ö→o, ç→c); noktasız "ı" ayrışmadığı için
     * elle eşlenir. Sonuç: I/ı/i/İ hepsi "i" olur.
     */
    fun normalize(input: String): String {
        val lower = input.lowercase(Locale.ROOT)
        val stripped = Normalizer.normalize(lower, Normalizer.Form.NFD).replace(MARKS, "")
        return stripped.replace('ı', 'i')
    }
}
