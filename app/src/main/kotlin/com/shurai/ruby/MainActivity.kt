// MainActivity: launcher HOME entry point, edge-to-edge system bars, RoleManager launcher and home-button resets.
// MainActivity: başlatıcı HOME giriş noktası, kenardan kenara sistem çubukları, RoleManager ve ana ekran tuşu sıfırlaması.
package com.shurai.ruby

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.shurai.ruby.core.platform.SystemActions
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val systemActions: SystemActions by inject()

    private var homeResetSignal by mutableIntStateOf(0)
    private var refreshSystemSignal by mutableIntStateOf(0)

    private val defaultHomeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshSystemSignal++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            RubyRoot(
                homeResetSignal = homeResetSignal,
                refreshSystemSignal = refreshSystemSignal,
                onRequestDefaultHome = ::requestDefaultHome,
                onDarkThemeChanged = ::applySystemBarStyle,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home button pressed while RUBY is already active: collapse overlays and return to Home.
        // RUBY zaten açıkken ana ekran tuşuna basıldı: katmanları kapat ve ana ekrana dön.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeResetSignal++
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSystemSignal++
    }

    private fun requestDefaultHome() {
        val roleIntent = systemActions.defaultHomeRequestIntent()
        val launched = roleIntent != null && runCatching { defaultHomeLauncher.launch(roleIntent) }.isSuccess
        if (!launched) {
            runCatching { defaultHomeLauncher.launch(systemActions.homeSettingsIntent()) }
        }
    }

    private fun applySystemBarStyle(isDark: Boolean) {
        val style = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
