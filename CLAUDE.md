# RUBY Launcher — proje rehberi

Kotlin + Jetpack Compose ile yazılmış Android launcher. Kararlar `docs/KARARLAR.md`, yapı `docs/MIMARI.md`, yapılacaklar `CHECKLIST.md`, görev brifleri `docs/gorevler/`.

## Korkuluklar
- Yeni kütüphane = önce kullanıcıya sor (sürümler `gradle/libs.versions.toml`). Lisans GPL-3.0 ile uyumlu olmalı.
- `feature:*` modülleri birbirini görmez; ortak ihtiyaç `core:*`'a iner.
- Renk yalnızca tema token'larından (`core:designsystem`, Figma `Renk` değişkenleriyle aynı adlar). Sabit renk yok.
- Ana iş parçacığında `PackageManager`/`LauncherApps`/disk çağrısı yok.
- Kod yorumları önce İngilizce, sonra Türkçe ve "neden"i anlatır. Arayüz metinleri `strings.xml` (varsayılan İngilizce, `values-tr` Türkçe).

## Derleme ve telefon
- Kabuk: `nix develop`. Derleme kullanıcının onayıyla başlar: `nice -n 19 ionice -c3 ./gradlew :app:assembleDebug`, aynı anda tek derleme.
- Makine 7,7 GB RAM; Gradle sınırları `gradle.properties` içinde.
- **`adb install`, `adb kill-server`, `adb reconnect` YASAK** (PC interneti telefonun USB paylaşımından gelir). APK yerel http sunucusundan telefona indirilir.

## Çalışma
- Yeni ekran: önce Figma (`0uLL0I6jKKZy6IdRjMD0bH`), onay, sonra kod.
- Büyük kodlama agy ile (iskelet Opus, sonrası Neon); tasarım, brif ve doğrulama Claude'da.
- Kullanıcıya raporlar kısa: Yapıldı / Sırada / Senden.
