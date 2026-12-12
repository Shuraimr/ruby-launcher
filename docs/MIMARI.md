# RUBY Launcher — mimari

Kararların gerekçesi `docs/KARARLAR.md`'de. Bu dosya yapıyı anlatır. Yapı değişince güncelle.

## Yığın

| Katman | Seçim |
|---|---|
| Dil | Kotlin 2.x (K2), Coroutines + Flow |
| Arayüz | Jetpack Compose, Material 3 Expressive, dinamik renk |
| Gezinme | Navigation 3 |
| Durum | ViewModel + `StateFlow<UiState>` + tek yönlü olaylar (UDF/MVI) |
| DI | Koin |
| Veri | Room (KSP), DataStore |
| Görsel | Coil 3 |
| Derleme | Gradle Kotlin DSL, `gradle/libs.versions.toml`, `build-logic/` convention plugin'leri, R8 |
| Hız | Baseline Profiles, Macrobenchmark (`:benchmark`) |
| Test | JUnit + Turbine (akışlar), Roborazzi (ekran görüntüsü testleri) |
| Kod kalitesi | Android lint, ktlint |
| SDK | minSdk 31, target/compile 36, JDK 21 |

## Modüller

```
app/                 Birleştirme: MainActivity (HOME intent), Koin kökü, Navigation 3 grafiği
core/model           Saf Kotlin veri tipleri (Android bağımlılığı yok)
core/designsystem    RUBY token'ları, tema, ortak Compose bileşenleri
core/data            Room, DataStore, repository'ler
core/platform        Sistem API sarmalayıcıları (aşağıda)
feature/home         Ana ekran ızgarası, sayfalar, sürükle bırak, dock
feature/drawer       Uygulama çekmecesi, kategoriler, gizli uygulamalar
feature/search       Birleşik arama + SearchProvider arayüzü
feature/widgets      Widget seçici, yerleştirme, boyutlandırma
feature/settings     Ayarlar
feature/gestures     Hareketler (çift dokun, aşağı/yukarı kaydır)
benchmark/           Macrobenchmark + Baseline Profile üretici
build-logic/         Convention plugin'leri (android-library, compose, feature)
```

### Bağımlılık kuralları

- `feature:*` modülleri birbirine bağlanmaz. Yalnızca `core:*` modüllerine bağlanır.
- `core:model` hiçbir şeye bağlanmaz. `core:data` ve `core:platform` → `core:model`.
- `app` her şeyi görür ve bir özelliği diğerine yalnızca gezinme ile bağlar.
- Yeni özellik yeni bir `feature:*` modülüdür. Ortak ihtiyaç `core`'a iner.

## Katmanlar (her feature içinde)

```
ui/        Compose ekranı: UiState'i çizer, olayı ViewModel'e iletir
           (ekran durum tutmaz)
vm/        ViewModel: olay → repository çağrısı → yeni UiState
```

Veri akışı tek yönlüdür: `Platform/DB → Repository (Flow) → ViewModel (StateFlow) → Compose`.

## core:platform: sistem API'leri

| Sarmalayıcı | Android API'si | İşi |
|---|---|---|
| `AppsSource` | `LauncherApps` (+ callback) | Uygulama listesi, kurulma/kaldırılma, iş profili, Private Space |
| `ShortcutsSource` | `LauncherApps.getShortcuts` | Uzun bas menüsündeki kısayollar, sabitlenmiş kısayollar |
| `IconProvider` | `PackageManager`, adaptive/monochrome icon | Simge yükleme, temalı simgeler, simge paketleri (ADW/Nova biçimi) |
| `WidgetHost` | `AppWidgetHost`, `AppWidgetManager` | Widget bağlama, yapılandırma, boyutlar |
| `WallpaperSource` | `WallpaperManager`, `WallpaperColors` | Duvar kâğıdı renkleri, kaydırma ofseti |
| `BadgeSource` | `NotificationListenerService` | Bildirim rozetleri (izinle) |
| `UsageSource` | `UsageStatsManager` | Kullanıma göre öneri (izinle) |
| `LockAction` | `AccessibilityService` | Çift dokunup kilitleme (izinle) |
| `DefaultHome` | `RoleManager` (`ROLE_HOME`) | Varsayılan launcher yapma akışı |

İzin gerektiren her özellik izin yokken düzgün biçimde kapanır ve ayarlarda izin akışı sunar.

## Arama

```kotlin
interface SearchProvider {
    val id: String
    fun search(query: String): Flow<List<SearchResult>>
}
```

İlk sağlayıcılar: uygulamalar (bellekte bulanık eşleşme), kısayollar, ayarlar, kişiler (izinle), web. Sonuçlar birleştirilip puana göre sıralanır. İleride eklenecekler: rubychat/rubyyard, dış eklentiler (AIDL ya da `ContentProvider` sözleşmesi).

## Hız hedefleri

- Ana ekran tuşundan ilk kareye kadar ≤ 100 ms (sıcak).
- Çekmece kaydırmasında kare kaybı yok (120 Hz).
- Boşta sürekli animasyon yok (rubychat dersi: boşta çizim takılma yapıyordu).
- Simgeler önbellekten gelir, ana iş parçacığında disk ya da `PackageManager` çağrısı yapılmaz.
