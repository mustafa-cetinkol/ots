package com.example.proje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.js.Js
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.Clock
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.HTMLInputElement
import org.w3c.files.File
import org.w3c.files.FileReader
import com.example.proje.util.base64Decode
import com.example.proje.util.base64Encode

/**
 * Web (PWA) platform katmanı: Ktor JS/fetch HTTP istemcisi, localStorage
 * tabanlı dosyalar, dosya seçiciler, indirme ve pano API'leri.
 */

actual class OtsHttpClient actual constructor() {
    private val client = HttpClient(Js) {
        engine {
            // Varsayılan fetch ayarları yeterli.
        }
    }

    actual suspend fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        contentType: String?,
    ): HttpResult {
        try {
            val upper = method.uppercase()
            return withTimeout(30_000) {
                val response: HttpResponse = client.request(url) {
                    this.method = HttpMethod.parse(upper)
                    for ((k, v) in headers) header(k, v)
                    if (contentType != null && headers.keys.none { it.equals("Content-Type", ignoreCase = true) }) {
                        header(HttpHeaders.ContentType, contentType)
                    }
                    if (body != null && upper != "GET" && upper != "HEAD") {
                        setBody(body)
                    }
                }
                val bytes: ByteArray = response.body<ByteArray>()
                val headerMap = LinkedHashMap<String, String>()
                for ((k, values) in response.headers.entries()) {
                    headerMap[k] = values.joinToString(",")
                }
                HttpResult(response.status.value, headerMap, bytes)
            }
        } catch (e: TimeoutCancellationException) {
            throw HttpTimeoutException(e.message ?: "timeout")
        } catch (e: HttpTimeoutException) {
            throw e
        } catch (e: Exception) {
            throw HttpNetworkException(e.message ?: "io")
        }
    }
}

actual fun otsIoDispatcher(): CoroutineDispatcher = Dispatchers.Default

actual fun platformDefaultDataRootPath(): String = "/ots_data"

actual fun secureRandomInt(bound: Int): Int {
    if (bound <= 1) return 0
    return kotlin.random.Random.nextInt(bound)
}

actual fun isAndroidPlatform(): Boolean = false

actual fun installApkUpdate(file: OtsFile): String? =
    "Web sürümünde APK kurulamaz. Uygulama tarayıcıdan veya ana ekrana eklenerek güncellenir."

actual fun openExternalUrl(url: String): Boolean = try {
    window.open(url, "_blank")
    true
} catch (e: Exception) {
    println("ÖTS: Bağlantı açılamadı: $e")
    false
}

actual fun copyToClipboard(text: String) {
    try {
        window.navigator.clipboard?.writeText(text)
    } catch (e: Exception) {
        println("ÖTS: Panoya kopyalanamadı: $e")
    }
}

actual fun shareText(text: String, subject: String): Boolean {
    copyToClipboard(text)
    return true
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Web'de sistem geri tuşu tarayıcıya aittir.
}

actual fun loadImageBitmap(file: OtsFile): ImageBitmap? = try {
    org.jetbrains.skia.Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
} catch (_: Exception) {
    null
}

private fun openFilePicker(
    accept: String,
    capture: Boolean,
    onFile: (File?) -> Unit,
) {
    val input = document.createElement("input") as HTMLInputElement
    input.type = "file"
    input.accept = accept
    if (capture) input.setAttribute("capture", "environment")
    input.style.display = "none"
    input.onchange = { _ ->
        val file = try {
            input.files?.item(0)
        } catch (_: Exception) {
            null
        }
        onFile(file)
    }
    document.body?.appendChild(input)
    input.click()
}

private fun readFileAsText(file: File, onDone: (String?) -> Unit) {
    try {
        val reader = FileReader()
        reader.onload = { _ ->
            // `as?` yerine toString: Kotlin/Wasm + Binaryen ref.test dogrulama hatasini onler.
            onDone(reader.result?.toString())
        }
        reader.onerror = { _ ->
            onDone(null)
        }
        reader.readAsText(file)
    } catch (_: Exception) {
        onDone(null)
    }
}

private fun readFileAsDataUrl(file: File, onDone: (String?) -> Unit) {
    try {
        val reader = FileReader()
        reader.onload = { _ ->
            onDone(reader.result?.toString())
        }
        reader.onerror = { _ ->
            onDone(null)
        }
        reader.readAsDataURL(file)
    } catch (_: Exception) {
        onDone(null)
    }
}

@Composable
actual fun rememberPhotoPicker(onPicked: (String?) -> Unit): PhotoPickerLauncher {
    val latestOnPicked by rememberUpdatedState(onPicked)
    return remember {
        object : PhotoPickerLauncher {
            private fun pick(capture: Boolean) {
                try {
                    openFilePicker("image/*", capture) { file ->
                        if (file == null) {
                            latestOnPicked(null)
                            return@openFilePicker
                        }
                        readFileAsDataUrl(file) { dataUrl ->
                            if (dataUrl == null) {
                                AppEnvironment.photoPickerError = "Fotoğraf okunamadı. Lütfen tekrar seç."
                                latestOnPicked(null)
                                return@readFileAsDataUrl
                            }
                            try {
                                val base64 = dataUrl.substringAfter(',', "")
                                if (base64.isEmpty()) {
                                    AppEnvironment.photoPickerError = "Seçilen dosya bir fotoğraf değil."
                                    latestOnPicked(null)
                                    return@readFileAsDataUrl
                                }
                                val rawBytes = base64Decode(base64)
                                val tmpDir = OtsFile("${platformDefaultDataRootPath()}/tmp")
                                // Önceki yarım kalmış seçimleri temizleyerek kota tüketimini önle.
                                try {
                                    tmpDir.delete()
                                } catch (_: Exception) {
                                }
                                val path = "${platformDefaultDataRootPath()}/tmp/pick_${
                                    Clock.System.now().toEpochMilliseconds()
                                }.jpg"
                                val attempts = listOf(1280 to 80, 1024 to 70, 800 to 58)
                                var saved = false
                                var formatFailed = false
                                for (attempt in attempts) {
                                    val compact = compressJpeg(rawBytes, attempt.first, attempt.second)
                                    if (compact == null) {
                                        formatFailed = true
                                        continue
                                    }
                                    try {
                                        OtsFile(path).writeBytes(compact)
                                        saved = true
                                        break
                                    } catch (e: Exception) {
                                        println("ÖTS: Fotoğraf kaydedilemedi (${attempt.first}px): $e")
                                        try {
                                            OtsFile(path).delete()
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                                if (saved) {
                                    latestOnPicked(path)
                                } else {
                                    AppEnvironment.photoPickerError = if (formatFailed) {
                                        "Bu fotoğraf biçimi tarayıcıda açılamadı. JPEG veya PNG bir fotoğraf seç."
                                    } else {
                                        "Fotoğraf kaydedilemedi: tarayıcı depolama alanı dolu. Gereksiz ödev fotoğraflarını silip tekrar dene."
                                    }
                                    latestOnPicked(null)
                                }
                            } catch (e: Exception) {
                                println("ÖTS: Fotoğraf kaydedilemedi: $e")
                                AppEnvironment.photoPickerError = "Fotoğraf kaydedilemedi: tarayıcı depolama alanı dolu olabilir."
                                latestOnPicked(null)
                            }
                        }
                    }
                } catch (e: Exception) {
                    println("ÖTS: Fotoğraf seçilemedi: $e")
                    latestOnPicked(null)
                }
            }

            override fun pickFromGallery() = pick(capture = false)

            override fun takePhoto() = pick(capture = true)

            override val canTakePhoto: Boolean = true
        }
    }
}

@Composable
actual fun rememberTextExportLauncher(onResult: (Boolean, String?) -> Unit): TextExportLauncher {
    val latest by rememberUpdatedState(onResult)
    return remember {
        object : TextExportLauncher {
            override fun save(suggestedName: String, mimeType: String, content: String) {
                try {
                    val base64 = base64Encode(content.encodeToByteArray())
                    val dataUrl = "data:$mimeType;base64,$base64"
                    val anchor = document.createElement("a") as HTMLAnchorElement
                    anchor.href = dataUrl
                    anchor.download = suggestedName
                    anchor.style.display = "none"
                    document.body?.appendChild(anchor)
                    anchor.click()
                    anchor.parentNode?.removeChild(anchor)
                    latest(true, suggestedName)
                } catch (e: Exception) {
                    println("ÖTS: Dosya kaydedilemedi: $e")
                    latest(false, null)
                }
            }
        }
    }
}

@Composable
actual fun rememberTextImportLauncher(onPicked: (String?) -> Unit): TextImportLauncher {
    val latest by rememberUpdatedState(onPicked)
    return remember {
        object : TextImportLauncher {
            override fun pick() {
                try {
                    openFilePicker(".json,.txt,.ics,application/json,text/plain,text/calendar", false) { file ->
                        if (file == null) {
                            latest(null)
                        } else {
                            readFileAsText(file) { text -> latest(text) }
                        }
                    }
                } catch (e: Exception) {
                    println("ÖTS: Dosya seçilemedi: $e")
                    latest(null)
                }
            }
        }
    }
}

@Composable
actual fun rememberSpeechInputLauncher(onResult: (String?) -> Unit): SpeechInputLauncher {
    val latest by rememberUpdatedState(onResult)
    return remember {
        object : SpeechInputLauncher {
            override val isAvailable: Boolean = false
            override fun start() {
                latest(null)
            }
        }
    }
}

@Composable
actual fun rememberQrScannerLauncher(onResult: (String?) -> Unit): QrScannerLauncher {
    val latest by rememberUpdatedState(onResult)
    return remember {
        object : QrScannerLauncher {
            override val isAvailable: Boolean = false
            override val label: String = "QR ile katıl"
            override val hint: String = "Eşleşme kodunu elle yazarak katılabilirsin."
            override fun start() {
                latest(null)
            }
        }
    }
}

actual fun decodeQrFromImage(path: String): String? = null

actual suspend fun recognizeTextFromImage(path: String): String? = null

actual fun refreshWidgets() {
    // Web'de ana ekran widget'ı yok.
}

@Composable
actual fun applySystemBarStyle(dark: Boolean) {
    // Web'de sistem çubuğu yok.
}
