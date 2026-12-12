// Koin definitions for the in-app updater (all singletons so check/download state survives navigation).
// Uygulama içi güncelleyicinin Koin tanımları (gezinme boyunca denetim/indirme durumu korunsun diye hepsi tekil).
package com.shurai.ruby.core.update

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val updateModule = module {
    single { UpdateChecker(androidContext()) }
    single { UpdateDownloader(androidContext()) }
    single { UpdateInstaller(androidContext()) }
    single { UpdatePreferences(androidContext()) }
    single { UpdateRepository(get(), get(), get(), get()) }
}
