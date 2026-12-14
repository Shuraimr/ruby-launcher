// Koin DI module for feature:settings.
// feature:settings için Koin bağımlılık modülü.
package com.shurai.ruby.feature.settings.di

import com.shurai.ruby.feature.settings.vm.SettingsViewModel
import com.shurai.ruby.feature.settings.vm.UiStyleViewModel
import com.shurai.ruby.feature.settings.vm.WallpaperStyleViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val settingsModule = module {
    viewModel {
        SettingsViewModel(
            settingsRepository = get(),
            appsRepository = get(),
            homeRepository = get(),
            recentSearchesRepository = get(),
            wallpaperSource = get(),
            systemActions = get(),
            updateRepository = get(),
            backupRepository = get(),
            notificationListenerComponent = get(),
            lockServiceComponent = get(),
        )
    }
    viewModel {
        WallpaperStyleViewModel(
            settingsRepository = get(),
            homeRepository = get(),
            appsRepository = get(),
            wallpaperSource = get(),
        )
    }
    viewModel {
        UiStyleViewModel(
            settingsRepository = get(),
            wallpaperSource = get(),
        )
    }
}
