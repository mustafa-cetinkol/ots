# Katkı Rehberi

ÖTS – Ödev Takip Sistemi'ne katkıda bulunmak istediğine seviniriz! Bu rehber,
hataları nasıl bildireceğini, değişiklikleri nasıl geliştirilip test edeceğini
ve pull request (PR) akışını anlatır.

Bu proje [Davranış Kuralları](CODE_OF_CONDUCT.md) ve [katkı amaçlı kaynak kodu
lisansı](LICENSE) altındadır. Lisans gereği kaynak kodu yalnızca Hak Sahipleri
Mustafa Çetinkol ve Ege Kılavuz'a katkı vermek (pull request hazırlamak) veya
inceleme yapmak amacıyla indirilebilir, özel ortamda depolanabilir ve
değiştirilebilir. Yazılımın tamamı veya değiştirilmiş bir kopyası **yayımlanamaz
ve dağıtılamaz**; değişiklikler yalnızca PR olarak gönderilebilir. Katkı vererek
bu belgeyi kabul etmiş ve gönderdiğin katkıların (kod, belge, tasarım) bu
projenin Hak Sahipleri Mustafa Çetinkol ve Ege Kılavuz'a ait olmasını kabul
etmiş sayılırsın. Lisans hakkındaki sorularını PR yorumu üzerinden sorabilirsin.

## İletişim ve bildirim

- **Hata / öneri:** GitHub'ın issue formlarını kullan:
  [yeni hata bildirimi](https://github.com/mustafacetinkol7070/ots/issues/new?template=bug_report.yml)
  ·
  [yeni özellik önerisi](https://github.com/mustafacetinkol7070/ots/issues/new?template=feature_request.yml)
- **Güvenlik açığı:** Lütfen **issue açma**; [SECURITY.md](SECURITY.md) içindeki
  özel bildirim yollarını kullan.
- **Genel sorular:** PR yorumu ya da issue üzerinden yazabilirsin.

Issue açmadan önce benzer bir kaydın var olup olmadığına göz atman işi hızlandırır.

## Geliştirme ortamı

Gereksinimler:

- **JDK 21** (ör. Eclipse Temurin / Adoptium 21)
- **Android SDK** (`ANDROID_HOME` veya `local.properties` içinde `sdk.dir`; uygulama Android 10 / API 29 ve sonrasını destekler)
- İnternet bağlantısı (ilk Gradle indirmeleri için)

Kurulum:

```bash
git clone https://github.com/mustafacetinkol7070/ots.git
cd ots
```

JDK 21 kullanmak için:

```bash
# Windows (PowerShell)
$env:JAVA_HOME = "C:\path\to\jdk-21"

# macOS / Linux
export JAVA_HOME=/path/to/jdk-21
```

## Sık kullanılan komutlar

```bash
./gradlew :composeApp:compileKotlinDesktop   # masaüstü Kotlin derlemesi
./gradlew :composeApp:desktopTest            # birim testleri
./gradlew :composeApp:run                    # masaüstü uygulamasını çalıştır
./gradlew :composeApp:assembleDebug          # Android hata ayıklama APK
./gradlew :composeApp:assembleRelease        # Android sürüm APK
./gradlew :composeApp:packageMsi             # Windows MSI kurulumu
```

Android derlemesi için `compileDebugKotlinAndroid` görevini de çalıştırabilirsin.

## Değişiklik akışı

1. Depoyu fork'la ve kendi fork'unu klonla.
2. `main` üzerinden açıklayıcı isimli bir dal aç:
   `git switch -c fix/takvim-gun-secimi`
3. Değişikliğini küçük, odaklı commit'lerle yap.
4. PR göndermeden önce testleri ve derlemeyi çalıştır.
5. `main`'e karşı PR aç; PR şablonundaki maddeleri doldur ve ekran
   görüntüsü/çıktı eklemeyi unutma.
6. İnceleme yorumlarını aynı dalda yeni commit'lerle gider.

Bir PR'ın birleşebilmesi için:

- Masaüstü derlemesi ve testleri geçmeli (`desktopTest`).
- Android Kotlin derlemesi geçmeli (`compileDebugKotlinAndroid`).
- Davranış değişikliği varsa test eklenmiş olmalı.
- Arayüz metinleri Türkçe olmalı; mevcut tasarım ve ekran akışı korunmalı.

## Kod stili

- Kotlin resmi kod stili (4 boşluk girinti, `./gradlew` ile uyumlu).
- Uygulama kodu `composeApp/src/commonMain` altında; platforma özel kod
  `jvmCommonMain` / `androidMain` / `desktopMain` / `wasmJsMain` altında tutulur.
- Yeni bağımlılık eklemeden önce mevcutları kullanmayı tercih et.
- Kullanıcıya görünen tüm metinler Türkçe ve mevcut üslupla uyumlu olmalı.
- Kişisel veri, anahtar veya sır içeren dosyaları commit'leme. Sürüm imzalama anahtarı ortam değişkenleri/Gradle özellikleriyle verilir (`OTS_KEYSTORE_FILE`, `OTS_STORE_PASSWORD`, `OTS_KEY_ALIAS`, `OTS_KEY_PASSWORD`).
- Arayüz değişikliklerinde [ACCESSIBILITY.md](ACCESSIBILITY.md) kurallarına uy.

## Commit mesajları

- Kısa, emir kipiyle yazılmış özet (ör. `Bildirim saatini düzelt`).
- Gerekirse 2. satırda nedenini açıkla.
- İlgili issue'ya referans ver: `Fixes #12`.

## Sorun mu var?

Kurulum, derleme ya da testlerle ilgili takıldığın bir yer olursa çekinmeden
issue aç; hangi adımda, hangi hatayla karşılaştığını yazman yeterli.
