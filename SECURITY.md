# Güvenlik Politikası

ÖTS – Ödev Takip Sistemi'nde bir güvenlik açığı bulduysan bunu **herkese açık issue olarak paylaşma**; lütfen aşağıdaki kanallardan özel olarak bildir.

## Desteklenen sürümler

| Sürüm | Destek |
| --- | --- |
| 1.0.x (`v1.0.0` ve sonrası) | ✅ |
| Daha eski sürümler / eski Flutter hâli | ❌ |

## Açık nasıl bildirilir

1. **GitHub özel bildirimi (tercih edilen):** Deponun **Security** sekmesi → **Report a vulnerability**. Bildirim yalnızca bakımcıya görünür.
2. **E-posta:** `egela7863@gmail.com` veya `mustafacetinkol7070@gmail.com` — konu satırına `[SECURITY] ÖTS` yaz.

Bildirimde şunları eklemen işi hızlandırır: etkilenen sürüm (APK/masaüstü), adımlar, beklenen ve gerçek davranış, varsa ekran görüntüsü veya kavram kanıtı.

## Yanıt süresi

- Bildirimi **7 gün içinde** yanıtlamaya çalışıyoruz.
- Düzeltme yayınlandığında, isteğine göre adını anarız ya da anonim kalırız.

## Gizli bilgiler ve imzalama

- İmzalama anahtarı (keystore) ve parolaları **depoda tutulmaz**; GitHub Actions sırlarında saklanır. Depoya anahtar, parola ya da `.jks`/`.keystore` dosyası eklemeyin.
- Daha önce depoda bulunan eski güncelleme anahtarı herkese açık hâle geldiği için iptal edilmiş kabul edilir; sürümler yeni bir anahtarla imzalanır.
- Depoya gömülü Firebase Web API anahtarı istemci tarafında herkese açıktır; erişim Firestore kurallarıyla korunur.

## Kapsam

Kapsam içi:

- Uygulama kodu (Kotlin / Compose Multiplatform) ve yerel veri saklama (`ots_data/`, `sync.json`).
- Eşleşme (ortak ödev) senkronizasyonu ve **Firestore güvenlik kuralları** — ör. başka bir grubun verisini okuma/yazma, kural atlatma.
- İmzalama ve güncelleme akışı — ör. imza doğrulamasını atlatma, sahte güncelleme APK'sı kabul ettirme.

Kapsam dışı:

- Depoya gömülü **Firebase Web API anahtarı**. Bu değer istemci tarafında herkese açıktır; gizli bilgi sayılmaz. Erişim Firestore kurallarıyla korunur.
- Üçüncü taraf bağımlılıklarındaki (Compose, OkHttp, Firebase SDK vb.) açıklar — bunları ilgili projeye bildir.
- Kendi cihazında root/jailbreak ile yaptığın değişiklikler, sosyal mühendislik ve hizmet dışı bırakma (DoS) denemeleri.

## Teşekkür

Sorumlu açıklama (responsible disclosure) yapan herkese teşekkürler: lütfen düzeltme yayınlanmadan önce açığı kamuya açıklama.
