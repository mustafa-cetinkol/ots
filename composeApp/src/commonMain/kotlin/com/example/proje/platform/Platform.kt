package com.example.proje.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** Cihazın veri klasörü (Android: filesDir/ots_data, masaüstü: Belgeler/ots_data, iOS: Belgeler/ots_data). */
object AppPaths {
    private var customRoot: OtsFile? = null

    fun setRoot(dir: OtsFile) {
        customRoot = dir
    }

    fun setRoot(path: String) {
        customRoot = OtsFile(path)
    }

    val root: OtsFile
        get() = customRoot ?: OtsFile(platformDefaultDataRootPath())

    val photosDir: OtsFile get() = OtsFile(root, "photos")
    val dataFile: OtsFile get() = OtsFile(root, "homeworks.json")
    val syncFile: OtsFile get() = OtsFile(root, "sync.json")
    val updatesDir: OtsFile get() = OtsFile(root, "updates")
}

/** Platformun varsayılan veri kök yolu. */
expect fun platformDefaultDataRootPath(): String

/** Kriptografik olarak güvenli olması beklenen 0..bound-1 arası rastgele sayı. */
expect fun secureRandomInt(bound: Int): Int

/** Yerel bildirim planlayıcı; Android'de AlarmManager, iOS'ta UNUserNotificationCenter, masaüstünde bildirim yok. */
interface NotificationScheduler {
    fun init()
    fun cancelAll()
    fun schedule(id: Int, triggerAtMillis: Long, title: String, body: String)

    /** Günlük sabah özeti bildirimini açar/kapatır. */
    fun scheduleDailySummary(enabled: Boolean, hour: Int, minute: Int)
}

object NoopNotificationScheduler : NotificationScheduler {
    override fun init() {}
    override fun cancelAll() {}
    override fun schedule(id: Int, triggerAtMillis: Long, title: String, body: String) {}
    override fun scheduleDailySummary(enabled: Boolean, hour: Int, minute: Int) {}
}

object AppEnvironment {
    var notificationScheduler: NotificationScheduler = NoopNotificationScheduler

    /** Fotoğraf seçici/kaydetme sırasında oluşan kullanıcıya gösterilecek son hata. */
    var photoPickerError: String? = null
}

/** Fotoğraf seçici başlatıcı. */
interface PhotoPickerLauncher {
    fun pickFromGallery()
    fun takePhoto()
    val canTakePhoto: Boolean
}

@Composable
expect fun rememberPhotoPicker(onPicked: (String?) -> Unit): PhotoPickerLauncher

/** Platforma özel sistem geri tuşu yakalama. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Platforma özel dosyadan resim yükleme. */
expect fun loadImageBitmap(file: OtsFile): ImageBitmap?

/** Panoya metin kopyalar. */
expect fun copyToClipboard(text: String)

/** Platformda APK indirip kurabilir mi (Android'de true, masaüstü/iOS'ta false)? */
val supportsApkInstall: Boolean get() = isAndroidPlatform()

expect fun isAndroidPlatform(): Boolean

/**
 * İndirilen APK dosyasını sistem güncelleyicisiyle açar.
 * Başarılıysa null, aksi halde kullanıcıya gösterilecek hata metnini döndürür.
 */
expect fun installApkUpdate(file: OtsFile): String?

/** Harici bağlantıyı tarayıcıda açar. */
expect fun openExternalUrl(url: String): Boolean

/** Metni sistem paylaşım menüsüyle paylaşır (masaüstünde panoya kopyalar). */
expect fun shareText(text: String, subject: String = "ÖTS"): Boolean

/** Metin dosyası (JSON yedek, ICS takvim) kaydetme başlatıcısı. */
interface TextExportLauncher {
    fun save(suggestedName: String, mimeType: String, content: String)
}

@Composable
expect fun rememberTextExportLauncher(onResult: (Boolean, String?) -> Unit): TextExportLauncher

/** Metin dosyası seçip içeriğini okuyan başlatıcı. */
interface TextImportLauncher {
    fun pick()
}

@Composable
expect fun rememberTextImportLauncher(onPicked: (String?) -> Unit): TextImportLauncher

/** Sesle metin girişi başlatıcı (Android'de konuşma tanıma, masaüstü/iOS'ta yok). */
interface SpeechInputLauncher {
    val isAvailable: Boolean
    fun start()
}

@Composable
expect fun rememberSpeechInputLauncher(onResult: (String?) -> Unit): SpeechInputLauncher

/** Fotoğraftaki metni tanır (Android'de ML Kit, iOS'ta Vision, masaüstünde null). */
expect suspend fun recognizeTextFromImage(path: String): String?

/** QR kod tarayıcı başlatıcı (Android'de kamera, masaüstü/iOS'ta resim dosyası seçimi). */
interface QrScannerLauncher {
    val isAvailable: Boolean

    /** Düğmede ve yönlendirme metninde gösterilecek kısa etiket. */
    val label: String

    /** Kullanıcıya tarama öncesi gösterilecek ipucu. */
    val hint: String

    fun start()
}

@Composable
expect fun rememberQrScannerLauncher(onResult: (String?) -> Unit): QrScannerLauncher

/**
 * Bir görsel dosyasındaki QR kodunu çözer (Android, masaüstü ve iOS).
 * QR yoksa ya da okunamazsa null döner.
 */
expect fun decodeQrFromImage(path: String): String?

/** Android ana ekran widget'larını günceller (masaüstü/iOS'ta etkisiz). */
expect fun refreshWidgets()

/** Sistem çubuklarını (durum çubuğu, gezinme çubuğu) koyu/açık temaya uyarlar. */
@Composable
expect fun applySystemBarStyle(dark: Boolean)
