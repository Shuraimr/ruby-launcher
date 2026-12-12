// Koin definitions for the platform wrappers (all singletons: they hold caches and callbacks).
// Platform sarmalayıcılarının Koin tanımları (hepsi tekil: önbellek ve geri çağrı tutarlar).
package com.shurai.ruby.core.platform

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val platformModule = module {
    single { AppsSource(androidContext()) }
    single { IconProvider(androidContext()) }
    single { ShortcutsSource(androidContext()) }
    single { AppLauncher(androidContext()) }
    single { SystemActions(androidContext()) }
    single { WallpaperSource(androidContext()) }
    single { DefaultAppsResolver(androidContext()) }
}
