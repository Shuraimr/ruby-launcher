// Koin definitions for persistence and repositories (singletons, one app-wide coroutine scope).
// Kalıcılık ve repository'lerin Koin tanımları (tekiller, uygulama çapında tek coroutine kapsamı).
package com.shurai.ruby.core.data

import com.shurai.ruby.core.data.db.RubyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dataModule = module {
    // Lives as long as the process: repositories keep syncing while the UI comes and goes.
    // Süreç boyunca yaşar: arayüz gidip gelirken repository'ler eşlemeye devam eder.
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { RubyDatabase.create(androidContext()) }
    single { SettingsRepository(androidContext()) }
    single { RecentSearchesRepository(androidContext()) }
    single { UsageCounter(androidContext()) }
    single { AppsRepository(get(), get(), get()) }
    single { HomeRepository(androidContext(), get(), get(), get(), get(), get()) }
    single { BackupRepository(androidContext(), get(), get(), get()) }
}
