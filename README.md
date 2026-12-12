<p align="center"><b>English</b> · <a href="README.tr.md">Türkçe</a></p>

# RUBY

RUBY is a home screen (launcher) for Android 12 and newer, written in Kotlin with Jetpack Compose. It aims to be fast, quiet and simple: one floating panel at the bottom with your dock and search, an A–Z app drawer, and unified search across apps and the web.

It is part of the [rubyyard](https://github.com/Shuraimr/rubyyard) family and shares its design language with [rubychat](https://github.com/Shuraimr/rubychat).

> **Early development.** There is no release yet. The first test build (v0.1) will appear on the Releases page.

## Building

The development shell is defined in `flake.nix` (JDK 21, Android SDK, Gradle).

```bash
nix develop
./gradlew :app:assembleDebug
```

## License

GPL-3.0. See [LICENSE](LICENSE).
