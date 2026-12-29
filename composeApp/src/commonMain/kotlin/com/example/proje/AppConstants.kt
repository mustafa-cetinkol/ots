package com.example.proje

import com.example.proje.util.*

/** Uygulamanın kısa adı (logo, başlık, bildirimlerde kullanılır). */
const val kAppName = "ÖTS"

/** Uygulamanın açık adı. */
const val kAppLongName = "Ödev Takip Sistemi"

/**
 * Uygulama sürümü. `composeApp/build.gradle.kts` içindeki `versionName` /
 * `versionCode` (ve masaüstü `packageVersion`) değerleriyle aynı tutulmalıdır;
 * uygulama içi güncelleme denetimi bu değerleri kullanır.
 */
const val kAppVersionName = "1.0.19"
const val kAppVersionCode = 20

/**
 * Uygulamayla birlikte gelen sabit Firebase projesi (`ots-odev`).
 * Kullanıcıların eşleşme ve hesap özelliği için Project ID / API Key girmesine
 * gerek kalmaz. Boş bırakılırsa uygulama **Eşleşme** sekmesinde Firebase
 * kurulum ekranını gösterir.
 * (Web API anahtarı Firebase için gizli bir değer değildir; erişim Firestore
 * güvenlik kurallarıyla korunur.)
 */
const val kFirebaseProjectId = "ots-odev-83cd8"
const val kFirebaseApiKey = "AIzaSyD9y7QJ8aIBj8DTqPMgWj0vrqgRB1Kbyqg"

/** Uygulamada sabit bir Firebase projesi tanımlı mı? */
val kHasBuiltInFirebase: Boolean = kFirebaseProjectId.isNotBlank() && kFirebaseApiKey.isNotBlank()

/**
 * "Ödev Ekle" formundaki ders önerileri (hızlı seçim için).
 *
 * Kaynak: Millî Eğitim Bakanlığı Türkiye Yüzyılı Maarif Modeli öğretim programları
 * (ilkokul, ortaokul ve lise zorunlu dersleri, seçmeli dersler, din eğitimi/AİHL,
 * güzel sanatlar ve spor liseleri, özel eğitim ve yaşayan diller).
 * Listenin ilk [kCollapsedSubjectCount] dersi formda başlangıçta görünür;
 * kalanlar "Tüm dersleri göster" ile açılır.
 */
val kMaarifSubjects: List<String> = listOf(
    // Ortak dersler (formda başlangıçta görünenler)
    "Türkçe",
    "Türk Dili ve Edebiyatı",
    "Matematik",
    "Fen Bilimleri",
    "Fizik",
    "Kimya",
    "Biyoloji",
    "Sosyal Bilgiler",
    "Tarih",
    "Coğrafya",
    "Felsefe",
    "İngilizce",
    // Ortak dersler (devamı)
    "Hayat Bilgisi",
    "T.C. İnkılap Tarihi ve Atatürkçülük",
    "Din Kültürü ve Ahlak Bilgisi",
    "Almanca",
    "Fransızca",
    "Arapça",
    "Bilişim Teknolojileri ve Yazılım",
    "Teknoloji ve Tasarım",
    "Beden Eğitimi ve Oyun",
    "Beden Eğitimi ve Spor",
    "Görsel Sanatlar",
    "Müzik",
    "Sağlık Bilgisi ve Trafik Kültürü",
    "Demokrasi ve İnsan Hakları",
    "Temel Matematik",
    "Türk İşaret Dili",
    "Çince",
    "İspanyolca",
    "Rusça",
    "Japonca",
    // Seçmeli dersler ve beceri dersleri
    "Afet Bilinci",
    "Ahlak ve Vatandaşlık Eğitimi",
    "Astronomi ve Uzay Bilimleri",
    "Bağımsız Yaşam Becerileri",
    "Çağdaş Türk ve Dünya Tarihi",
    "Çevre Eğitimi ve İklim Değişikliği",
    "Dijital Sanatlar",
    "Düşünme Eğitimi",
    "Görgü Kuralları ve Nezaket",
    "Hukuk ve Adalet",
    "İklim Çevre ve Yenilikçi Çözümler",
    "İletişim Becerileri",
    "İslam Bilim Tarihi",
    "Kültür ve Medeniyetimize Yön Verenler",
    "Masal ve Destanlarımız",
    "Matematik Uygulamaları",
    "Matematik ve Bilim Uygulamaları",
    "Medya Okuryazarlığı",
    "Okul Temelli Sosyal Sorumluluk Çalışmaları",
    "Okuma Becerileri",
    "Proje Tasarımı ve Uygulamaları",
    "Psikoloji",
    "Robotik Kodlama",
    "Sosyal Bilim Çalışmaları",
    "Sosyoloji",
    "Şehrimiz",
    "Temel Yaşam Becerileri",
    "Türk Kültür ve Medeniyet Tarihi",
    "Türk Sosyal Hayatında Aile",
    "Yapay Zekâ Uygulamaları",
    "Yazarlık ve Yazma Becerileri",
    // Din eğitimi / Anadolu İmam Hatip Lisesi dersleri
    "Akaid",
    "Din Eğitimi",
    "Din Musikisi",
    "Dinler Tarihi",
    "Ebru",
    "Fıkıh",
    "Hadis",
    "Hadis Metinleri",
    "Hitabet ve Mesleki Uygulama",
    "Hüsn-i Hat",
    "Hüsn-i Hat Yazı Çeşitleri",
    "İslam Felsefesi",
    "İslam'da Çocuk Eğitimi",
    "Kelam",
    "Kur'an-ı Kerim",
    "Kur'an'ın Ana Konuları",
    "Mesleki Arapça",
    "Peygamberimizin Hayatı",
    "Siyer",
    "Tasavvuf Kültürü",
    "Tefsir",
    "Temel Dinî Bilgiler",
    "Tezhip",
    // Müzik ve güzel sanatlar dersleri
    "Bağlama",
    "Bireysel Çalgı Eğitimi (Bağlama)",
    "Bireysel Çalgı Eğitimi (Flüt)",
    "Bireysel Çalgı Eğitimi (Gitar)",
    "Bireysel Çalgı Eğitimi (Kanun)",
    "Bireysel Çalgı Eğitimi (Kaval)",
    "Bireysel Çalgı Eğitimi (Keman)",
    "Bireysel Çalgı Eğitimi (Ney)",
    "Bireysel Çalgı Eğitimi (Piyano)",
    "Bireysel Çalgı Eğitimi (Ud)",
    "Bireysel Çalgı Eğitimi (Viyola)",
    "Bireysel Çalgı Eğitimi (Viyolonsel)",
    "Bireysel Ses Eğitimi",
    "Çalgı Eğitimi Bağlama",
    "Çalgı Eğitimi Kanun",
    "Çalgı Eğitimi Piyano",
    "Çalgı Eğitimi Ud",
    "Çalgı Toplulukları",
    "Çalgı Toplulukları Türk Müziği",
    "Endüstriyel Tasarım",
    "Geleneksel Sanatlar",
    "Geleneksel Türk Sanatları",
    "Halk Oyunları",
    "Kanun",
    "Koro ve Repertuvar",
    "Müzik Kültürü",
    "Müzik Tarihi",
    "Müziksel İşitme Okuma ve Yazma",
    "Piyano",
    "Ritim Eğitimi ve Halk Oyunları",
    "Seçmeli Müzik (Bağlama)",
    "Seçmeli Müzik (Genel Müzik Eğitimi)",
    "Seçmeli Müzik (Gitar)",
    "Seçmeli Müzik (Keman)",
    "Seçmeli Müzik (Piyano)",
    "Seçmeli Müzik (Türk Halk Müziği Koro)",
    "Seçmeli Müzik (Ud)",
    "Türk Dünyası ve Türk İslam Musikisi",
    "Türk Müziği Koro ve Repertuvarı",
    "Türk Müziği Teori ve Uygulamaları",
    "Ud",
    // Beden eğitimi, spor ve oyun dersleri
    "Beden Eğitimi Oyun ve Müzik",
    "Beden Eğitimi Oyun ve Spor",
    "Beden Eğitimi ve Sporun Temelleri",
    "Çocuklarda Atletik Performans Uygulamaları",
    "Genel Jimnastik",
    "Kapsamlı Spor Eğitimi",
    "Oyun ve Oyun Etkinlikleri (Drama)",
    "Oyun ve Oyun Etkinlikleri (Geleneksel Oyunlar)",
    "Oyun ve Oyun Etkinlikleri (Satranç)",
    "Oyun ve Oyun Etkinlikleri (Zekâ Oyunları)",
    "Oyun ve Taktiksel Farkındalık",
    "Spor ve Beslenme",
    "Spor ve Fiziki Etkinlikler",
    "Takım Sporları",
    "Temel Spor Eğitimi",
    // Özel eğitim ve destek dersleri
    "Hayat Bilgisi ve Günlük Yaşam Becerileri",
    "Sağlıklı Yaşam ve Güvenlik Becerileri",
    "Sosyal Beceriler",
    "Toplumsal Uyum Becerileri",
    // Yabancı dil ve yaşayan diller
    "Çoklu Yabancı Dil Eğitim Modeli Almanca",
    "Çoklu Yabancı Dil Eğitim Modeli İngilizce",
    "İngilizce Hazırlık Sınıfı Bulunan Kurumlar",
    "Yaşayan Diller ve Lehçeler (Abazaca)",
    "Yaşayan Diller ve Lehçeler (Adigece)",
    "Yaşayan Diller ve Lehçeler (Arnavutça)",
    "Yaşayan Diller ve Lehçeler (Boşnakça)",
    "Yaşayan Diller ve Lehçeler (Gürcüce)",
    "Yaşayan Diller ve Lehçeler (Kurmancca)",
    "Yaşayan Diller ve Lehçeler (Lazca)",
    "Yaşayan Diller ve Lehçeler (Zazaca)",
)

/** Formda başlangıçta gösterilen ders sayısı (kalanı "Tüm dersleri göster" ile açılır). */
const val kCollapsedSubjectCount: Int = 12
