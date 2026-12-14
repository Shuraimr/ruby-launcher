// Koin DI module for feature:home.
// feature:home için Koin bağımlılık modülü.
package com.shurai.ruby.feature.home.di

import com.shurai.ruby.feature.home.platform.HomeAtAGlanceSource
import com.shurai.ruby.feature.home.vm.HomeViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val homeModule = module {
    single { HomeAtAGlanceSource(androidContext()) }
    viewModel {
        HomeViewModel(
            homeRepository = get(),
            appsRepository = get(),
            settingsRepository = get(),
            usageCounter = get(),
            ownPackageName = androidContext().packageName,
            appLauncher = get(),
            shortcutsSource = get(),
            systemActions = get(),
            lockActionBridge = get(),
            notificationBridge = get(),
            atAGlanceSource = get(),
            extras = get(),
            musicSource = get(),
            calendarSource = get(),
            clockSource = get(),
            batterySource = get(),
            quickSource = get(),
            contactsSource = get(),
            weatherSource = get(),
            photoSource = get(),
            timerSource = get(),
            storageSource = get(),
        )
    }
}
