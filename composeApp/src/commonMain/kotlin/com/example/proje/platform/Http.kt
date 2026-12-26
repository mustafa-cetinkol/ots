package com.example.proje.platform

import kotlinx.coroutines.CoroutineDispatcher

/** Platforma uygun G/Ç dispatcher'ı (JVM'de Dispatchers.IO, diğerlerinde Default). */
expect fun otsIoDispatcher(): CoroutineDispatcher

/** Platformdan bağımsız HTTP yanıtı. */
class HttpResult(
    val code: Int,
    val headers: Map<String, String>,
    val body: ByteArray,
) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

    val bodyText: String get() = body.decodeToString()
}

/** İstek zaman aşımına uğradı. */
class HttpTimeoutException(message: String) : Exception(message)

/** Ağa bağlanılamadı ya da bağlantı koptu. */
class HttpNetworkException(message: String) : Exception(message)

/**
 * HTTP istemcisi: JVM/Android'de OkHttp, web'de fetch (Ktor JS). Askıya alan
 * bir API'dir; çağıran taraf uygun dispatcher'da çalıştırmalıdır.
 */
expect class OtsHttpClient() {
    suspend fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        contentType: String? = null,
    ): HttpResult
}
