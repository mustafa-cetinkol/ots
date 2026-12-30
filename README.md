# ÖTS - Ödev Takip Sistemi

Günlük ödevlerini ve notlarını takip etmek, teslim tarihini kaçırmamak ve arkadaşlarınla ortak ödev eklemek için geliştirilmiş bir **Kotlin / Compose Multiplatform** uygulaması.

Android telefon ve Windows bilgisayarda aynı kod tabanıyla çalışır.

## Özellikler

- **Takvim görünümü:** Aylık takvimde ödevler renklerle işaretlenir; seçili günün ödevleri altta listelenir. Üstte "Bugün / Gecikmiş / 7 günde" özet kartları bulunur. Henüz ödev yokken sıfırlarla dolu bir takvim yerine sıcak bir karşılama kartı ve doğrudan ekleme butonu gösterilir.
- **Ödev ekleme:** Ders, teslim tarihi, not, isteğe bağlı fotoğraf, isteğe bağlı soru-cevap ve **10. sınıf kitap cevapları** eklenebilir. Soru-cevaplar ve kitap cevapları ödev kartında kapalı durur, dokununca açılır.
- **Kitap Cevapları (10. sınıf):** Alt menüdeki **Cevaplar** sekmesinde 2026-2027 MEB (Maarif Modeli) kitaplarının Evvel Cevap (evvelcevap.com) sayfa cevapları yer alır: Matematik, Fizik, Kimya, Biyoloji, Türk Dili ve Edebiyatı, Tarih, Coğrafya, İngilizce, Felsefe, Din Kültürü ve Ahlak Bilgisi, Peygamberimizin Hayatı, Kur'an-ı Kerim ve Siyer. Ders filtresi ve Türkçe harf duyarlı olmayan arama vardır. "Cevap Ekle" ile kendi kitabındaki sayfa/ünite/soru ve cevabı eklenip düzenlenebilir ya da silinebilir (kendi cevapları `book_answers.json` dosyasında saklanır). "JSON İçe Aktar" ile `{"answers":[{book,unit,page,question,answer}, ...]}` biçimindeki (ya da düz liste) kendi cevap dosyaları toplu yüklenebilir, "Cevaplarımı Dışa Aktar" ile yedeklenebilir; tekrar eden/geçersiz kayıtlar atlanır. Ödev formundaki "Kitap Cevaplarından Seç" ile ödeve eklenen cevaplar ödevin içine kopyalanır; eşleşme grubunda, hesap yedeğinde ve paylaşım/takvim çıktılarında taşınır, ödevle birlikte yazdırılır. Hazır cevaplar Evvel Cevap'taki 2026-2027 sayfa cevap kartlarından metne aktarılmıştır (formül/şekil gösterimleri sadeleşmiş olabilir); sayfa numaraları 2026-2027 MEB baskısına göredir, kendi kitabına göre ekleme yapmak için "Cevap Ekle"yi kullanabilirsin.
- **Ödev listesi:** Gecikmiş, Bugün, Önümüzdeki 7 Gün, Daha Sonra ve Tamamlananlar bölümleri; Tümü / Bugün / Gecikmiş / Bu hafta / Yüksek öncelik hızlı filtre çipleri ve Türkçe harf duyarlı olmayan arama. Gecikmiş veya bugün teslim edilecek ödevler karttan tek dokunuşla "Bugüne al" ya da "Yarına ertele" ile taşınabilir (hatırlatıcılar otomatik yeniden planlanır). Ödev tamamlanınca kısa bir tebrik mesajı ve konfeti gösterilir; "Canlı efektler" kapalıysa animasyon atlanır.
- **Hatırlatıcılar:** Her ödev için teslim tarihinden önce istediğin gün ve saatte yerel bildirim planlanır (varsayılan: 1 gün önce 19:00 ve teslim günü 09:00). Gecikmiş ödevler ve tamamlananlar için bildirim planlanmaz.
- **Eşleşme (ortak ödev):** Arkadaşınla 6 karakterlik bir kodla aynı gruba katılırsın (grup oluşturmak ya da katılmak için hesap açıp giriş yapmak gerekir). Grup ekranında kodun **QR kodu** da gösterilir; arkadaşın Android'de kamerayla okutarak ya da masaüstünde QR içeren bir resmi seçerek tek dokunuşla katılabilir. "Eşleşme Ödevi Ekle" ile eklenen ödev gruptaki herkesin takvimine ve listesine düşer; yapılan düzenleme, silmeler, sorular, ödeve eklenen kitap cevapları ve eklenen fotoğraflar da eşitlenir. "Ödev Ekle" ile eklenenler sadece kendi cihazında kalır.
- **Haftalık ders programı:** İstatistik ve Ayarlar ekranından ya da ödev formundaki "Ders programı" düğmesinden haftalık ders programı girilir (gün, ders saati 1–12, ders adı, isteğe bağlı derslik). Bir ders haftada birden fazla güne ve/veya aynı gün birden fazla saate eklenebilir; ders eklerken birden fazla saat seçilerek blok dersler tek seferde girilebilir. Aynı gün ve saatte farklı bir derse izin verilmez. Ödev eklerken ders adı seçildiğinde **teslim tarihi otomatik olarak o dersin bir sonraki gününe** ayarlanır (bugünden sonraki ilk ders günü; takvimden ileri bir gün seçilerek açıldıysa o gün ya da sonraki ders günü) ve teslim tarihinin altında **Bugün / Sonraki ders / Haftaya** hızlı seçenekleri çıkar (ör. Matematik Pazartesi ve Perşembe ise Pazartesi günü "Sonraki ders" Perşembe'yi, "Haftaya" gelecek haftaki Perşembe'yi seçer). Hızlı eklemede metinde açık tarih yoksa yine ders programındaki sonraki ders günü kullanılır. Takvim ve diğer ana ekranlarda bir günün dersleri üst üste aynı dersse "3-5. ders" gibi tek blokta gösterilir; program takvimde seçili günün altında da görünür.
- **Ortak ders programı (eşleşme):** Eşleşme grubundayken ders programı gruptaki herkesle eşitlenir (`groups/{code}` belgesindeki `scheduleJson` alanı). Bir arkadaşının eklediği, düzenlediği ya da sildiği ders diğerlerine de yansır; silme kayıtlarıyla (tombstone) ve `updatedAt` ile son değişiklik kazanır. Böylece gruptaki arkadaşlar ödev eklerken aynı ders programından aynı teslim tarihi önerisini alır. Grup ekranında "Ortak ders programı" kartı bugünkü dersleri ve programdaki ders sayısını gösterir.
- **Gruba özel dersler:** Maarif Modeli ders listesinde olmayan bir dersi, eşleşme grubunun ders listesine ekleyebilirsin. Eklenen ders gruptaki herkesin "Ödev Ekle" formunda öneri olarak görünür.
- **Uygulama içi güncelleme:** Üst çubuktaki güncelleme simgesiyle açılan ekrandan GitHub'da yayınlanan yeni sürümler denetlenir. Güncelleme kaynağı olarak ana depo (`mustafa-cetinkol/ots`) ya da fork (`ege-kilavuz/ots`) seçilebilir; seçim cihazda `update.json` içinde saklanır. Android'de yeni APK indirilip kurulum ekranı açılır; masaüstünde sürüm sayfası açılır.
- **Hesap ve bulut yedekleme:** Eşleşme sekmesinden e-posta ve şifreyle hesap oluşturulur ya da giriş yapılır. Kişisel ödevler, silme kayıtları ve eşleşme grubu bilgisi hesaba bağlı olarak Firestore'da yedeklenir; telefon ile bilgisayarda (ve web'de) aynı hesapla giriş yapınca ödevler ve eşleşme geri gelir, uygulama silinip yeniden kurulsa da veriler kaybolmaz. Fotoğraflar da sıkıştırılarak hesabınla eşitlenir.
- **Çevrimdışı çalışma:** Ödevler cihazda saklanır. İnternet yokken eklenen ortak ödevler bağlantı gelince otomatik olarak eşitlenir.
- **Tema ve kişiselleştirme:** Açık, koyu ve sistem teması; Mor, Okyanus, Orman, Gün Batımı, Gül ve Altın vurgu renkleri; canlı efektleri açıp kapatma. Seçimler **İstatistik ve Ayarlar** ekranından yapılır ve cihazda saklanır.
- **Canlı karşılama ve ana ekran:** Uygulama ilk kez boş açıldığında karşılama kartı, animasyonlu kontrol listesi çizimi, tek dokunuşluk hızlı başlangıç önerileri, örnek ödevlerle deneme, hızlı vurgu rengi seçimi ve özellik kartları gösterilir. Ödevler olduğunda üstte saate göre karşılama, günlük ilerleme halkası, seri/ödev özetleri ve vurgu rengine uyumlu gradyanlı özet kartı yer alır.
- **Ana ekran widget'ı (Android):** Bekleyen en yakın ödevleri ana ekranda gösteren ÖTS widget'ı; ödev eklendikçe/silindikçe otomatik güncellenir.
- **Alt görevler ve öncelik:** Ödevlere adım adım kontrol listesi (ilerleme çubuğuyla) ve Düşük/Orta/Yüksek öncelik eklenebilir; listeler önceliğe göre sıralanır. Dersler otomatik olarak renklendirilir.
- **Hızlı ekleme:** "Matematik 25 sayfa yarın 19:00" gibi doğal dilde yazma ya da mikrofonla sesle söyleme; ders, tarih ve saat otomatik ayrıştırılır.
- **Paylaşım, yazdırma ve yedekleme:** Ödev paylaşma (sorular ve kitap cevapları dahil), JSON yedeği dışa/içe aktarma, yazdırılabilir haftalık liste (HTML/PDF), takvim (`.ics`) dosyası dışa aktarma. Ödev detayında **Yazdır / PDF olarak kaydet** düğmesi; başlık, ders, teslim tarihi, alt görevler, notlar, fotoğraf (gömülü), sorular-cevaplar ve seçilen kitap cevaplarını tek sayfada yazdırılabilir HTML olarak dışa aktarır (tarayıcıda açıp Yazdır → PDF olarak kaydet).
- **Bildirimler:** Hazır hatırlatıcı şablonları, bildirimden "10 dk ertele / 1 saat ertele" ve ayarlanabilir günlük sabah özeti.
- **İstatistik ve çalışma planı:** Bekleyen/tamamlanan/gecikmiş sayıları, tamamlama serisi (streak), son 7 gün grafiği, derse göre dağılım, öncelikli akıllı çalışma planı ve mevcut verilerden üretilen akıllı içgörü satırları (en çok bekleyen ders, haftanın en verimli günü, günlük tempo/gecikmiş uyarısı).
- **Fotoğraftan metin (OCR):** Fotoğraftaki yazıyı ML Kit ile tanıyıp ödevin başlığına ve notuna aktarma (Android).
- **Eşleşme işbirliği:** Ortak ödevde sorumlu üstlenme, tamamlayan sayısı ve ödev üzerine yorumlar.

## Teknolojiler

- Kotlin 2.1 + Compose Multiplatform (Android, Desktop/JVM, iOS ve Web/WasmJS) - Material 3 arayüz
- kotlinx.serialization - JSON veri saklama ve senkronizasyon biçimi
- OkHttp (Android/masaüstü) ve Ktor (iOS/Web) - Firebase REST API üzerinden eşleşme senkronizasyonu, hesap yedeklemesi (Firebase Authentication + Cloud Firestore) ve GitHub Releases API üzerinden uygulama içi güncelleme denetimi/indirme
- GitHub Actions - her push/PR'da masaüstü testleri, Android debug ve R8 ile karıştırılmış sürüm derlemesi, iOS derlemesi ve Web (PWA) derlemesi; `main` dalına her push'ta sürüm otomatik ilerletilip kararlı, R8 ile küçültülmüş/karıştırılmış APK yayınlanır ve web sürümü GitHub Pages'e yayınlanır
- Android: AlarmManager + NotificationManager (yerel bildirimler, günlük özet, erteleme), AppWidget (ana ekran widget'ı), ActivityResult (galeri/kamera, dosya seçme/kaydetme, konuşma tanıma), ML Kit metin tanıma, ZXing (QR kod üretme/okuma), FileProvider (fotoğraf ve güncelleme APK'sı)
- Masaüstü: Swing/JFileChooser (fotoğraf/QR resmi seçimi), AWT panosu, Desktop.browse

Uygulama kodu büyük ölçüde ortak `commonMain` altındadır; platforma özel kısımlar `jvmCommonMain` (Android + masaüstü), `androidMain`, `desktopMain`, `iosMain` ve `wasmJsMain` (web/PWA) altında tutulur.

## Eşleşme (Firebase) yapılandırması

Eşleşme ve hesap özellikleri uygulamayla birlikte gelen **ots-odev** Firebase projesini (`ots-odev-83cd8`) kullanır. Kullanıcıların Project ID veya API Key girmesine gerek yoktur.

Proje yapılandırması:

- **Authentication:** Anonymous (anonim) ve **Email/Password** (e-posta/şifre) oturum açma etkin.
- **Cloud Firestore:** `(default)` veritabanı `eur3` (Avrupa) konumunda, Spark (ücretsiz) planında. Güvenlik kuralları `firestore.rules` dosyasındaki güncel kurallardır (`groups/{code}`, `users/{uid}` ve fotoğraf alt koleksiyonları `groups/{code}/photos/{ad}`, `users/{uid}/photos/{ad}`). Fotoğraf eşitlemenin çalışması için bu kuralların Firebase Konsolu'ndan yeniden yayınlanması gerekir.
- **Web uygulaması:** `OTS` adıyla kayıtlı; `projectId` ve `apiKey` `AppConstants.kt` içine gömülüdür.

### Sıfırdan Firebase kurulumu (yeni proje gerekirse)

1. https://console.firebase.google.com → **Create a project** (ör. `ots-odev-yeni`) → Google Analytics'i kapat → Create.
2. **Build → Authentication → Get started → Sign-in method**:
   - **Anonymous** → Enable → Save
   - **Email/Password** → Enable → Save (hesap sistemi ve eşleşme için zorunlu)
3. **Build → Firestore Database → Create database** → konum `eur3` (europe-west) → Production mode → Create.
4. **Firestore Database → Rules** sekmesine depodaki `firestore.rules` dosyasının tamamını yapıştır → **Publish** (CLI varsa `firebase deploy --only firestore:rules`; öncesinde `.firebaserc` içindeki `default` değerine proje kimliğini yaz).
5. **⚙ Project settings → General → Your apps → Web (`</>`)** → takma ad `OTS` → Register app → açılan `firebaseConfig` içinden `projectId` ve `apiKey` değerlerini kopyala.
6. Bu iki değeri `composeApp/src/commonMain/kotlin/com/example/proje/AppConstants.kt` içindeki `kFirebaseProjectId` ve `kFirebaseApiKey` sabitlerine yaz. Gömülü yapılandırma olmayan derlemelerde aynı bilgiler **Eşleşme** sekmesindeki kurulum ekranından da girilebilir.

Proje şu bileşenlerle yapılandırılmalıdır:

- **Authentication:** Anonymous (anonim) ve **Email/Password** (e-posta/şifre) oturum açma etkin.
- **Cloud Firestore** veritabanı `eur3` (Avrupa) konumunda, Spark (ücretsiz) planında.
- Güvenlik kuralları yalnızca oturum açmış kullanıcıların, 6 karakterli geçerli bir grup koduna karşılık gelen `groups/{code}` belgelerini okumasına/yazmasına izin verir; belge alanları ve boyutu sınırlıdır. `users/{uid}` belgesini ise yalnızca o kullanıcı okuyabilir/yazabilir.

Sabit proje bilgileri `composeApp/src/jvmCommonMain/kotlin/com/example/proje/AppConstants.kt` dosyasındaki `kFirebaseProjectId` ve `kFirebaseApiKey` değerlerinde tutulur. Uygulama içindeki ayrıntılı kurulum rehberi, gömülü yapılandırma olmayan derlemelerde **Eşleşme** sekmesinde görünür.

Firestore güvenlik kuralları:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /groups/{code} {
      allow read: if request.auth != null && code.matches('^[A-Z2-9]{6}$');
      allow create, update: if request.auth != null
        && code.matches('^[A-Z2-9]{6}$')
        && request.resource.data.keys().hasOnly(['members', 'names', 'itemsJson', 'subjects', 'scheduleJson'])
        && request.resource.data.members is list
        && request.resource.data.members.size() <= 10
        && request.resource.data.names is map
        && request.resource.data.names.size() <= 10
        && request.resource.data.itemsJson is string
        && request.resource.data.itemsJson.size() <= 500000
        && (!('subjects' in request.resource.data)
            || (request.resource.data.subjects is list
                && request.resource.data.subjects.size() <= 100))
        && (!('scheduleJson' in request.resource.data)
            || (request.resource.data.scheduleJson is string
                && request.resource.data.scheduleJson.size() <= 200000));
      allow delete: if request.auth != null;
    }

    // Eşleşme grubunun ortak ödev fotoğrafları: sıkıştırılmış JPEG, Base64 metin.
    match /groups/{code}/photos/{photoId} {
      allow read: if request.auth != null
        && code.matches('^[A-Z2-9]{6}$')
        && photoId.size() <= 80;
      allow create, update: if request.auth != null
        && code.matches('^[A-Z2-9]{6}$')
        && photoId.size() <= 80
        && request.resource.data.keys().hasOnly(['data', 'updatedAt'])
        && request.resource.data.data is string
        && request.resource.data.data.size() <= 900000
        && request.resource.data.updatedAt is string
        && request.resource.data.updatedAt.size() <= 40;
      allow delete: if request.auth != null
        && code.matches('^[A-Z2-9]{6}$')
        && photoId.size() <= 80;
    }

    // Kullanıcı hesabı: kişisel ödev yedeği, ad, eşleşme grubu kodu ve grup dersleri.
    // Her kullanıcı yalnızca kendi belgesini okuyabilir/yazabilir.
    match /users/{uid} {
      allow read: if request.auth != null && request.auth.uid == uid;
      allow create, update: if request.auth != null
        && request.auth.uid == uid
        && request.resource.data.keys().hasOnly([
          'backupJson', 'displayName', 'groupCode', 'customSubjects', 'email', 'updatedAt'
        ])
        && request.resource.data.backupJson is string
        && request.resource.data.backupJson.size() <= 700000
        && request.resource.data.displayName is string
        && request.resource.data.displayName.size() <= 60
        && request.resource.data.groupCode is string
        && (request.resource.data.groupCode == ''
            || request.resource.data.groupCode.matches('^[A-Z2-9]{6}$'))
        && request.resource.data.customSubjects is list
        && request.resource.data.customSubjects.size() <= 100
        && request.resource.data.email is string
        && request.resource.data.email.size() <= 120
        && request.resource.data.updatedAt is string
        && request.resource.data.updatedAt.size() <= 40;
      allow delete: if request.auth != null && request.auth.uid == uid;
    }

    // Kullanıcının kişisel ödev fotoğrafları; yalnızca hesap sahibi okur/yazar.
    match /users/{uid}/photos/{photoId} {
      allow read: if request.auth != null && request.auth.uid == uid
        && photoId.size() <= 80;
      allow create, update: if request.auth != null
        && request.auth.uid == uid
        && photoId.size() <= 80
        && request.resource.data.keys().hasOnly(['data', 'updatedAt'])
        && request.resource.data.data is string
        && request.resource.data.data.size() <= 900000
        && request.resource.data.updatedAt is string
        && request.resource.data.updatedAt.size() <= 40;
      allow delete: if request.auth != null && request.auth.uid == uid
        && photoId.size() <= 80;
    }
  }
}
```

Yeni Firebase projesi, README'deki "Sıfırdan Firebase kurulumu" adımlarıyla oluşturulur; Proje ID ve Web API anahtarı `AppConstants.kt` içine yazılır (ya da **Eşleşme** sekmesindeki kurulum ekranından girilir). Hesap özelliği için:

1. **Authentication → Sign-in method → Email/Password → Enable** (Anonymous açık kalmalı).
2. **Firestore Database → Rules** ekranına yukarıdaki güncel kuralları (users bölümü dahil) yapıştırıp **Publish** et (ya da yetkili hesapla `firebase deploy --only firestore:rules`).

## Hesap ve bulut yedekleme

Eşleşme sekmesinin üstündeki hesap kartından e-posta ve şifreyle hesap oluşturulur ya da mevcut hesaba giriş yapılır. **Eşleşme grubu oluşturmak veya koda katılmak için hesap zorunludur**; giriş yapmadan bu bölümler gösterilmez. Hesap açıkken:

- Kişisel ödevler (başlık, ders, teslim tarihi, not, soru-cevap, ödeve eklenen kitap cevapları, hatırlatıcılar, tamamlanma durumu) Firestore'daki `users/{uid}` belgesinin `backupJson` alanında yedeklenir. Ödevler arasında `updatedAt` değerine göre son yazan kazanır; silmeler silme kaydı (tombstone) olarak saklanır.
- Yerel her değişiklikten ~1 saniye sonra, ayrıca 30 saniyede bir ve uygulama açılışında bulutla iki yönlü birleştirme yapılır; "Şimdi yedekle" düğmesiyle elle de çalıştırılabilir.
- Kullanıcının adı, eşleşme grubu kodu ve gruba özel dersler hesaba yazılır. Başka bir cihazda ya da yeniden kurulumdan sonra giriş yapıldığında ödevler geri yüklenir, eşleşme grubuna otomatik katılınır ve grup ödevleri eşleşme senkronizasyonuyla tekrar çekilir.
- Tokenlar `sync.json` içinde, hesap bilgisi ve silme kayıtları `account.json` içinde tutulur; şifre cihazda saklanmaz.
- "Çıkış yap" kişisel ödevleri silmez; bir eşleşme grubundaysan çıkıştan önce gruptan ayrılır (ortak ödevler bu cihazdan silinir, arkadaşların etkilenmez) ve oturum anonime döner. Çıkıştan hemen önce bekleyen yerel değişiklikler buluta yedeklenmeye çalışılır.
- Fotoğraflar da hesabınla eşitlenir: her fotoğraf sıkıştırılmış JPEG olarak `users/{uid}/photos/{ad}` alt koleksiyonuna yüklenir; başka cihazda aynı hesapla giriş yapınca indirilir. Yükleme için güncel `firestore.rules` içindeki `users/{uid}/photos` kuralının Firebase Konsolu'ndan yayınlanmış olması gerekir.
- Firestore kurallarına `users/{uid}` bölümü eklenmemişse veya Email/Password kapalıysa hesap kartı Türkçe açıklayıcı hata gösterir.

## Güncelleme ve yayın otomasyonu

Uygulama içi güncelleme ekranı GitHub Releases API'sindeki en son **kararlı** sürümü denetler. Kaynak olarak ana depo (`mustafa-cetinkol/ots`) veya fork (`ege-kilavuz/ots`) seçilebilir; seçim `update.json` içinde tutulur. Sürüm karşılaştırması `AppConstants.kt` içindeki `kAppVersionName` ile yapılır.

Sürüm bilgileri şu iki dosyada tutulur ve iş akışı tarafından otomatik güncellenir:

- `composeApp/build.gradle.kts`: `versionCode`, `versionName` ve masaüstü `packageVersion`
- `composeApp/src/jvmCommonMain/kotlin/com/example/proje/AppConstants.kt`: `kAppVersionCode`, `kAppVersionName`

`.github/workflows/build.yml` iş akışı:

- Pull request ve manuel çalıştırmada (`workflow_dispatch`): `:composeApp:desktopTest`, `:composeApp:assembleDebug` ve `:composeApp:assembleRelease` çalışır; debug ve R8 ile karıştırılmış sürüm APK'ları artifact olarak yüklenir. Sürüm değiştirilmez, release oluşturulmaz.
- `main` dalına yapılan her push sonrasında `.github/scripts/bump_version.py` çalışır:
  - En son **kararlı** GitHub Release etiketi (`/releases/latest`, örn. `v1.0.2`) kaynak koddaki `versionName` ile sayısal olarak karşılaştırılır.
  - Kaynak sürüm en son sürümle aynıysa (ya da daha eskiyse) yama numarası 1 artırılır (`1.0.2` → `1.0.3`) ve `versionCode` 1 artırılır; beş alan birlikte güncellenir.
  - Yeni sürüm `Sürüm X.Y.Z (versionCode N) [skip ci]` mesajıyla `main` dalına commit'lenip push edilir. `[skip ci]` ve `GITHUB_TOKEN` sayesinde bu commit yeni bir iş akışı tetiklemez.
  - Kaynak sürüm elle en son sürümden ileriye yükseltilmişse (örn. `1.0.4` > `v1.0.2`) sürüm değiştirilmez.
- Ardından testler, Android debug derlemesi ve Android sürüm (release) derlemesi güncel sürümle çalışır; başarılıysa `v<versionName>` etiketiyle **kararlı (pre-release olmayan)** GitHub Release oluşturulur ve `OTS-<versionName>-release.apk` eklenir. Aynı sürüm etiketi zaten varsa APK ve sürüm notları güncellenir.
- Yayınlanan APK `assembleRelease` ile üretilir: R8 **küçültme, kaynak daraltma, optimizasyon, sınıf/metot adı karıştırma, tek kısa pakete taşıma** (`repackageclasses`) ve kaynak dosya adı gizleme uygulanır; `debuggable` kapalıdır. Böylece APK'nın tersine mühendislikle açılması ve okunması önemli ölçüde zorlaştırılır. İlgili kurallar `composeApp/proguard-rules.pro` içindedir; yalnızca `AndroidManifest` üzerinden yansımayla oluşturulan giriş bileşenleri korunur.
- Kararlı release'ler uygulama içi güncelleme ekranında (`/releases/latest`) görünür; Android'de yeni APK indirilip kurulum ekranı açılabilir. Güncelleme ekranı APK seçerken adında `release` geçen dosyayı önceliklendirir; eski sürümler yeni APK'ya sorunsuz geçer.
- Tüm CI APK'ları (debug ve release) `signing/ots-ci-update.jks` içindeki sabit güncelleme anahtarıyla imzalanır; böylece yeni sürüm eskisinin üzerine doğrudan kurulabilir. Bu anahtar yalnızca herkese açık güncellemeler içindir, mağaza sürümü için kullanılmamalıdır.
- Sabit imzalı ilk sürümden önce farklı bir debug anahtarıyla kurulmuş bir APK varsa Android "Uygulama yüklenmedi" der; uygulamayı bir kez kaldırıp yeni APK'yı kurmak gerekir. Sonraki güncellemeler doğrudan yüklenir. Uygulama içi güncelleme ekranı imza uyuşmazlığını önceden denetleyip açıklayıcı bir mesaj gösterir.

### PR incelemesi

Pull request'ler otomatik olarak birleştirilmez. Her PR, `Derleme, Sürüm ve Yayın` kontrolleri geçtikten sonra depo sahibi tarafından elle incelenir ve birleştirilir.

## iOS

Uygulama Compose Multiplatform ile Android, masaüstü (Windows/macOS/Linux) ve iOS'ta
aynı `commonMain` kod tabanından derlenir.

```bash
# iOS framework'lerini derle (macOS + Xcode gerekir)
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
./gradlew :composeApp:linkDebugFrameworkIosArm64

# Xcode projesini üret ve aç (XcodeGen gerekir: brew install xcodegen)
cd iosApp
xcodegen generate
open OTS.xcodeproj
```

`iosApp/` klasörü SwiftUI sarmalayıcıyı, `project.yml` XcodeGen tanımını ve izin
metinlerini içerir. CI'daki `ios` işi macOS runner'da framework'leri ve simülatör
derlemesini doğrular; GitHub'ın barındırılan macOS runner'ları bu depoda kuyruktan
alınamadığı için `ios` işi otomatik PR/push kontrollerinde atlanır ve yalnızca elle
tetiklendiğinde (`workflow_dispatch`) çalışır (bloklamaz). iOS'ta APK güncellemesi yoktur; hesap/eşleşme senkronizasyonu
ve tüm ödev özellikleri ortaktır.

## Web (PWA)

Uygulama aynı `commonMain` kodundan tarayıcı için de derlenir
(`wasmJs` / Compose Multiplatform WebAssembly). Statik PWA dosyaları
`wasmJsBrowserDistribution` göreviyle üretilir:

```bash
./gradlew :composeApp:wasmJsBrowserDistribution
```

Çıktı `composeApp/build/dist/wasmJs/productionExecutable` altındadır. CI bu paketi GitHub Pages'e yayınlar:
`main` dalına her push sonrası ana depo için `https://mustafa-cetinkol.github.io/ots/`, fork'un `main`
(ya da `web-pwa`) dalına push sonrası `https://ege-kilavuz.github.io/ots/` adresinde yayınlanır
(Pages kaynağı **Settings → Pages → Source: GitHub Actions** olmalıdır; fork'ta bu ayar yapılmıştır).
Telefonda ya da bilgisayarda bu adres açılınca tarayıcı menüsünden
**"Uygulamayı yükle" / "Ana ekrana ekle"** ile uygulama gibi kurulabilir.

Web sürümünde:

- Ödevler, eşleşme grupları, hesap ve fotoğraf eşitleme Firebase üzerinden
  çalışır (telefon/masaüstü ile aynı hesap).
- Dosyalar (ayarlar, ödev verisi, fotoğraflar) tarayıcının `localStorage`
  alanında tutulur; tarayıcı verisi temizlenirse cihazdaki yerel kopya silinir
  (hesaba giriş yapıldıysa buluttan geri gelir).
- Kamerayla QR okuma, sesli yazma, haftalık bildirimler ve APK güncellemesi
  tarayıcıda desteklenmez; diğer özellikler ortaktır.
- Fotoğraflar seçildiğinde sıkıştırılarak yerel depoya yazılır.

## Geliştirme

Gradle 8.14.3 için JDK 21 gerekir (`JAVA_HOME` JDK 21 klasörüne ayarlanmalı ya da `-Dorg.gradle.java.home=<jdk21-yolu>` verilmeli). Android SDK yolu `local.properties` dosyasında (`sdk.dir=...`) belirtilir.

```bash
./gradlew :composeApp:compileKotlinDesktop   # masaüstü Kotlin derlemesi
./gradlew :composeApp:desktopTest            # birim testleri
./gradlew :composeApp:run                    # masaüstü uygulamasını çalıştır
./gradlew :composeApp:assembleDebug          # Android hata ayıklama APK
./gradlew :composeApp:assembleRelease        # Android sürüm APK
./gradlew :composeApp:packageMsi             # Windows MSI kurulumu
```

## Veri saklama

Ödevler ve fotoğraflar cihazın belge klasörü altında `ots_data/` içinde tutulur (Android: uygulamanın kendi veri klasörü, Windows: `Belgeler\ots_data`, iOS: uygulamanın Belgeler klasörü, Web: tarayıcı `localStorage`). Eşleşme ayarları aynı klasördeki `sync.json`, güncelleme kaynağı `update.json`, indirilen güncellemeler `updates/` klasöründe, haftalık ders programı `schedule.json`, kullanıcının eklediği kitap cevapları `book_answers.json` dosyasında saklanır. Ödeve eklenen kitap cevap(lar)ı ödevin kendi kaydına kopyalanır; böylece yedek, eşleşme ve dışa aktarmalarla birlikte taşınır. Eklenen fotoğraflar tüm platformlarda sıkıştırılmış JPEG olarak saklanır ve hesap/eşleşme üzerinden diğer cihazlara eşitlenir.

## Lisans

Bu proje **özel mülkiyetli, katkı amaçlı kaynak kodu erişimli** bir yazılımdır: tüm hakları saklıdır. Telif hakkı ve tüm fikri mülkiyet hakları © 2026 Mustafa Çetinkol ve Ege Kılavuz'a aittir. Kaynak kodu yalnızca Hak Sahipleri Mustafa Çetinkol ve Ege Kılavuz'a katkı vermek (PR hazırlamak) veya inceleme yapmak amacıyla indirilebilir, özel ortamda depolanabilir ve değiştirilebilir. Yazılımın tamamı veya değiştirilmiş bir kopyası **yayımlanamaz ve dağıtılamaz**; değişiklikler yalnızca PR olarak gönderilebilir. Diğer tüm kullanım, çoğaltma, dağıtma, yayınlama, satma ve alt lisanslama hakları yalnızca Hak Sahiplerinin her ikisinin de önceden yazılı izniyle kullanılabilir. Ayrıntılar için [LICENSE](LICENSE) dosyasına bakın.
