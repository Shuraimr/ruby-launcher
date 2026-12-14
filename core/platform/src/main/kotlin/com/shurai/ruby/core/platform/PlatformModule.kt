// Koin definitions for the platform wrappers (all singletons: they hold caches and callbacks).
// Platform sarmalayıcılarının Koin tanımları (hepsi tekil: önbellek ve geri çağrı tutarlar).
package com.shurai.ruby.core.platform

import com.shurai.ruby.core.platform.widget.BatteryWidgetSource
import com.shurai.ruby.core.platform.widget.CalendarWidgetSource
import com.shurai.ruby.core.platform.widget.ClockWidgetSource
import com.shurai.ruby.core.platform.widget.ContactsWidgetSource
import com.shurai.ruby.core.platform.widget.MusicWidgetSource
import com.shurai.ruby.core.platform.widget.NotificationBridge
import com.shurai.ruby.core.platform.widget.PhotoWidgetSource
import com.shurai.ruby.core.platform.widget.QuickWidgetSource
import com.shurai.ruby.core.platform.widget.StorageWidgetSource
import com.shurai.ruby.core.platform.widget.TimerWidgetSource
import com.shurai.ruby.core.platform.widget.WeatherWidgetSource
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val platformModule = module {
    single { AppsSource(androidContext()) }
    single { IconProvider(androidContext()) }
    single { ShortcutsSource(androidContext()) }
    single { AppLauncher(androidContext()) }
    single { SystemActions(androidContext()) }
    single { AppSystemExtras(androidContext()) }
    single { LockActionBridge() }
    single { WallpaperSource(androidContext()) }
    single { DefaultAppsResolver(androidContext()) }

    // Widget data sources (each only listens while subscribed via WhileSubscribed(5000)).
    // Widget veri kaynakları (her biri yalnız abonesi varken WhileSubscribed(5000) ile dinler).
    single { NotificationBridge() }
    single { MusicWidgetSource(androidContext(), get()) }
    single { CalendarWidgetSource(androidContext()) }
    single { ClockWidgetSource(androidContext()) }
    single { BatteryWidgetSource(androidContext()) }
    single { QuickWidgetSource(androidContext()) }
    single { ContactsWidgetSource(androidContext(), get()) }
    single { WeatherWidgetSource(androidContext()) }
    single { PhotoWidgetSource(androidContext()) }
    single { TimerWidgetSource(androidContext()) }
    single { StorageWidgetSource(androidContext()) }
}
