# Görev 02 — Uygulama içi güncelleyici (2026-12-12)

**Kabuk komutları KAPALI.** Komut çalıştırma, derleme yapma. Yalnızca dosya oku/yaz.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `feature/settings/` (tamamı), `core/data/build.gradle.kts`, `gradle/libs.versions.toml`.
**Dokunma:** `settings.gradle.kts`, `app/` (Claude bağlayacak; gereken manifest/Koin satırlarını raporda yaz), `core/model`, `core/designsystem`, `core/data`, `core/platform`, `build-logic/`. Yeni kütüphane YOK.

## Amaç
RUBY, rubychat gibi kendini GitHub sürümlerinden güncellesin. Depo: `Shuraimr/ruby-launcher`. APK'lar sürüm varlığı (`*.apk`).
Hep aynı anahtarla imzalı olacak, sürüm kodu her sürümde artacak; böylece yeni APK eskisinin üstüne kurulur.

## Yeni modül `core/update` (Android library, Compose YOK)
`core/update/build.gradle.kts`: `ruby.android.library` eklentisi, namespace `com.shurai.ruby.core.update`, bağımlılıklar `libs.androidx.core.ktx`, `libs.kotlinx.coroutines.android`, koin (bom + android), `libs.androidx.datastore.preferences`. Test: junit.

- `Version` (saf Kotlin): `0.1.0`, `0.1.0-beta.3`, `v` önekli etiketleri ayrıştırır; karşılaştırma: çekirdek sayılar, sonra kararlı > ön sürüm, ön sürümlerde ad sonra sayı (sayısal). Ayrıştırılamayan etiket atlanır.
- `UpdateChecker(context)`: `GET https://api.github.com/repos/Shuraimr/ruby-launcher/releases?per_page=15`, başlık `Accept: application/vnd.github+json`, `User-Agent: RUBY-launcher` (kişisel bilgi yok). `HttpURLConnection` + `org.json` (Android'de hazır), `Dispatchers.IO`, 15 sn zaman aşımı. Taslaklar atlanır; `includePrerelease` false ise ön sürümler atlanır. Mevcut sürümden (`packageManager.getPackageInfo(packageName, 0).versionName`) büyük en yeni kaydı ve içindeki ilk `.apk` varlığını seçer. SHA-256: önce varlığın `digest` alanı (`sha256:<hex>`), yoksa sürüm notlarında APK adının geçtiği satırdaki 64 haneli hex. Özet yoksa güncelleme "güvenli değil" sayılır ve indirilmez.
  Sonuç: `sealed UpdateCheckResult { UpToDate, Available(version, notes, apkUrl, apkName, sizeBytes, sha256), Error(reason) }`.
- `UpdateDownloader(context)`: `cacheDir/updates/` altına `<ad>.part` olarak indirir, okurken SHA-256 hesaplar (`MessageDigest`), ilerleme `Flow<DownloadState>` (`Downloading(bytes, total)`, `Verifying`, `Ready(file)`, `Failed(reason)`); iptal coroutine iptaliyle; özet tutmazsa dosya silinir ve `Failed`. Sadece `https://github.com/Shuraimr/ruby-launcher/releases/download/` ile başlayan ve oradan `objects.githubusercontent.com` / `release-assets.githubusercontent.com` yönlendirmesine giden URL'ler kabul edilir (yönlendirmeyi elle izle, en çok 5). Yeni indirmeden önce eski dosyaları sil.
- `UpdateInstaller(context)`: `canRequestPackageInstalls()` false ise `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` (`package:` uri) açar ve `NeedsPermission` döner; değilse `FileProvider` (yetki `${packageName}.updates`) ile `ACTION_VIEW` + `application/vnd.android.package-archive` + `FLAG_GRANT_READ_URI_PERMISSION` + `FLAG_ACTIVITY_NEW_TASK`.
  `core/update/src/main/res/xml/update_paths.xml`: `<cache-path name="updates" path="updates/" />`.
- `UpdatePreferences` (kendi DataStore'u `update`): `includePrerelease` (varsayılan **true**, çünkü 0.x sürümlerin hepsi ön sürüm), `lastCheckEpochMs`.
- `UpdateRepository`: yukarıdakileri birleştirir; `state: StateFlow<UpdateUiModel>` (Idle / Checking / UpToDate / Available / Downloading(%) / Ready / Error), `check(force)`: force değilse son denetimden 6 saat geçmediyse ağa çıkmaz. `download()`, `cancel()`, `install()`.
- `UpdateModule.kt`: Koin `single`'ları.
- Birim test: `VersionTest` (sıralama, `v` öneki, beta.10 > beta.9, 0.1.0 > 0.1.0-beta.9).

## Arayüz: `feature/settings` içinde yeni "Güncellemeler" kartı
- `feature/settings/build.gradle.kts`'e `implementation(projects.core.update)` ekle (yalnız bu satır).
- Ayarlar ekranında Hakkında kartının ÜSTÜNDE "Güncellemeler" kartı: satır 1 "Sürüm 0.1.0" + durum metni (Güncel / Yeni sürüm 0.1.1 / Denetleniyor… / Hata: …); sağda duruma göre tek düğme: "Denetle" → "İndir (12 MB)" → ilerleme (yüzde + İptal) → "Kur". Satır 2 anahtar: "Deneme sürümlerini de al" (includePrerelease). Sürüm notları varsa "Yenilikler" açılır metin (en çok 8 satır, kaydırmasız kırpılır, dokununca açılır).
- Ayarlar açılınca `check(force = false)`.
- Hakkında kartındaki sürüm satırı artık tekrar olur: Hakkında'dan sürüm satırını KALDIR (sürüm yalnız Güncellemeler'de; tekrar yok ilkesi). Hakkında kartı boş kalırsa kartı kaldır.
- Stil var olan kartlarla aynı (token'lar, 44 dp hedefler). Metinler `strings.xml` EN + `values-tr` TR.

## Ana ekran bildirimi
Ana ekranda kart YOK (tekrar ve gürültü). Yeni sürüm bulunduğunda kullanıcı ayarlarda görür; ayrıca `app` başlarken arka planda `check(false)` çağrılacak (Claude bağlar).

## Rapor
`docs/gorevler/02-guncelleyici-rapor.md`: dosyalar, Claude'un yapacağı bağlamalar (settings.gradle include, app bağımlılığı, manifest: `REQUEST_INSTALL_PACKAGES` izni + `FileProvider` sağlayıcısı, Koin modülü, açılışta denetim), emin olunmayan API'ler. Kısa.
