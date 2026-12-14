// Application entry point: starts Koin with all core and feature DI modules.
// Uygulama giriş noktası: tüm core ve özellik Koin bağımlılık modüllerini başlatır.
package com.shurai.ruby

import android.app.Application
import android.content.ComponentName
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.data.dataModule
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.platform.LockServiceComponent
import com.shurai.ruby.core.platform.platformModule
import com.shurai.ruby.core.platform.widget.NotificationListenerComponent
import com.shurai.ruby.core.update.UpdateRepository
import com.shurai.ruby.core.update.updateModule
import com.shurai.ruby.feature.drawer.di.drawerModule
import com.shurai.ruby.feature.home.di.homeModule
import com.shurai.ruby.feature.search.di.searchModule
import com.shurai.ruby.feature.settings.di.settingsModule
import kotlinx.coroutines.flow.first
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

private val appModule = module {
    single<AppIconLoader> { PlatformAppIconLoader(get()) }
    single { NotificationListenerComponent(ComponentName(androidContext(), RubyNotificationListener::class.java)) }
    single { LockServiceComponent(ComponentName(androidContext(), RubyLockService::class.java)) }
}

class RubyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val koinApp = startKoin {
            androidContext(this@RubyApp)
            modules(
                platformModule,
                dataModule,
                updateModule,
                homeModule,
                drawerModule,
                searchModule,
                settingsModule,
                appModule,
            )
        }
        // Gate GitHub Releases checks behind the H5 Privacy toggle before scheduling startup check.
        // Açılış güncelleme denetimini H5 Gizlilik anahtarına bağla.
        val settingsRepo = koinApp.koin.get<SettingsRepository>()
        val updateRepo = koinApp.koin.get<UpdateRepository>()
        updateRepo.setNetworkGate { settingsRepo.settings.first().networkUpdatesEnabled }
        updateRepo.check(force = false)
    }
}
