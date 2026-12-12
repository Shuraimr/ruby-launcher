# Görev 02 — Uygulama içi güncelleyici raporu (2026-12-12)

## Oluşturulan ve güncellenen dosyalar

### Yeni modül `core/update`
- `core/update/build.gradle.kts` — `ruby.android.library`, namespace `com.shurai.ruby.core.update`, bağımlılıklar: `androidx.core.ktx`, `kotlinx.coroutines.android`, `androidx.datastore.preferences`, `koin` (bom + android), `junit` (test).
- `core/update/src/main/res/xml/update_paths.xml` — `<cache-path name="updates" path="updates/" />`.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/Version.kt` — Saf Kotlin sürüm ayrıştırıcı/karşılaştırıcı (`v`/`V` öneki, çekirdek sayılar, kararlı > ön sürüm, ön sürümlerde ad + sayısal karşılaştırma, ayrıştırılamayan etiketler `null`).
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateError.kt` — Yerelleştirme için tipli hata modeli.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateChecker.kt` — GitHub Releases API (`per_page=15`, `HttpURLConnection` + `org.json`, 15 sn zaman aşımı, `Dispatchers.IO`), taslak/ön sürüm süzgeci, ilk `.apk` varlığı, SHA-256 önce `digest` (`sha256:<hex>`), yoksa sürüm notlarında APK adının geçtiği satırdan 64 hex; özet yoksa `MissingChecksum` hatasıyla indirmeyi engeller.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateDownloader.kt` — `cacheDir/updates/<ad>.part` indirme, okurken `MessageDigest("SHA-256")`, elle yönlendirme (en çok 5, yalnız `github.com/Shuraimr/ruby-launcher/releases/download/` ve `objects.githubusercontent.com` / `release-assets.githubusercontent.com`), yeni indirmeden önce eski dosyaları siler, coroutine iptalinde soketi kapatıp `.part` dosyasını siler.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateInstaller.kt` — `canRequestPackageInstalls()` false ise `ACTION_MANAGE_UNKNOWN_APP_SOURCES` (`package:` uri) açar ve `NeedsPermission` döner; true ise `FileProvider` (`${packageName}.updates`) + `ACTION_VIEW` + `application/vnd.android.package-archive` + `FLAG_GRANT_READ_URI_PERMISSION` + `FLAG_ACTIVITY_NEW_TASK`.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdatePreferences.kt` — `update` adlı kendi DataStore'u (`includePrerelease` varsayılan `true`, `lastCheckEpochMs`).
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateRepository.kt` — `state: StateFlow<UpdateUiModel>`, `includePrerelease`, 6 saat aralıklı `check(force)`, `download()`, `cancel()`, `install()`, `setIncludePrerelease()`.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateModule.kt` — Koin `updateModule` (`single` tanımları).
- `core/update/src/test/kotlin/com/shurai/ruby/core/update/VersionTest.kt` — `v` öneki, geçersiz etiketler, `beta.10 > beta.9`, `0.1.0 > 0.1.0-beta.9`, sıralama testleri.

### Güncellenen modül `feature/settings`
- `feature/settings/build.gradle.kts` — `implementation(projects.core.update)` eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/di/SettingsModule.kt` — `SettingsViewModel`'e `updateRepository = get()` bağlandı.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/SettingsViewModel.kt` — `updateState` ve `includePrerelease` durumu, güncelleme olayları eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsScreen.kt` — Hakkında kartı (boş kaldığı için) kaldırıldı, yerine "Güncellemeler" kartı eklendi (sürüm + durum + tek düğme / yüzde+İptal, ön sürüm anahtarı, sürüm notu varsa dokununca açılan en çok 8 satırlık "Yenilikler"); açılışta `check(force = false)`.
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml` — EN ve TR metinler eklendi.

## Claude'un yapacağı bağlamalar

### 1. `settings.gradle.kts`
`core` satırına `":core:update"` ekle:
```kotlin
include(":core:model", ":core:designsystem", ":core:data", ":core:platform", ":core:update")
```

### 2. `app/build.gradle.kts`
`dependencies` bloğuna ekle:
```kotlin
implementation(projects.core.update)
```

### 3. `app/src/main/AndroidManifest.xml`
İzinler (`<manifest>` içine — mevcut manifestte `INTERNET` izni de yok, mutlaka eklenmeli):
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
```
`<application>` içine `FileProvider` sağlayıcısı (`${applicationId}.updates` debug'daki `.debug` sonekiyle `context.packageName` üzerinden otomatik eşleşir):
```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.updates"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/update_paths" />
</provider>
```

### 4. `app/src/main/kotlin/com/shurai/ruby/RubyApp.kt`
`updateModule` import et, Koin modüllerine ekle ve açılışta arka planda `check(force = false)` çağır:
```kotlin
import com.shurai.ruby.core.update.UpdateRepository
import com.shurai.ruby.core.update.updateModule

// onCreate içinde:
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
koinApp.koin.get<UpdateRepository>().check(force = false)
```

## Emin olunmayan / derlemede doğrulanacak noktalar
- **Komut çalıştırma kapalı olduğu için derleme ve test yapılmadı**: `:core:update:testDebugUnitTest` (`VersionTest`) ve `:app:assembleDebug` derlenerek doğrulanmalı.
- **Material 3 `CircularProgressIndicator` ve `LinearProgressIndicator` imzaları**: Compose BOM `2026.12.00` ile `LinearProgressIndicator(progress = { Float }, ...)` lambda overload'ı ve `CircularProgressIndicator(..., trackColor = ...)` parametresi kullanıldı; derlemede kontrol edilmeli.
- **GitHub asset `digest` alanı**: GitHub Releases API'nin 2025+ sürümlerinde dönen `sha256:<hex>` biçimine göre ayrıştırıldı; eski/eksik yanıtlarda sürüm notlarındaki APK satırından 64 hex yedek yolu çalışır.
- **İzin dönüşü**: Kullanıcı `ACTION_MANAGE_UNKNOWN_APP_SOURCES` ekranında izni verip Ayarlar'a döndüğünde `Ready(needsInstallPermission = true)` durumu korunur; tekrar "Kur"a basması gerekir (otomatik yeniden tetikleme yapılmadı).
