// Classifies installed apps into RUBY's 7 default folder categories using ApplicationInfo.category
// plus a small fallback table for well-known packages (many Xiaomi/OEM apps return CATEGORY_UNDEFINED).
//
// Kurulu uygulamaları ApplicationInfo.category + bilinen paket eşleme tablosuyla RUBY'nin 7 varsayılan
// klasör kategorisine ayırır (Xiaomi/OEM cihazlarda birçok uygulama CATEGORY_UNDEFINED döner).
package com.shurai.ruby.core.platform

import android.content.pm.ApplicationInfo
import com.shurai.ruby.core.model.AppCategory
import java.util.Locale

/**
 * Pure classification helper mapping Android's [ApplicationInfo.category] and package name to
 * [AppCategory]. Known package hints resolve OEM apps that report [ApplicationInfo.CATEGORY_UNDEFINED].
 *
 * Android [ApplicationInfo.category] ve paket adını [AppCategory]'ye eşleyen saf sınıflandırıcı.
 * Bilinen paket ipuçları [ApplicationInfo.CATEGORY_UNDEFINED] dönen OEM uygulamalarını doğru ayırır.
 */
fun classifyAppCategory(packageName: String, systemCategory: Int): AppCategory {
    when (systemCategory) {
        ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
        ApplicationInfo.CATEGORY_IMAGE,
        ApplicationInfo.CATEGORY_VIDEO,
        -> return AppCategory.PHOTO_VIDEO

        ApplicationInfo.CATEGORY_GAME,
        ApplicationInfo.CATEGORY_AUDIO,
        -> return AppCategory.ENTERTAINMENT

        ApplicationInfo.CATEGORY_MAPS -> return AppCategory.MAPS_TRAVEL
        ApplicationInfo.CATEGORY_NEWS -> return AppCategory.NEWS
    }
    return classifyByPackageName(packageName)
}

internal fun classifyByPackageName(packageName: String): AppCategory {
    val pkg = packageName.lowercase(Locale.ROOT)
    EXACT_PACKAGE_CATEGORIES[pkg]?.let { return it }

    return when {
        SOCIAL_HINTS.any { it in pkg } -> AppCategory.SOCIAL
        ENTERTAINMENT_HINTS.any { it in pkg } -> AppCategory.ENTERTAINMENT
        MAPS_HINTS.any { it in pkg } -> AppCategory.MAPS_TRAVEL
        PRODUCTIVITY_HINTS.any { it in pkg } -> AppCategory.PRODUCTIVITY
        PHOTO_VIDEO_HINTS.any { it in pkg } -> AppCategory.PHOTO_VIDEO
        NEWS_HINTS.any { it in pkg } -> AppCategory.NEWS
        else -> AppCategory.TOOLS
    }
}

private val EXACT_PACKAGE_CATEGORIES: Map<String, AppCategory> = mapOf(
    // Social / Sosyal
    "com.whatsapp" to AppCategory.SOCIAL,
    "com.whatsapp.w4b" to AppCategory.SOCIAL,
    "org.telegram.messenger" to AppCategory.SOCIAL,
    "org.telegram.messenger.web" to AppCategory.SOCIAL,
    "org.thunderdog.challegram" to AppCategory.SOCIAL,
    "com.instagram.android" to AppCategory.SOCIAL,
    "com.twitter.android" to AppCategory.SOCIAL,
    "com.discord" to AppCategory.SOCIAL,
    "org.thoughtcrime.securesms" to AppCategory.SOCIAL,
    "com.zhiliaoapp.musically" to AppCategory.SOCIAL,
    "com.ss.android.ugc.trill" to AppCategory.SOCIAL,
    "com.facebook.katana" to AppCategory.SOCIAL,
    "com.facebook.orca" to AppCategory.SOCIAL,
    "com.snapchat.android" to AppCategory.SOCIAL,
    "com.reddit.frontpage" to AppCategory.SOCIAL,
    "com.linkedin.android" to AppCategory.SOCIAL,
    // Entertainment / Eğlence
    "com.google.android.youtube" to AppCategory.ENTERTAINMENT,
    "com.google.android.apps.youtube.music" to AppCategory.ENTERTAINMENT,
    "com.spotify.music" to AppCategory.ENTERTAINMENT,
    "com.netflix.mediaclient" to AppCategory.ENTERTAINMENT,
    "tv.twitch.android.app" to AppCategory.ENTERTAINMENT,
    "com.disney.disneyplus" to AppCategory.ENTERTAINMENT,
    "com.amazon.avod.thirdpartyclient" to AppCategory.ENTERTAINMENT,
    "com.soundcloud.android" to AppCategory.ENTERTAINMENT,
    // Maps & travel / Haritalar ve seyahat
    "com.google.android.apps.maps" to AppCategory.MAPS_TRAVEL,
    "ru.yandex.yandexnavi" to AppCategory.MAPS_TRAVEL,
    "ru.yandex.yandexmaps" to AppCategory.MAPS_TRAVEL,
    "com.waze" to AppCategory.MAPS_TRAVEL,
    "com.ubercab" to AppCategory.MAPS_TRAVEL,
    "com.booking" to AppCategory.MAPS_TRAVEL,
    "com.airbnb.android" to AppCategory.MAPS_TRAVEL,
    // Productivity / Üretkenlik
    "com.google.android.gm" to AppCategory.PRODUCTIVITY,
    "com.google.android.apps.docs" to AppCategory.PRODUCTIVITY,
    "com.google.android.apps.docs.editors.docs" to AppCategory.PRODUCTIVITY,
    "com.google.android.apps.docs.editors.sheets" to AppCategory.PRODUCTIVITY,
    "com.google.android.apps.docs.editors.slides" to AppCategory.PRODUCTIVITY,
    "notion.id" to AppCategory.PRODUCTIVITY,
    "md.obsidian" to AppCategory.PRODUCTIVITY,
    "com.microsoft.office.outlook" to AppCategory.PRODUCTIVITY,
    "com.microsoft.teams" to AppCategory.PRODUCTIVITY,
    "com.slack" to AppCategory.PRODUCTIVITY,
    "com.google.android.keep" to AppCategory.PRODUCTIVITY,
    "com.google.android.calendar" to AppCategory.PRODUCTIVITY,
    "com.todoist" to AppCategory.PRODUCTIVITY,
    // Photo & video / Fotoğraf ve video
    "com.google.android.apps.photos" to AppCategory.PHOTO_VIDEO,
    "com.google.android.apps.photosgo" to AppCategory.PHOTO_VIDEO,
    "com.android.camera" to AppCategory.PHOTO_VIDEO,
    "com.android.camera2" to AppCategory.PHOTO_VIDEO,
    "com.google.android.googlecamera" to AppCategory.PHOTO_VIDEO,
    "com.sec.android.app.camera" to AppCategory.PHOTO_VIDEO,
    "com.miui.gallery" to AppCategory.PHOTO_VIDEO,
    "com.sec.android.gallery3d" to AppCategory.PHOTO_VIDEO,
    "com.vsco.cam" to AppCategory.PHOTO_VIDEO,
    "com.niksoftware.snapseed" to AppCategory.PHOTO_VIDEO,
    // News / Haberler
    "com.google.android.apps.magazines" to AppCategory.NEWS,
    "flipboard.app" to AppCategory.NEWS,
    "com.medium.reader" to AppCategory.NEWS,
)

private val SOCIAL_HINTS = listOf(
    "whatsapp",
    "telegram",
    "instagram",
    "twitter",
    "discord",
    "signal",
    "tiktok",
)

private val ENTERTAINMENT_HINTS = listOf(
    "youtube",
    "spotify",
    "netflix",
    "twitch",
)

private val MAPS_HINTS = listOf(
    "yandexnavi",
    "yandexmaps",
    "maps",
    "waze",
)

private val PRODUCTIVITY_HINTS = listOf(
    "gmail",
    "notion",
    "obsidian",
    ".docs",
    ".drive",
)

private val PHOTO_VIDEO_HINTS = listOf(
    "camera",
    "gallery",
    "photos",
)

private val NEWS_HINTS = listOf(
    "news",
    "haber",
)
