// UiStyleViewModel: drives the UI Style settings screen (I1–I3) and persists all surface,
// border, blur, shadow, corner, color, overlay and motion tokens to SettingsRepository.
//
// UiStyleViewModel: Arayüz stili ayar sayfasını (I1–I3) yönetir; tüm yüzey, kenarlık, bulanıklık,
// gölge, köşe, renk, katman ve hareket ayarlarını SettingsRepository'ye kaydeder.
package com.shurai.ruby.feature.settings.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.platform.WallpaperSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class UiStyleUiState(
    val settings: Settings = Settings(),
    val systemWallpaperColors: SystemWallpaperColors = SystemWallpaperColors(),
)

sealed interface UiStyleEvent {
    data class SetUiStyle(val style: UiStyle) : UiStyleEvent
    data class SetDensity(val density: UiDensity) : UiStyleEvent
    data class SetSurfaceOpacity(val percent: Int) : UiStyleEvent
    data class SetForegroundLayersEnabled(val enabled: Boolean) : UiStyleEvent
    data class SetForegroundOpacity(val percent: Int) : UiStyleEvent
    data class SetLayerOutline(val enabled: Boolean) : UiStyleEvent
    data class SetBorderEnabled(val enabled: Boolean) : UiStyleEvent
    data class SetBorderColor(val color: UiBorderColor) : UiStyleEvent
    data class SetBorderWidthDp(val widthDp: Float) : UiStyleEvent
    data class SetBackgroundBlurEnabled(val enabled: Boolean) : UiStyleEvent
    data class SetBackgroundBlur(val strength: Int) : UiStyleEvent
    data class SetShadowEnabled(val enabled: Boolean) : UiStyleEvent
    data class SetShadowStrength(val strength: Int) : UiStyleEvent
    data class SetShadowDirection(val direction: ShadowDirection) : UiStyleEvent
    data class SetCornerStyle(val style: CornerStyle) : UiStyleEvent
    data class SetCornerStrength(val strength: Int) : UiStyleEvent
    data class SetIconCornerPercent(val percent: Int) : UiStyleEvent
    data class SetButtonColor(val role: ButtonColorRole) : UiStyleEvent
    data class SetContainerSaturation(val percent: Int) : UiStyleEvent
    data class SetMenuOpacity(val percent: Int) : UiStyleEvent
    data class SetSheetOpacity(val percent: Int) : UiStyleEvent
    data class SetScrimEnabled(val enabled: Boolean) : UiStyleEvent
    data class SetScrimAmount(val percent: Int) : UiStyleEvent
    data class SetAnimationSpeed(val speed: AnimationSpeed) : UiStyleEvent
    data object ResetDefaults : UiStyleEvent
}

class UiStyleViewModel(
    private val settingsRepository: SettingsRepository,
    wallpaperSource: WallpaperSource,
) : ViewModel() {

    val uiState: StateFlow<UiStyleUiState> = combine(
        settingsRepository.settings,
        wallpaperSource.colors,
    ) { settings, wallpaperColors ->
        UiStyleUiState(
            settings = settings,
            systemWallpaperColors = wallpaperColors,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiStyleUiState(),
    )

    fun onEvent(event: UiStyleEvent) {
        viewModelScope.launch {
            when (event) {
                is UiStyleEvent.SetUiStyle -> settingsRepository.setUiStyle(event.style)
                is UiStyleEvent.SetDensity -> settingsRepository.setDensity(event.density)
                is UiStyleEvent.SetSurfaceOpacity -> settingsRepository.setSurfaceOpacity(event.percent)
                is UiStyleEvent.SetForegroundLayersEnabled -> settingsRepository.setForegroundLayersEnabled(event.enabled)
                is UiStyleEvent.SetForegroundOpacity -> settingsRepository.setForegroundOpacity(event.percent)
                is UiStyleEvent.SetLayerOutline -> settingsRepository.setLayerOutline(event.enabled)
                is UiStyleEvent.SetBorderEnabled -> settingsRepository.setBorderEnabled(event.enabled)
                is UiStyleEvent.SetBorderColor -> settingsRepository.setBorderColor(event.color)
                is UiStyleEvent.SetBorderWidthDp -> settingsRepository.setBorderWidthDp(event.widthDp)
                is UiStyleEvent.SetBackgroundBlurEnabled -> settingsRepository.setBackgroundBlurEnabled(event.enabled)
                is UiStyleEvent.SetBackgroundBlur -> settingsRepository.setBackgroundBlur(event.strength)
                is UiStyleEvent.SetShadowEnabled -> settingsRepository.setShadowEnabled(event.enabled)
                is UiStyleEvent.SetShadowStrength -> settingsRepository.setShadowStrength(event.strength)
                is UiStyleEvent.SetShadowDirection -> settingsRepository.setShadowDirection(event.direction)
                is UiStyleEvent.SetCornerStyle -> settingsRepository.setCornerStyle(event.style)
                is UiStyleEvent.SetCornerStrength -> settingsRepository.setCornerStrength(event.strength)
                is UiStyleEvent.SetIconCornerPercent -> settingsRepository.setIconCornerAndRoundShape(event.percent)
                is UiStyleEvent.SetButtonColor -> settingsRepository.setButtonColor(event.role)
                is UiStyleEvent.SetContainerSaturation -> settingsRepository.setContainerSaturation(event.percent)
                is UiStyleEvent.SetMenuOpacity -> settingsRepository.setMenuOpacity(event.percent)
                is UiStyleEvent.SetSheetOpacity -> settingsRepository.setSheetOpacity(event.percent)
                is UiStyleEvent.SetScrimEnabled -> settingsRepository.setScrimEnabled(event.enabled)
                is UiStyleEvent.SetScrimAmount -> settingsRepository.setScrimAmount(event.percent)
                is UiStyleEvent.SetAnimationSpeed -> settingsRepository.setAnimationSpeed(event.speed)
                UiStyleEvent.ResetDefaults -> settingsRepository.resetUiStyleDefaults()
            }
        }
    }
}
