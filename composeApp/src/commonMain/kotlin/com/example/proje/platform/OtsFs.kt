package com.example.proje.platform

/**
 * Platforma özel dosya sistemi işlemleri.
 * JVM/Android'de okio, web'de tarayıcı depolaması (localStorage) kullanılır.
 */
internal expect fun otsFsExists(path: String): Boolean

internal expect fun otsFsMkdirs(path: String)

internal expect fun otsFsDelete(path: String)

internal expect fun otsFsLength(path: String): Long

internal expect fun otsFsLastModified(path: String): Long

internal expect fun otsFsRead(path: String): ByteArray

internal expect fun otsFsWrite(path: String, bytes: ByteArray)

internal expect fun otsFsCopy(from: String, to: String)

internal expect fun otsFsMove(from: String, to: String)
