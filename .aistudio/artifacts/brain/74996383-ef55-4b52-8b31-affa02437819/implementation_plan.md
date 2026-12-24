# NoFap Tracker (Android) — Final Revize Uygulama Planı

Kişisel alışkanlık bırakma ve temiz gün takibi için **Kotlin + Jetpack Compose** ile geliştirilecek, tamamen Türkçe arayüzlü, derin lacivert ve sıcak altın/kum tonlarında minimalist native Android uygulaması.

## User Review & Critical Decisions

> [!IMPORTANT] Tüm düzeltme ve teknik kesinleştirme maddeleriniz (9 ürün maddesi + 8 teknik madde) plana eklendi. Planı onayladığınızda (**Proceed**) Firebase kurulum onayı açılacak ve geliştirmeye başlanacaktır.

- **`İlerleme` Ekranı (`382639.png`)**: Pazartesi başlangıçlı, başlık satırsız, sol hizalı `Aralık 2026`, silik ay okları, serif `60 gün` (`"gün"` dahil) ve `18`, noktalı Türkçe saat biçimi (`23.00`, `01.00`, `22.30`).
- **SDK & `java.time` Uyumluluğu**: `minSdk = 24` ile `java.time` desteği için `isCoreLibraryDesugaringEnabled = true` ve `com.android.tools:desugar_jdk_libs` eklenecek. `compileSdk / targetSdk` şablonda `37` ile sabitli (API 36 uyumluluğu derlemede doğrulanacak; şablon kütüphaneleri `37` gerektirirse korunup final raporda belirtilecek).
- **Private GitHub Repo & `google-services.json`**: `github.com/fidelcastroo/nofap` deposu **private** oluşturulacak. PAT token hiçbir dosyaya/git ayarına yazılmayacak; `google-services.json` dosyasının `.gitignore` durumu final raporda açıkça belirtilecek.

---

## 1. Overview & Core Concept

- **Ne Yapar**: Temiz gün serisini, günlük niyeti, dürtü saatlerini, 15 rozeti, 5 davranışsal evreyi ve yerel uyku hatırlatıcısını sakin, dikkat dağıtmayan tek bir Türkçe arayüzde yönetir. Tüm veriler Google hesabı ile Firebase'de yedeklenir ve çevrimdışı da açılır.
- **Hedef Kullanıcı**: Sürecini gizli, güvenilir ve cihazlar arası senkronize takip etmek isteyen Android kullanıcıları.
- **Temel Değer**: Kriz anında (`Destek`) hızlı 4-4-6 nefes egzersizi ve güvenli arama/SMS; günlük kullanımda (`Bugün` & `İlerleme`) yerel saatle doğru seri hesabı ve veriye dayalı zorlanma saati analizi.

---

## 2. User Experience & Visual Design

### Görsel Kimlik, İkon, Tipografi ve Edge-to-Edge
- **Renk Paleti** (ekli PNG'lerden piksel örneklemesi): Derin koyu lacivert arka plan, bir ton açık lacivert kartlar (`1.dp` slate kenarlık), sıcak altın/kum vurgu, slate-mavi pasif tonlar, kırık beyaz/krem metin (altın üzerinde koyu lacivert).
- **Adaptive İkon (`382637.png`)**: Foreground katmanında yeterli safe-zone boşluğu (`66dp` güvenli alan) bırakılarak yuvarlak/squircle başlatıcılarda altın çentik kırpılması engellenecek.
- **Tipografi (`font-util` yerel `.ttf`)**: Serif (`Playfair Display` / `Lora`) başlıklar, gün sayacı, `60 gün` (`"gün"` dahil), `18`, `Nefes al`; sans-serif (`Inter` / `Plus Jakarta Sans`) gövde/etiket/takvim/sekme metinleri. Türkçe karakterler (`ğ, ş, ı, İ, ö, ü, ç`) doğrulanacak.
- **Edge-to-Edge**: `isAppearanceLightStatusBars = false`, `isAppearanceLightNavigationBars = false` ve açık `statusBarsPadding()` / `navigationBarsPadding()`.
- **Alt Gezinme Çubuğu**: Üstte ince yatay çizgi, **ikonsuz 3 metin sekmesi**: `Bugün`, `İlerleme`, `Destek`.

### Ekranlar ve Uç Durum Kuralları
1. **Google Giriş Kapısı**: Logo, serif başlık, koruma açıklaması, tam genişlik altın `"Google ile giriş yap"` butonu. Oturum yerelde (`FirebaseAuth.currentUser`) varsa çevrimdışı açılışta Credential Manager ağ isteğine takılmadan doğrudan uygulamaya girilir.
2. **Sekme 1 — `Bugün`**:
   - Saate duyarlı serif selamlama (`Günaydın` / `İyi günler` / `İyi akşamlar` / `İyi geceler`).
   - **Dairesel Çentik Halkası (`Canvas`)**: En fazla **`90` çentik**, doluluk oranı `currentStreak / goalDays`, hedef aşılırsa `%100` altın dolu (taşma/çakışma yok).
   - **Gün 0 durumu**: Halka `%0` dolu (`0 gün temiz`); `Sıradaki kilometre taşı: 1. gün` / `1 gün kaldı`; Evre kartı `"Başlangıç — 1. Evre (1–7. gün)"` hazırlık rehberi gösterir.
   - **Gün 365+ durumu**: Tüm seri rozetleri açık (`11/11`); `Sıradaki kilometre taşı` kartı `"Tüm seri kilometre taşları tamamlandı"` / `"{N} gün temiz — yolculuğun sürüyor"`; Evre kartı `"5. Evre — Kalıcı Denge (76+ gün)"`.
   - **Bugünkü niyetin**: Yeni kullanıcıda demo metin yok; boşsa `"Bugün kendine küçük bir söz ver..."` ipucu.
   - **Ana altın buton `"Bugünü temiz tamamladım"`**: Çift kayıt ve gelecek tarih işaretlemeyi engeller; **`Snackbar` `"Geri al"`** aksiyonu yalnızca tarihi silmekle kalmaz, **o dokunuşla açılan rozetleri tekrar kilitler ve `longestStreak` artışını geri alır**. Nüks kaydedilen aynı günde tekrar temiz işaretlenerek çelişki oluşması engellenir (ertesi gün yeni seri `1. Gün` olarak başlar).
   - **İkincil çerçeveli buton `"Şu an dürtü hissediyorum"`**: Zaman damgasını kaydedip `Destek` sekmesine geçer ve nefes döngüsünü başlatır.
3. **Sekme 2 — `İlerleme` (`382639.png`)**:
   - Sol hizalı serif `"İlerlemen"`, **Pazartesi başlangıçlı**, **başlık satırsız** 7 sütunlu takvim, sol hizalı `"Aralık 2026"` + minimal oklar.
   - Gün stilleri: tamamlanan = altın dolgulu yuvarlak kare + koyu lacivert rakam; bugün = koyu lacivert dolgu + kalın altın çerçeve; gelecek/boş geçmiş = arka plansız soluk gri rakam. **Aynı gün hem `cleanDates` hem `streakResetAt` / `relapseDates` kaydı varsa nüks önceliklidir**: bugün altın dolgu yerine koyu lacivert dolgu + kalın altın çerçeve (nötr/reset) görünür ve `currentStreak = 0` kalır.
   - Yan yana serif istatistik kartları: `"En uzun seri"` / `"{N} gün"` (`"gün"` serif) ve `"Atlatılan dürtü"` / `"{N}"`.
   - `"Zorlandığın saatler"` içgörü kartı: noktalı Türkçe saat (`23.00 ile 01.00`, öneri `22.30`). En az **3 dürtü kaydı** yoksa `"Dürtülerin kaydedildikçe en çok zorlandığın saatler burada görünecek."`. Tıklanınca hatırlatıcı saat seçici açılır ve Android 13+ üzerinde `POST_NOTIFICATIONS` runtime izni istenir.
   - Aşağı kaydırılınca: Evre + **15 rozet gridi**, ardından **Hesap ve Ayarlar** (Google e-postası, hedef gün sayısı, güvendiğin kişi ad/telefon, **"Hatırlatıcıyı kapat"**, onaylı `"Seriyi sıfırla (nüks kaydı)"`, `"Çıkış yap"` ve onaylı `"Hesabı ve bulut verilerini sil"`).
4. **Sekme 3 — `Destek` (`382640.png`)**:
   - Serif `"Bu dalga geçecek"`, alt metin `"Dürtüler yükselir ve iner. Sadece bu anı atlat."`.
   - Canlı 4-4-6 nefes dairesi (`Nefes al` 4 sn → `Tut` 4 sn → `Nefes ver` 6 sn); sekmeden çıkınca veya `ON_STOP` olduğunda durur.
   - Dairenin hemen altında kompakt, çift tıklama korumalı **`"Dürtüyü atlattım"`** butonu.
   - 3 yönlendirme kartı (`Ortamını değiştir`, `10 dakika yürü`, `Birine yaz` — numara temizlenir, `ACTION_SENDTO` `smsto:`, hazır mesaj: `"Şu an biraz zorlanıyorum, kısa bir konuşmaya vaktin var mı?"`).
   - Ana altın buton `"Güvendiğim kişiyi ara"` (numara temizlenir, `ACTION_DIAL`). İki intent de `ActivityNotFoundException` yakalar ve Türkçe uyarı gösterir.

---

## 3. Key Product Decisions & Trade-Offs

- **Saat Dilimi & Seri Hesabı (`StreakEngine`)**:
  - Tüm gün hesapları `ZoneId.systemDefault()` üzerinden yapılır (`00.00–02.59` UTC kayması yok).
  - Bugün henüz işaretlenmediyse `currentStreak` sıfırlanmaz; bugün işaretliyse bugünden, değilse dünden geriye sayılır; ilk eksik gün veya `relapseDates` / `streakResetAt` kaydında durur.
  - `ON_RESUME` anında yerel gün değiştiyse selamlama, tarih, takvim `"bugün"` çerçevesi ve check-in durumu otomatik yenilenir.
  - Nüks sonrası geçmiş `cleanDates`, `longestStreak` ve **açılmış rozetler korunur**.
- **Tam Undo (Snapshot Tabanlı)**:
  - Check-in öncesi `{previousLongestStreak, newlyUnlockedBadgeIds, addedDate}` hafızada tutulur; `"Geri al"` dokunuşunda atomik olarak önceki duruma dönülür ve Firestore güncellenir.
- **`PeakHourAnalyzer` (2 Saatlik Kayan Pencere & Eşitlik Kuralı)**:
  - Yerel saat `h ∈ {0..23}` için pencere kümesi **`{h, (h + 1) % 24}`** olarak taranır (`h = 23` → `{23, 0}`, gösterim `23.00 ile 01.00`, önerilen hatırlatıcı `22.30`).
  - **Eşitlik (tie-break) kuralı**: Aynı maksimum dürtü sayısına sahip birden fazla pencere varsa **en güncel (en son timestamp) dürtüyü içeren pencere** seçilir; hâlâ eşitse **geceye/yatma saatine daha yakın geç başlangıç saati** (`h`) tercih edilir.
- **Kesin Rozet ve Evre Listesi**:
  - **Seri (11):** `1`, `3`, `7`, `14`, `30`, `45`, `60`, `75`, `90`, `180`, `365` gün.
  - **Dürtü (4):** `1`, `10`, `25`, `50` atlatılan dürtü.
  - Her rozette başlık, şart, kalan ilerleme ve kazanılma tarihi.
  - **Evreler (5):** `1–7`, `8–21`, `22–45`, `46–75`, `76–90+` gün (klinik iddia içermeyen pratik Türkçe alışkanlık önerileri).
- **Hesap Silme Sırası (Sabitlenmiş)**:
  1. Gerekirse Credential Manager üzerinden **reauthenticate** (`FirebaseAuthRecentLoginRequiredException` yakalanarak).
  2. Firestore `users/{uid}` belgesini sil.
  3. `FirebaseUser.delete()` çağır.
  4. Yerel `AlarmManager` uyku hatırlatıcısını iptal et ve oturumu kapat.
- **Uyku Hatırlatıcısı (`AlarmManager` & İzinler)**:
  - `AndroidManifest.xml` içinde `POST_NOTIFICATIONS` ve `RECEIVE_BOOT_COMPLETED` tanımlanır; Android 13+ runtime izni hatırlatıcı açılırken istenir.
  - `canScheduleExactAlarms()` kontrolüyle veya doğrudan `setAndAllowWhileIdle()` kullanılarak Android 12+ çökmesi önlenir.
  - `BootReceiver` (`BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`) + `NotificationChannel` + tetiklenme sonrası ertesi gün otomatik yeniden planlama + `"Hatırlatıcıyı kapat"` seçeneği.
  - *Samsung / Android 17 pil kısıtlaması hatırlatması final rapora eklenecek.*
- **Credential Manager & Web Client ID Doğrulaması**:
  - `GetSignInWithGoogleOption` / `GetGoogleIdOption.setServerClientId(...)` çağrısında **`R.string.default_web_client_id`** (`google-services.json` içindeki `client_type == 3` Web Client ID) kullanıldığı açıkça doğrulanacak.

---

## 4. Technical Architecture & Data Strategy

```text
┌──────────────────────────────────────────────────────────────────────┐
│                            MainActivity                              │
│ Edge-to-Edge (açık ikon) │ ON_RESUME gün yenileme │ Credential Mgr  │
└────────────────────────────────┬─────────────────────────────────────┘
                                 │
                   ┌─────────────┴─────────────┐
                   ▼                           ▼
       [ AuthScreen ]               [ key(uid): MainShell ]
       • Safe-zone Logo             • NoFapViewModel (StateFlow)
       • Web Client ID Google Sign  • BottomNav (Bugün | İlerleme | Destek)
       • Offline currentUser bypass • Tam Undo Snackbar + Rozet Kutlama
                                               │
                    ┌──────────────────────────┼──────────────────────┐
                    ▼                          ▼                      ▼
             [ Bugün ]                  [ İlerleme ]            [ Destek ]
             • 90-max Tick Canvas       • Pzt Takvim            • 4-4-6 Nefes
             • Gün 0 / 365+ desteği     • Nüks öncelikli bugün  • Dürtü atlat
             • Boş niyet ipucu          • Serif 60 gün / 18     • Güvenli SMS/Ara
             • Rozet & Evre Modal       • 2s pencere & Ayarlar
                                               │
                    ┌──────────────────────────┴──────────────────────┐
                    ▼                                                 ▼
      [ NoFapRepository & Domain ]                         [ ReminderScheduler ]
      • coreLibraryDesugaring (java.time)                  • POST_NOTIFICATIONS
      • ZoneId.systemDefault() StreakEngine                • setAndAllowWhileIdle
      • {h,(h+1)%24} PeakHourAnalyzer                      • BootReceiver (boot/time)
      • Named Firestore + persistentCacheSettings          • NotificationChannel
      • users/{uid} sıfır güven + == request.time          • Auto-reschedule + Kapat
```

### Veri Modeli (`users/{uid}`) & Firestore Güvenlik Kuralları
- Alanlar: `cleanDates`, `relapseDates`, `streakResetAt`, `relapseHistory` (`date`, `timestamp`, `note`, `previousStreak`), `currentStreak`, `longestStreak`, `goalDays` (varsayılan `90`), `dailyIntention` (boş `""`), `intentionDate`, `urgeTimestamps`, `urgesOvercomeCount`, `unlockedBadges`, `trustedContactName`, `trustedContactPhone`, `bedtimeReminderTime`, `updatedAt`.
- Kurallar (`firestore.rules`):
  - Named DB ID istemci, `firebase.json` ve `firestore.rules` içinde aynı değere sabitlenir; `persistentCacheSettings` kullanılır (`setPersistenceEnabled` yok).
  - Varsayılan tüm yollar reddedilir; yalnızca `request.auth != null && request.auth.uid == userId`.
  - `FieldValue.serverTimestamp()` için **`request.resource.data.updatedAt is timestamp && request.resource.data.updatedAt == request.time`** kullanılır ve `firestore.test.js` içinde `serverTimestamp()` ile doğrulanır.
  - 1 MiB belge sınırını gözeten cömert uzun vadeli liste limitleri: `cleanDates <= 5000`, `relapseDates <= 2000`, `relapseHistory <= 500`, `urgeTimestamps <= 10000`, `unlockedBadges.size() <= 50`.

### Test Planı, Private GitHub Repo & Final Rapor
1. **JVM Birim Testleri**: `StreakEngine` (bugün boş/dolu, gece yarısı `ZoneId`, nüks sonrası `cleanDates`/`longestStreak`/rozet korunması, aynı gün çelişki kuralı, Gün 0 / 365+), `PeakHourAnalyzer` (`{h, (h+1)%24}` `23.00–01.00`, `22.30` önerisi, <3 kayıt, tie-break kuralı), tam Undo (rozet + `longestStreak` geri alma) ve `90` çentik/hedef aşımı hesabı.
2. **Firestore Kuralları Testi (`firestore.test.js`)**: çapraz kullanıcı engelleme, `updatedAt == request.time` (`serverTimestamp()`), alan tipleri/boyut sınırları.
3. **Derleme & İmza**: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, `./gradlew signingReport`.
4. **GitHub Yayını**: **Private** `github.com/fidelcastroo/nofap` reposuna push + Release (`v1.0.0`) APK yüklemesi (token yalnızca geçici).
5. **Final Rapor**: Repo URL, APK Release linki, derleme/test sonucu, `SHA-1` & `SHA-256`, `google-services.json` `.gitignore` durumu, Web Client ID doğrulaması ve Samsung/Android 17 pil kısıtlaması notu.
