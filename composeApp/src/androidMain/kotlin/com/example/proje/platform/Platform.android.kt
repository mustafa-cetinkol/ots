package com.example.proje.platform

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.example.proje.widget.OtsWidgetProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

actual fun isAndroidPlatform(): Boolean = true

actual fun installApkUpdate(file: OtsFile): String? {
    return try {
        val ctx = PlatformContext.app
        val apkFile = File(file.path)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ctx.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${ctx.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(settings)
            return "Bilinmeyen kaynaklardan yükleme iznini açıp Kurulumu başlat'a tekrar dokun."
        }
        if (!apkFile.exists()) return "İndirilen güncelleme dosyası bulunamadı."
        val pm = ctx.packageManager
        if (apkPackageName(pm, apkFile) != ctx.packageName) {
            return "İndirilen dosya bu uygulamaya ait geçerli bir APK değil."
        }
        val installedSigners = apkSignerDigests(pm, file = null, packageName = ctx.packageName)
        val incomingSigners = apkSignerDigests(pm, file = apkFile, packageName = ctx.packageName)
        if (installedSigners.isNotEmpty() && incomingSigners.isNotEmpty() && installedSigners != incomingSigners) {
            return "Yüklü uygulama farklı bir imzayla kurulduğu için bu güncelleme doğrudan yüklenemedi. Uygulamayı bir kez kaldırıp güncellemeyi yeniden kurman gerekiyor; sonraki güncellemeler doğrudan yüklenecek."
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
        null
    } catch (e: Exception) {
        println("ÖTS: APK kurulum ekranı açılamadı: $e")
        "Kurulum ekranı açılamadı: ${e.message ?: "bilinmeyen hata"}"
    }
}

private fun apkPackageName(pm: PackageManager, file: File): String? {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNATURES)
    }
    return info?.packageName
}

private fun apkSignerDigests(pm: PackageManager, file: File?, packageName: String): Set<String> {
    val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_SIGNATURES
    }
    val info = try {
        if (file == null) pm.getPackageInfo(packageName, flag) else pm.getPackageArchiveInfo(file.absolutePath, flag)
    } catch (_: Exception) {
        null
    } ?: return emptySet()
    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signing = info.signingInfo ?: return emptySet()
        if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
    } else {
        @Suppress("DEPRECATION")
        info.signatures
    } ?: return emptySet()
    return signatures.mapNotNull { sig ->
        try {
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
            digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
        } catch (_: Exception) {
            null
        }
    }.toSet()
}

actual fun openExternalUrl(url: String): Boolean = try {
    val ctx = PlatformContext.app
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(intent)
    true
} catch (e: Exception) {
    println("ÖTS: Bağlantı açılamadı: $e")
    false
}

actual fun loadImageBitmap(file: OtsFile): ImageBitmap? = try {
    // Tam çözünürlüklü kamera/galeri görselleri önizlemede belleği tüketmesin.
    decodeBitmapFile(file.path, 1600)?.asImageBitmap()
} catch (_: Exception) {
    null
} catch (_: OutOfMemoryError) {
    null
}

actual fun copyToClipboard(text: String) {
    try {
        val ctx = PlatformContext.app
        val manager = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Eşleşme kodu", text))
    } catch (e: Exception) {
        println("ÖTS: Panoya kopyalanamadı: $e")
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

private fun copyUriToCache(context: Context, uri: Uri, dirName: String): String? {
    return try {
        val dir = File(context.cacheDir, dirName).apply { mkdirs() }
        var ext = ".jpg"
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val name = c.getString(0) ?: ""
                    val dot = name.lastIndexOf('.')
                    if (dot >= 0) {
                        val candidate = name.substring(dot).lowercase()
                        if (candidate.length <= 6) ext = candidate
                    }
                }
            }
        } catch (_: Exception) {
        }
        val target = File(dir, "pick_${System.currentTimeMillis()}$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        target.absolutePath
    } catch (e: Exception) {
        println("ÖTS: Fotoğraf kopyalanamadı: $e")
        null
    }
}

@Composable
actual fun rememberPhotoPicker(onPicked: (String?) -> Unit): PhotoPickerLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnPicked by rememberUpdatedState(onPicked)
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) {
            latestOnPicked(null)
        } else {
            scope.launch {
                val path = withContext(Dispatchers.IO) { copyUriToCache(context, uri, "picked") }
                latestOnPicked(path)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null) latestOnPicked(file.absolutePath) else latestOnPicked(null)
    }

    return remember(galleryLauncher, cameraLauncher) {
        object : PhotoPickerLauncher {
            override fun pickFromGallery() {
                try {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                } catch (e: Exception) {
                    println("ÖTS: Galeri açılamadı: $e")
                    latestOnPicked(null)
                }
            }

            override fun takePhoto() {
                try {
                    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                    val file = File(dir, "cap_${System.currentTimeMillis()}.jpg")
                    pendingCameraFile = file
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    cameraLauncher.launch(uri)
                } catch (e: Exception) {
                    println("ÖTS: Kamera açılamadı: $e")
                    latestOnPicked(null)
                }
            }

            override val canTakePhoto: Boolean = true
        }
    }
}

actual fun shareText(text: String, subject: String): Boolean {
    return try {
        val ctx = PlatformContext.app
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(chooser)
        true
    } catch (e: Exception) {
        println("ÖTS: Paylaşım açılamadı: $e")
        false
    }
}

@Composable
actual fun rememberTextExportLauncher(onResult: (Boolean, String?) -> Unit): TextExportLauncher {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onResult)
    var pendingContent by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val content = pendingContent
        pendingContent = null
        val uri = result.data?.data
        if (result.resultCode != Activity.RESULT_OK || uri == null || content == null) {
            latest(false, null)
            return@rememberLauncherForActivityResult
        }
        val ok = try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (e: Exception) {
            println("ÖTS: Dosya yazılamadı: $e")
            false
        }
        latest(ok, uri.toString())
    }
    return remember(launcher) {
        object : TextExportLauncher {
            override fun save(suggestedName: String, mimeType: String, content: String) {
                pendingContent = content
                try {
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = mimeType.ifBlank { "application/octet-stream" }
                        putExtra(Intent.EXTRA_TITLE, suggestedName)
                    }
                    launcher.launch(intent)
                } catch (e: Exception) {
                    println("ÖTS: Kaydetme penceresi açılamadı: $e")
                    pendingContent = null
                    latest(false, null)
                }
            }
        }
    }
}

@Composable
actual fun rememberTextImportLauncher(onPicked: (String?) -> Unit): TextImportLauncher {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            latest(null)
            return@rememberLauncherForActivityResult
        }
        try {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
            latest(text)
        } catch (e: Exception) {
            println("ÖTS: Dosya okunamadı: $e")
            latest(null)
        }
    }
    return remember(launcher) {
        object : TextImportLauncher {
            override fun pick() {
                try {
                    launcher.launch(arrayOf("application/json", "text/plain", "text/calendar", "application/octet-stream", "*/*"))
                } catch (e: Exception) {
                    println("ÖTS: Dosya seçici açılamadı: $e")
                    latest(null)
                }
            }
        }
    }
}

@Composable
actual fun rememberSpeechInputLauncher(onResult: (String?) -> Unit): SpeechInputLauncher {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onResult)
    val available = remember {
        try {
            context.packageManager.queryIntentActivities(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), 0).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val text = if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        } else {
            null
        }
        latest(text)
    }
    return remember(launcher, available) {
        object : SpeechInputLauncher {
            override val isAvailable: Boolean = available
            override fun start() {
                if (!available) {
                    latest(null)
                    return
                }
                try {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Ödevi söyle...")
                    }
                    launcher.launch(intent)
                } catch (e: Exception) {
                    println("ÖTS: Konuşma tanıma açılamadı: $e")
                    latest(null)
                }
            }
        }
    }
}

actual suspend fun recognizeTextFromImage(path: String): String? {
    return try {
        val file = File(path)
        if (!file.exists()) return null
        val ctx = PlatformContext.app
        val image = InputImage.fromFilePath(ctx, Uri.fromFile(file))
        suspendCancellableCoroutine { continuation ->
            try {
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(image)
                    .addOnSuccessListener { result -> continuation.resume(result.text) }
                    .addOnFailureListener { e ->
                        println("ÖTS: Metin tanıma hatası: $e")
                        continuation.resume(null)
                    }
            } catch (e: Exception) {
                println("ÖTS: Metin tanıma başlatılamadı: $e")
                continuation.resume(null)
            }
        }
    } catch (e: Exception) {
        println("ÖTS: Fotoğraftan metin çıkarılamadı: $e")
        null
    }
}

@Composable
actual fun rememberQrScannerLauncher(onResult: (String?) -> Unit): QrScannerLauncher {
    val latest by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ScanContract()) { result ->
        latest(result.contents)
    }
    return remember(launcher) {
        object : QrScannerLauncher {
            override val isAvailable: Boolean = true
            override val label: String = "QR ile katıl (kamera)"
            override val hint: String = "Kamerayı arkadaşının ekranındaki QR koda doğrult."
            override fun start() {
                try {
                    val options = ScanOptions().apply {
                        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        setPrompt("Eşleşme QR kodunu okut")
                        setBeepEnabled(true)
                        setOrientationLocked(false)
                        setBarcodeImageEnabled(false)
                    }
                    launcher.launch(options)
                } catch (e: Exception) {
                    println("ÖTS: QR tarayıcı açılamadı: $e")
                    latest(null)
                }
            }
        }
    }
}

/** Büyük fotoğraflarda belleği korumak için en fazla ~1600 px kenara küçültür. */
private fun decodeBitmapFile(path: String, maxSide: Int = 1600): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
            sample *= 2
        }
        BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        )
    } catch (e: Exception) {
        println("ÖTS: Görsel okunamadı: $e")
        null
    } catch (e: OutOfMemoryError) {
        println("ÖTS: Görsel için bellek yetersiz: $e")
        null
    }
}

actual fun decodeQrFromImage(path: String): String? {
    val bitmap = decodeBitmapFile(path) ?: return null
    val reader = MultiFormatReader()
    try {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        reader.setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to true,
            ),
        )
        return reader.decodeWithState(binary).text
    } catch (_: Exception) {
        return null
    } finally {
        reader.reset()
        try {
            bitmap.recycle()
        } catch (_: Exception) {
        }
    }
}

actual fun refreshWidgets() {
    try {
        OtsWidgetProvider.updateAll(PlatformContext.app)
    } catch (e: Exception) {
        println("ÖTS: Widget güncellenemedi: $e")
    }
}

@Composable
actual fun applySystemBarStyle(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        try {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val barColor = if (dark) android.graphics.Color.parseColor("#131218")
            else android.graphics.Color.parseColor("#FCF8FF")
            @Suppress("DEPRECATION")
            window.statusBarColor = barColor
            @Suppress("DEPRECATION")
            window.navigationBarColor = barColor
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        } catch (_: Exception) {
        }
    }
}
