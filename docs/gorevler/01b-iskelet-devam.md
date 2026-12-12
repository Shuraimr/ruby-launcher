# Görev 01b — İskeletin devamı (2026-12-12)

**Kabuk komutları KAPALI.** Komut çalıştırma, derleme yapma. Yalnızca dosya oku/yaz.

Görev 01'i (`docs/gorevler/01-iskelet.md`) önceki ajan yarıda bıraktı (kota). Şunlar **bitti, Claude derliyor**:
`build-logic/`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`, `core/model`, `core/designsystem`, `core/platform`, `core/data`.

## Senin işin
Brifin kalan bölümlerini yaz: **feature:home, feature:drawer, feature:search, feature:settings, app, metinler (strings.xml), birim testi (search puanlama)** ve sonunda `docs/gorevler/01-iskelet-rapor.md`.

## Kurallar
- Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `docs/gorevler/01-iskelet.md` (tasarım ve davranış ayrıntıları orada), sonra core modüllerinin **public API'lerini** (sınıf/fonksiyon imzaları). Var olan API'yi kullan, aynısını yeniden yazma.
- `core/*` ve `build-logic/` dosyalarını **değiştirme** (Claude orada derleme hatası düzeltiyor). Bir core API'si eksikse yeni dosyada ekleme yapmak yerine raporda "core'a eklenmeli: ..." diye yaz ve feature tarafında geçici olarak yerel bir çözüm kullan.
- Modül derleme dosyaları build-logic eklentilerini kullanır (`ruby.android.feature`, `ruby.android.application`). Eklenti adları `gradle/libs.versions.toml` `[plugins]` bölümünde.
- Feature modülleri birbirini import etmez; birleştirme `app` içinde.
- Yeni kütüphane yok. Yorumlar önce İngilizce sonra Türkçe, "neden"i anlatır.
- Arayüz metinleri `strings.xml` (varsayılan İngilizce, `values-tr` Türkçe); her feature kendi `res/values` dosyasını tutar.
