// Koin DI module for feature:search; binds each SearchProvider so getAll<SearchProvider>() picks them up.
// feature:search için Koin bağımlılık modülü; her SearchProvider bağlanır, getAll<SearchProvider>() hepsini alır.
package com.shurai.ruby.feature.search.di

import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.feature.search.provider.AppSearchProvider
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.WebSearchProvider
import com.shurai.ruby.feature.search.vm.SearchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val searchModule = module {
    single { AppSearchProvider(get<AppsRepository>().visibleApps) } bind SearchProvider::class
    single { WebSearchProvider() } bind SearchProvider::class

    viewModel {
        SearchViewModel(
            providers = getAll(),
            settingsRepository = get(),
            appLauncher = get(),
            systemActions = get(),
        )
    }
}
