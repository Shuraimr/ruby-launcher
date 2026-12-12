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

    // Always open the system "Home app" picker: the role request returns silently when RUBY already holds the
    // role, which left the user stuck with no way back to their own launcher from inside RUBY.
    // Her zaman sistemin "Ana ekran uygulaması" seçicisini aç: RUBY zaten varsayılansa rol isteği sessizce
    // dönüyordu ve kullanıcı RUBY'nin içinden kendi launcher'ına geri dönemiyordu.
    private fun requestDefaultHome() {
        val opened = runCatching { defaultHomeLauncher.launch(systemActions.homeSettingsIntent()) }.isSuccess
        if (!opened) {
            systemActions.defaultHomeRequestIntent()?.let { intent ->
                runCatching { defaultHomeLauncher.launch(intent) }
            }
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
