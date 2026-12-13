// Unit tests for SearchAggregator (backing SearchViewModel): verifies a slow provider never blocks
// faster sections, Apps emits at 0 ms while others debounce 80 ms, section order follows Settings,
// and new queries cancel previous slow provider work.
//
// SearchAggregator (SearchViewModel'in motoru) birim testleri: geciken sağlayıcının hızlı bölümleri
// bekletmediğini, Uygulamalar'ın 0 ms / diğerlerinin 80 ms gecikmeyle aktığını, Ayarlar sırasına
// uyulduğunu ve yeni sorgunun eski geciken işi iptal ettiğini doğrular.
package com.shurai.ruby.feature.search.vm

import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.feature.search.R
import com.shurai.ruby.feature.search.provider.AppSearchProvider
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.SearchResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchAggregatorTest {

    @Test
    fun slowProviderDoesNotBlockFastAppResults() = runTest {
        val gate = CompletableDeferred<Unit>()
        val tiktok = AppEntry(AppKey("com.tiktok", "com.tiktok.Main", 0L), "TikTok", isWork = false)
        val appsProvider = AppSearchProvider(flowOf(listOf(tiktok)))
        val slowContactsProvider = object : SearchProvider {
            override val id: String = SearchProviderIds.CONTACTS
            override val order: Int = 20
            override val sectionTitleRes: Int = R.string.search_section_contacts
            override fun search(query: String): Flow<List<SearchResult>> = flow {
                gate.await()
                emit(
                    listOf(
                        SearchResult.Contact(
                            contactId = 1L,
                            displayName = "Timur Kaya",
                            phoneNumber = "+905551112233",
                            lookupUri = "content://contacts/1",
                            photoUri = null,
                            score = 10,
                        ),
                    ),
                )
            }
        }

        val aggregator = SearchAggregator(
            providers = listOf(appsProvider, slowContactsProvider),
            debounceMs = 80L,
        )
        val specs = MutableStateFlow(SearchQuerySpec(query = "ti"))
        val emissions = mutableListOf<List<SearchSection>>()
        val job = backgroundScope.launch {
            aggregator.aggregate(specs).collect { emissions.add(it) }
        }

        // At t = 0 ms, Apps must emit immediately without waiting for either debounce or the slow provider.
        // t = 0 ms'de Uygulamalar ne 80 ms gecikmeyi ne de yavaş sağlayıcıyı beklemeden hemen gelmeli.
        runCurrent()
        assertTrue("Expected instant Apps emission while slow provider is blocked", emissions.isNotEmpty())
        assertEquals(listOf(SearchProviderIds.APPS), emissions.last().map { it.providerId })

        // Even after the 80 ms debounce passes, the slow provider is still pending; Apps stays visible.
        advanceTimeBy(100L)
        runCurrent()
        assertEquals(listOf(SearchProviderIds.APPS), emissions.last().map { it.providerId })

        // Once the slow provider completes, both sections appear in configured order.
        gate.complete(Unit)
        runCurrent()
        assertEquals(
            listOf(SearchProviderIds.APPS, SearchProviderIds.CONTACTS),
            emissions.last().map { it.providerId },
        )

        job.cancel()
    }

    @Test
    fun providerOrderFromSettingsControlsSectionOrderAndNewQueryCancelsOldWork() = runTest {
        var cancelledOldJob = false
        val neverFinishes = CompletableDeferred<Unit>()
        val slowWebProvider = object : SearchProvider {
            override val id: String = SearchProviderIds.WEB
            override val order: Int = 99
            override val sectionTitleRes: Int = R.string.search_section_web
            override fun search(query: String): Flow<List<SearchResult>> = flow {
                if (query == "old") {
                    try {
                        neverFinishes.await()
                    } finally {
                        cancelledOldJob = true
                    }
                } else {
                    emit(listOf(SearchResult.Web(query)))
                }
            }
        }
        val appsProvider = AppSearchProvider(
            flowOf(listOf(AppEntry(AppKey("com.new", "com.new.Main", 0L), "NewApp", isWork = false))),
        )

        val aggregator = SearchAggregator(
            providers = listOf(appsProvider, slowWebProvider),
            debounceMs = 80L,
        )
        val customOrder = listOf(
            SearchProviderIds.WEB,
            SearchProviderIds.APPS,
            SearchProviderIds.SHORTCUTS,
            SearchProviderIds.FILES,
            SearchProviderIds.CONTACTS,
            SearchProviderIds.SETTINGS,
            SearchProviderIds.CALCULATOR,
        )
        val specs = MutableStateFlow(SearchQuerySpec(query = "old", providerOrder = customOrder))
        val emissions = mutableListOf<List<SearchSection>>()
        val job = backgroundScope.launch {
            aggregator.aggregate(specs).collect { emissions.add(it) }
        }

        advanceTimeBy(100L)
        runCurrent()

        // Switch query: previous slow provider coroutine must be cancelled and new results sorted by customOrder.
        specs.value = SearchQuerySpec(query = "new", providerOrder = customOrder)
        advanceTimeBy(100L)
        runCurrent()

        assertTrue("Expected previous query's slow provider to be cancelled", cancelledOldJob)
        assertEquals(
            listOf(SearchProviderIds.WEB, SearchProviderIds.APPS),
            emissions.last().map { it.providerId },
        )

        job.cancel()
    }
}
