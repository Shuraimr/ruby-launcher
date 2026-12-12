// Calculator search provider: evaluates inline math queries and places the result right above the search bar.
// Hesap makinesi arama sağlayıcısı: satır içi matematik sorgularını hesaplar ve sonucu arama çubuğunun hemen üstüne koyar.
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.Locale

class CalculatorSearchProvider(
    private val localeProvider: () -> Locale = { Locale.getDefault() },
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_calculator

    override fun search(query: String): Flow<List<SearchResult>> {
        val trimmed = query.trim()
        val value = CalculatorEngine.evaluate(trimmed) ?: return flowOf(emptyList())
        val formatted = CalculatorEngine.format(value, localeProvider())
        return flowOf(
            listOf(
                SearchResult.Calculator(
                    expression = trimmed,
                    formattedValue = formatted,
                ),
            ),
        )
    }

    companion object {
        const val ID = "calculator"
        const val ORDER = -10
    }
}
