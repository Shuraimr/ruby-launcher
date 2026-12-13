// Koin DI module for feature:search; binds each SearchProvider so getAll<SearchProvider>() picks them up.
// feature:search için Koin bağımlılık modülü; her SearchProvider bağlanır, getAll<SearchProvider>() hepsini alır.
package com.shurai.ruby.feature.search.di

import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.feature.search.platform.SearchActions
import com.shurai.ruby.feature.search.provider.AppSearchProvider
import com.shurai.ruby.feature.search.provider.CalculatorSearchProvider
import com.shurai.ruby.feature.search.provider.ContactsSearchProvider
import com.shurai.ruby.feature.search.provider.FileSearchProvider
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.SettingsSearchProvider
import com.shurai.ruby.feature.search.provider.ShortcutsSearchProvider
import com.shurai.ruby.feature.search.provider.WebSearchProvider
import com.shurai.ruby.feature.search.vm.SearchViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val searchModule = module {
    single { SearchActions(androidContext()) }

    single { CalculatorSearchProvider() } bind SearchProvider::class
    single { AppSearchProvider(get<AppsRepository>().visibleApps) } bind SearchProvider::class
    single { ShortcutsSearchProvider(androidContext(), get<AppsRepository>().allApps) } bind SearchProvider::class
    single { FileSearchProvider(androidContext(), get()) } bind SearchProvider::class
    single { ContactsSearchProvider(androidContext()) } bind SearchProvider::class
    single { SettingsSearchProvider(androidContext()) } bind SearchProvider::class
    single { WebSearchProvider(androidContext(), get()) } bind SearchProvider::class

    viewModel {
        SearchViewModel(
            providers = getAll(),
            settingsRepository = get(),
            appsRepository = get(),
            recentSearchesRepository = get(),
            usageCounter = get(),
            appLauncher = get(),
            shortcutsSource = get(),
            systemActions = get(),
            extras = get(),
            searchActions = get(),
            shortcutsSearchProvider = get(),
            contactsSearchProvider = get(),
            fileSearchProvider = get(),
        )
    }
}
