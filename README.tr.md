<p align="center"><a href="README.md">English</a> · <b>Türkçe</b></p>

# RUBY

RUBY, Android 12 ve üstü için Kotlin ve Jetpack Compose ile yazılmış bir ana ekran uygulamasıdır (launcher). Hızlı, sakin ve sade olmayı hedefler: altta dock ile aramayı taşıyan tek bir yüzen panel, A–Z uygulama çekmecesi ve uygulamalarla web'de birleşik arama.

[rubyyard](https://github.com/Shuraimr/rubyyard) ailesinin parçasıdır ve [rubychat](https://github.com/Shuraimr/rubychat) ile aynı tasarım dilini paylaşır.

> **Erken geliştirme.** Henüz sürüm yok. İlk deneme sürümü (v0.1) Releases sayfasında çıkacak.

## Derleme

Geliştirme kabuğu `flake.nix` içinde (JDK 21, Android SDK, Gradle).

```bash
nix develop
./gradlew :app:assembleDebug
```

## Lisans

GPL-3.0. Bkz. [LICENSE](LICENSE).
