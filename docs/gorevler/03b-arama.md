# Görev 03b — Arama: Android'in sunduklarıyla (v0.1.1, 2026-12-12)

**Kabuk komutları KAPALI.** Komut çalıştırma, derleme yapma. Yalnızca dosya oku/yaz.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `feature/search/` (tamamı), `core/model`, `core/platform/.../ShortcutsSource.kt`, `AppLauncher.kt`, `core/data/.../SettingsRepository.kt`.
**Yalnız `feature/search/` içinde çalış.** Aynı anda 03a çalışıyor ve `core/*`, `feature/settings`, `feature/home`, `app` onun. Manifest ve core değişikliği gerekirse raporda yaz. Yeni kütüphane YOK (`androidx.activity:activity-compose` katalogda var, gerekirse `feature/search/build.gradle.kts`'e ekle).

## Ayarlarla bağ (03a ekliyor, adlar kesin)
`Settings.disabledSearchProviders: Set<String>` (kimlikler `apps`, `shortcuts`, `contacts`, `settings`, `calculator`, `web`) ve `Settings.webSearchEngine: WebSearchEngine` (`com.shurai.ruby.core.model`, `fun searchUrl(query: String): String`). Kapalı sağlayıcı hiç çalışmaz. Her `SearchProvider.id` bu kimliklerden biri olmalı.

## Sağlayıcılar (her biri yeni sınıf + Koin satırı; arama ekranında kendi bölümü)
Ekran düzeni Figma 29 "Arama" (`177:396`): sonuçlar alttan yukarı; bölüm başlığı 12 sp SemiBold `yazi2`; kartlar `yuzey2` köşe 20; satır 56 dp: solda 40 dp daire, başlık 15 sp + alt 13 sp, sağda 44 dp düğmeler.
Alttan yukarı sıra: **Hesap makinesi** (varsa) → **Uygulamalar** → **Kısayollar** → **Kişiler** → **Ayarlar** → **Web**.

1. **Hesap makinesi** (`calculator`): sorgu yalnız sayı, `+ - * / × ÷ ^ % ( ) , .` ve boşluktan oluşuyor ve en az bir işleç içeriyorsa kendi yazdığın küçük ayrıştırıcıyla (özyinelemeli iniş, `BigDecimal`, Türkçe ondalık virgül kabul) hesapla. Kart: "= 1.234,5" büyük (22 sp) + altta ifade; dokununca sonucu panoya kopyala (`ClipboardManager`) ve kısa onay. Hata/sıfıra bölme → sonuç yok. Birim test ekle.
2. **Kısayollar** (`shortcuts`): `LauncherApps.getShortcuts(ShortcutQuery().setQueryFlags(FLAG_MATCH_DYNAMIC or FLAG_MATCH_MANIFEST or FLAG_MATCH_PINNED), user)` her profil için; yalnız `hasShortcutHostPermission()` true iken. Kısa/uzun etikette Türkçe normalleştirilmiş eşleşme (var olan `TurkishNormalizer`), en çok 4. Satır: kısayol simgesi (`getShortcutIconDrawable`, IO'da), başlık + "Uygulama adı". Dokun → `startShortcut`. Liste 30 sn önbellekli (her tuşta sistem çağrısı yok).
3. **Kişiler** (`contacts`): `READ_CONTACTS` izni yoksa bölüm yerine tek satır: "Kişilerde de ara" + `ton` hap "İzin ver" (`rememberLauncherForActivityResult(RequestPermission)`); reddedilirse satır "Ayarlardan izin ver"e döner ve uygulama bilgi sayfasını açar. İzin varsa `ContactsContract.Contacts.CONTENT_FILTER_URI` ile en çok 4 kişi (ad, varsa ilk telefon). Satır: 40 dp baş harf dairesi (`ton`/`tonUstu`; fotoğraf varsa onu), ad, numara; sağda mesaj (`ACTION_SENDTO smsto:`) ve arama (`ACTION_DIAL tel:`, izin istemez) düğmeleri. Satıra dokun → kişi kartı (`ACTION_VIEW` lookup URI). Manifest: `READ_CONTACTS` + `<queries>` → raporda yaz.
4. **Ayarlar** (`settings`): elle derlenmiş katalog (~30 kayıt): Wi-Fi, Bluetooth, Mobil veri, Uçak modu, Ekran, Parlaklık, Karanlık tema, Ses, Titreşim, Bildirimler, Pil, Depolama, Uygulamalar, Varsayılan uygulamalar, Konum, Gizlilik, Güvenlik, Ekran kilidi, Hesaplar, Dil, Klavye, Tarih ve saat, Erişilebilirlik, Geliştirici seçenekleri, Telefon hakkında, Sistem güncellemesi, NFC, Veri tasarrufu, Rahatsız etmeyin, Yazdırma, VPN, Hotspot. Her kayıt: TR ve EN ad + anahtar kelimeler + `Settings.ACTION_*`. Yalnız cihazda çözülebilenler (`resolveActivity`) gösterilir. Satır: nötr ayar simgesi + ad + "Ayarlar". En çok 3.
5. **Uygulamalar** (`apps`): var olan; değişmez (kapatılamaz).
6. **Web** (`web`): `webSearchEngine.searchUrl(q)` ile `ACTION_VIEW`; ayrıca cihazda Play Store varsa ikinci satır "Play Store'da ara" (`market://search?q=`).

## Davranış
- Sağlayıcılar paralel, 100 ms debounce (var olan). Klavyede "ara" en alttaki ilk sonucu açar (hesap makinesi varsa onu kopyalar).
- Boş bölüm görünmez. Hiç sonuç yoksa yalnız Web.
- IO ana iş parçacığında değil. Satırlarda `key`.

## Rapor
`docs/gorevler/03b-rapor.md`: dosyalar, manifest/core ihtiyaçları, emin olmadığın API'ler. Kısa.
