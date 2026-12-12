// Koin DI module for feature:drawer.
// feature:drawer için Koin bağımlılık modülü.
package com.shurai.ruby.feature.drawer.di

import com.shurai.ruby.feature.drawer.data.UsageCounter
import com.shurai.ruby.feature.drawer.platform.DrawerSystemExtras
import com.shurai.ruby.feature.drawer.vm.DrawerViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val drawerModule = module {
    single { DrawerSystemExtras(androidContext()) }
    single { UsageCounter(androidContext()) }
    viewModel {
        DrawerViewModel(
            appsRepository = get(),
            homeRepository = get(),
            settingsRepository = get(),
            appLauncher = get(),
            shortcutsSource = get(),
            notificationBridge = get(),
            extras = get(),
            usageCounter = get(),
        )
    }
}
