# Görev 05a — Hareket dili: menüler ve alt sayfalar (v0.3.0, 2026-12-12)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls/find/grep/gradle dahil); dosyaları yalnız dosya araçlarınla oku/yaz. Claude derler ve ekran görüntüsü testlerini çalıştırır. Çalışma alanı dışına çıkma.
Önce oku: `CLAUDE.md`, `docs/KARARLAR.md` (v0.3.0 kararları), `core/designsystem/` (özellikle `theme/RubyMotion.kt`, `theme/RubyTheme.kt`, `theme/RubyHaptics.kt`), aşağıda sahibi olduğun dosyalar, `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`.
Yeni kütüphane YOK.

**Aynı anda 05b çalışıyor** (sürükle-bırak, klasörler). Dosya sahipliği kesin:
- **Senin dosyaların:** `core/designsystem/**` (yeni bileşenler), `feature/drawer/.../ui/DrawerAppMenu.kt`, `feature/drawer/.../ui/DrawerHiddenAppsSheet.kt`, `feature/home/.../widget/WidgetPickerSheet.kt`, `feature/settings/.../ui/SettingsComponents.kt` (yalnız `SettingsPickerSheet` ve iletişim kutuları), `feature/search/**` (varsa açılır menü/sayfa), `EkranGoruntusuTest.kt`'e yalnız **yeni test fonksiyonları ekle** (var olanlara dokunma).
- **Dokunma:** `feature/home/ui/*` (HomeMenus, HomeScreen, HomeFloatingPanel), `feature/home/vm/*`, `core/data`, `core/model`, `feature/drawer/ui/DrawerOverlay.kt`, `app/RubyRoot.kt`. Ana ekran menülerini ve klasör kartını 05b senin bileşenlerinle yapacak.

## Neden
Kullanıcı: "menüler bum diye açılıyor, ne animasyon var ne bir şey, çok kaba; rubychat'i örnek al". Telefonda uzun basma menüleri ve alt sayfalar animasyonsuz beliriyor.

## Tasarım: Figma `Bf4YZWhL8XfzEUx6H5ErfY`, pano `190:2028`, kart **G · hareket dili**. Ölçüler (rubychat `tokens.css` ve `gecis.ts`'ten):

| Öğe | Açılış | Kapanış |
|---|---|---|
| Bağlam menüsü | dokunulan noktayı kök alarak ölçek 0.92 → 1 + saydamlık 0 → 1, 180 ms, eğri `cubic(.2,.8,.2,1)` | 130 ms, ölçek 1 → 0.96 + saydamlık → 0, eğri `cubic(.4,0,1,1)` |
| Perde (karartma) | 0 → hedef (varsayılan %50), 180 ms doğrusal | 130 ms |
| Alt sayfa | alttan kayar, 280 ms, eğri `cubic(.05,.7,.1,1)` (yumuşak iniş, taşma yok) | 280×0.65 ms, eğri `cubic(.4,0,1,1)` |
| Alt sayfa sürükleme | tutamaç/başlık alanından parmağa 1:1 bağlı; perde mesafeyle orantılı solar; bırakınca yüksekliğin %30'unu geçtiyse ya da hız > 0.5 px/ms (ve en az 24 dp) ise kapanır, değilse yayla geri oturur | kapanış süresi kalan mesafe/hız ile, 100–200 ms arası |
| Tepki yaylanması | `cubic(.34,1.56,.64,1)` 300 ms (gerekirse) | — |

Hepsi `RubyTheme.motion`'dan geçer: animasyon hızı ayarı (×0.6) ve kapalıyken / sistem ölçeği 0 iken **anında**.

## Yapılacaklar

1. **`RubyMotion`'a token'lar:** `MENU = 180`, `CIKIS = 130`, `SAYFA = 280`, `POP = 300`; eğriler `EaseCikis = CubicBezierEasing(.2f,.8f,.2f,1f)`, `EaseGiris = (.4,0,1,1)`, `EaseAc = (.05,.7,.1,1)`, `EaseYay = (.34,1.56,.64,1)`; yardımcılar `menuEnter/menuExit/sheetEnter/sheetExit` (hız çarpanıyla).
2. **Ortak bileşenler** (`core/designsystem/component/`, paket `com.shurai.ruby.core.designsystem.component`). **İmzalar aynen bu olmalı, 05b bunları çağıracak:**
   ```kotlin
   /** Keeps the last non-null value so content can animate out after state becomes null. */
   @Composable fun <T : Any> rememberRetained(value: T?): T?

   @Composable fun RubyScrim(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, alpha: Float = 0.5f)

   /** Popup content that scales/fades from [transformOrigin]; stays composed until the exit animation ends. */
   @Composable fun RubyAnimatedPopup(
       visible: Boolean,
       transformOrigin: TransformOrigin,
       modifier: Modifier = Modifier,
       onExitFinished: () -> Unit = {},
       content: @Composable () -> Unit,
   )

   /** Bottom sheet: slides up, drag-to-dismiss from the handle/header area, scrim included, system back closes. */
   @Composable fun RubyBottomSheet(
       visible: Boolean,
       onDismissRequest: () -> Unit,
       modifier: Modifier = Modifier,
       scrimAlpha: Float = 0.5f,
       dragHandle: Boolean = true,
       content: @Composable ColumnScope.() -> Unit,
   )
   ```
   - Animasyonlar `graphicsLayer` ile (yeniden çizim yok, yeniden düzen yok); `Animatable` kullan, `AnimatedVisibility` gerekmez.
   - `RubyBottomSheet`: üst köşeler 28 dp, `yuzey1`, tutamaç 32×4 dp `kenar`; içerik kendi içinde kayarken sürükleme yalnız içerik en üstteyken başlar (nestedScroll); `BackHandler` ile kapanır; gezinme çubuğu boşluğu içeride.
   - Kapanırken dokunma alınmaz (ikinci tıklama tetiklenmez).
3. **Geçir:** `DrawerAppMenu` (uzun basma menüsü: dokunulan simgenin merkezini kök al), `DrawerHiddenAppsSheet` → `RubyBottomSheet`, `WidgetPickerSheet` → `RubyBottomSheet`, `SettingsPickerSheet` → `RubyBottomSheet`, ayarlardaki onay iletişim kutuları (yedek geri yükleme vb.) → perde + `RubyAnimatedPopup` (merkez kök), `feature/search`'te açılır bir menü/sayfa varsa aynısı. Var olan "durum null olunca hemen yok et" desenini `rememberRetained` + `visible` ile değiştir ki kapanış animasyonu oynasın.
4. Menü içi satırlara basınca 120 ms `yuzey3` vurgu (ripple yerine nötr dolgu da olur, tutarlı olsun), dokunma hedefi ≥ 44 dp.

## Test (zorunlu)
`EkranGoruntusuTest.kt`'e yeni fonksiyonlar: `40-menu-acilis-yarim.png` (açılışın ortası: ölçek ~0.96, saydamlık ~0.5 — `mainClock` ile ilerletilmiş ya da bileşene `progress` parametresi verilmiş durumsuz iç fonksiyonla), `41-alt-sayfa.png` (widget ekle sayfası, açık), `42-alt-sayfa-surukleniyor.png` (%40 aşağı çekilmiş, perde solmuş). Robolectric'te animasyon için durumsuz bir `progress: Float` parametreli iç Composable yazman test edilebilirliği kolaylaştırır.

## Kurallar
Yorumlar önce İngilizce sonra Türkçe ("neden"). Renkler yalnız `RubyTheme.colors`. Boşta sürekli animasyon yok. Taşma yok.

## Rapor
`docs/gorevler/05a-rapor.md`: değişen dosyalar, imzalar (05b ile uyum), emin olmadığın API'ler, Claude'un yapacakları. Kısa.
