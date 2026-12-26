# Play Store'a Yükleme (AAB) Hazırlığı

ÖTS'nin Android sürümü artık R8 küçültme ve kaynak daraltma etkin olarak
derlenebilir. Play Store'a yükleme için `.aab` (Android App Bundle) dosyası
gerekir.

## 1. Yükleme anahtarı oluştur

Play Console, uygulamanın imzalanması için kalıcı bir yükleme anahtarı ister
(uygulama güncellemelerinde aynı anahtar kullanılmalıdır):

```powershell
keytool -genkeypair -v -keystore ots-upload.jks -alias ots-upload `
  -keyalg RSA -keysize 2048 -validity 10000
```

`ots-upload.jks` dosyasını ve parolalarını **kesinlikle depoya eklemeyin**.

## 2. Yerel AAB derlemesi

İmzalama anahtarı depoda tutulmaz; `release` derlemesi ortam değişkenleri ya da
Gradle özellikleriyle verilen anahtarla imzalanır. Play Store yüklemesi için
yükleme anahtarıyla imzalı AAB üretin:

```powershell
.\gradlew.bat :composeApp:bundleRelease `
  -POTS_KEYSTORE_FILE=ots-upload.jks `
  -POTS_STORE_PASSWORD=<parola> `
  -POTS_KEY_ALIAS=ots-upload `
  -POTS_KEY_PASSWORD=<parola>
```

Çıktı: `composeApp/build/outputs/bundle/release/composeApp-release.aab`

`release` derlemesi R8 tarafından küçültülür (`isMinifyEnabled = true`,
`isShrinkResources = true`); kurallar `composeApp/proguard-rules.pro` içindedir.

## 3. Play Console kontrol listesi

- [ ] Yükleme anahtarı güvenli bir yerde yedeklendi.
- [ ] `composeApp/build.gradle.kts` içindeki `versionCode` her yüklemede artırıldı
      (CI her `main` push'unda `versionName` ve `versionCode` değerlerini otomatik artırır).
- [ ] Uygulama ikonu 512×512 PNG olarak Play Console'a yüklendi (mevcut
      `mipmap-xxxhdpi/ic_launcher.png` kaynak olarak kullanılabilir).
- [ ] Ekran görüntüleri (telefon) ve kısa/uzun açıklama hazırlandı.
- [ ] Gizlilik politikası bağlantısı eklendi (uygulama yalnızca eşleşme/hesap
      senkronizasyonu için Firebase kullanır; fotoğraf ve ödevler cihazda tutulur).
- [ ] Veri güvenliği formu dolduruldu: e-posta adresi ve grup kodu isteğe bağlı
      olarak Firebase Firestore'a gönderilir; bildirim izni, mikrofon (sesle ekleme),
      kamera (fotoğraf çekme, eşleşme QR kodunu okutma) izinleri açıklanır.
- [ ] `bundleRelease` çıktısı Play Console'a yüklendi ve kapalı test kanalında denendi.

## 4. Sürüm notları

Sürüm notları GitHub Releases üzerinden CI tarafından otomatik oluşturulur;
Play Console için aynı notlar kullanılabilir.
