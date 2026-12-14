// Shared migration logic for icon style, icon shape/corners and UI corners.
// Why shared: both DataStore (SettingsRepository) and JSON backups (BackupRepository) must migrate
// pre-06a preferences (themedIcons, CIRCLE/ROUNDED_SQUARE) with identical rules.
//
// Simge stili, simge şekli/köşesi ve arayüz köşeleri için ortak taşıma mantığı.
// Neden ortak: hem DataStore (SettingsRepository) hem JSON yedekleri (BackupRepository) 06a öncesi
// tercihleri (themedIcons, CIRCLE/ROUNDED_SQUARE) aynı kuralla taşımalı.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import kotlin.math.roundToInt

internal object SettingsMigration {

    private const val LEGACY_SHAPE_CIRCLE = "CIRCLE"
    private const val LEGACY_SHAPE_ROUNDED_SQUARE = "ROUNDED_SQUARE"
    private const val LEGACY_CORNER_CIRCLE = 50
    private const val LEGACY_CORNER_ROUNDED_SQUARE = 26

    /**
     * Resolves [IconStyle] from the new key if present, or falls back to legacy `themedIcons`:
     * `false` -> ORIGINAL, otherwise DEPTH. Unknown non-null values fall back to DEPTH.
     *
     * Yeni anahtar varsa ondan [IconStyle] çözer; yoksa eski `themedIcons`'tan türetir:
     * `false` -> ORIGINAL, aksi halde DEPTH. Bilinmeyen değerler DEPTH'e düşer.
     */
    fun resolveIconStyle(rawStyle: String?, legacyThemedIcons: Boolean?): IconStyle {
        if (rawStyle != null) {
            return IconStyle.entries.firstOrNull { it.name == rawStyle } ?: IconStyle.DEPTH
        }
        return if (legacyThemedIcons == false) IconStyle.ORIGINAL else IconStyle.DEPTH
    }

    /**
     * Resolves [IconShape] and `iconCornerPercent` (clamped 0..50). When the new corner key is
     * missing, legacy shapes keep their visual radius: CIRCLE -> ROUNDED + 50,
     * ROUNDED_SQUARE -> ROUNDED + 26, TEARDROP -> TEARDROP + default (32).
     *
     * [IconShape] ve `iconCornerPercent` (0..50 sınırlı) değerlerini çözer. Yeni köşe anahtarı
     * yoksa eski şekiller görsel köşesini korur: CIRCLE -> ROUNDED + 50,
     * ROUNDED_SQUARE -> ROUNDED + 26, TEARDROP -> TEARDROP + varsayılan (32).
     */
    fun resolveIconShapeAndCorner(
        rawShape: String?,
        rawCornerPercent: Int?,
    ): Pair<IconShape, Int> {
        val shape = when (rawShape) {
            IconShape.ROUNDED.name, LEGACY_SHAPE_CIRCLE, LEGACY_SHAPE_ROUNDED_SQUARE -> IconShape.ROUNDED
            IconShape.TEARDROP.name -> IconShape.TEARDROP
            else -> IconShape.ROUNDED
        }
        val corner = if (rawCornerPercent != null) {
            rawCornerPercent.coerceIn(Settings.MIN_ICON_CORNER_PERCENT, Settings.MAX_ICON_CORNER_PERCENT)
        } else {
            when (rawShape) {
                LEGACY_SHAPE_CIRCLE -> LEGACY_CORNER_CIRCLE
                LEGACY_SHAPE_ROUNDED_SQUARE -> LEGACY_CORNER_ROUNDED_SQUARE
                else -> Settings.DEFAULT_ICON_CORNER_PERCENT
            }
        }
        return shape to corner
    }

    /**
     * Converts legacy `uiCornerPercent` (0..100, where 100 was the default Material scale) into
     * `cornerStrength` (0..100, where 50 is the default Material scale and >50 rounds further).
     *
     * Eski `uiCornerPercent` değerini (0..100; 100 = varsayılan Material) yeni `cornerStrength`
     * ölçeğine (0..100; 50 = varsayılan Material, >50 daha yuvarlak) çevirir.
     */
    fun migrateUiCornerPercentToStrength(legacyUiCornerPercent: Int): Int {
        val clamped = legacyUiCornerPercent.coerceIn(0, 100)
        return (clamped / 2f).roundToInt().coerceIn(
            Settings.MIN_CORNER_STRENGTH,
            Settings.DEFAULT_CORNER_STRENGTH,
        )
    }

    /**
     * Resolves `cornerStrength` from the new key if present, otherwise migrates legacy
     * `uiCornerPercent` so existing users keep the exact same corner radii after updating.
     *
     * Yeni anahtar varsa `cornerStrength` değerini döner; yoksa mevcut kullanıcıların köşe
     * yarıçapı değişmesin diye eski `uiCornerPercent` değerini taşır.
     */
    fun resolveCornerStrength(rawCornerStrength: Int?, legacyUiCornerPercent: Int?): Int {
        if (rawCornerStrength != null) {
            return rawCornerStrength.coerceIn(Settings.MIN_CORNER_STRENGTH, Settings.MAX_CORNER_STRENGTH)
        }
        if (legacyUiCornerPercent != null) {
            return migrateUiCornerPercentToStrength(legacyUiCornerPercent)
        }
        return Settings.DEFAULT_CORNER_STRENGTH
    }

    /**
     * Resolves the ordered list of search providers: keeps valid persisted order, drops unknown or
     * duplicate IDs, and appends any newly introduced providers (e.g. "files") in default order.
     *
     * Sıralı arama sağlayıcı listesini çözer: geçerli kayıtlı sırayı korur, bilinmeyen veya
     * tekrarlı kimlikleri atar ve sonradan eklenenleri (ör. "files") varsayılan sırada ekler.
     */
    fun resolveSearchProviderOrder(rawOrder: List<String>?): List<String> {
        if (rawOrder.isNullOrEmpty()) return SearchProviderIds.DEFAULT_ORDER
        val valid = SearchProviderIds.ALL.toSet()
        val result = ArrayList<String>(SearchProviderIds.DEFAULT_ORDER.size)
        for (id in rawOrder) {
            val trimmed = id.trim()
            if (trimmed in valid && trimmed !in result) {
                result.add(trimmed)
            }
        }
        for (defaultId in SearchProviderIds.DEFAULT_ORDER) {
            if (defaultId !in result) {
                result.add(defaultId)
            }
        }
        return result
    }
}
