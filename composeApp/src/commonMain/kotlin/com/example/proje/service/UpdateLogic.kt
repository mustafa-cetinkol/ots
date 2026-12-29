package com.example.proje.service

import com.example.proje.util.*

import com.example.proje.util.arrayOrNull
import com.example.proje.util.stringOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Uygulama içi güncellemelerin alındığı GitHub deposu. */
enum class UpdateSource(val repo: String, val label: String, val detail: String) {
    UPSTREAM(
        repo = "mustafa-cetinkol/ots",
        label = "Ana depo",
        detail = "Mustafa Çetinkol'un resmî sürümleri",
    ),
    FORK(
        repo = "ege-kilavuz/ots",
        label = "Fork",
        detail = "Ege Kılavuz'un çatalındaki sürümler",
    );

    companion object {
        fun fromKey(key: String?): UpdateSource =
            entries.firstOrNull { it.name == key } ?: UPSTREAM
    }
}

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long,
)

data class ReleaseInfo(
    val tag: String,
    val name: String,
    val notes: String,
    val publishedAt: String,
    val htmlUrl: String,
    val assets: List<ReleaseAsset>,
) {
    val versionLabel: String get() = tag.ifBlank { name }
}

private val VERSION_PATTERN = Regex("^[vV]?(\\d+(?:\\.\\d+)*)")

/** "v1.0.10" → [1, 0, 10]; sürüm biçimi değilse boş liste. */
fun parseVersion(tag: String): List<Int> {
    val match = VERSION_PATTERN.find(tag.trim()) ?: return emptyList()
    val core = match.groupValues[1]
    if (core.isEmpty()) return emptyList()
    return core.split('.').mapNotNull { it.toIntOrNull() }
}

/** [remote] sürümü [current] sürümünden yeni mi? (örn. v1.0.10 > 1.0.2) */
fun isNewerVersion(remote: String, current: String): Boolean {
    val r = parseVersion(remote)
    val c = parseVersion(current)
    if (r.isEmpty() || c.isEmpty()) return false
    val size = maxOf(r.size, c.size)
    for (i in 0 until size) {
        val rv = r.getOrElse(i) { 0 }
        val cv = c.getOrElse(i) { 0 }
        if (rv != cv) return rv > cv
    }
    return false
}

/** GitHub Releases API yanıtını [ReleaseInfo]'ya çevirir; `tag_name` yoksa null. */
fun parseRelease(json: JsonObject): ReleaseInfo? {
    val tag = json.stringOrNull("tag_name")?.trim().orEmpty()
    if (tag.isEmpty()) return null
    return ReleaseInfo(
        tag = tag,
        name = json.stringOrNull("name") ?: tag,
        notes = json.stringOrNull("body").orEmpty(),
        publishedAt = json.stringOrNull("published_at").orEmpty(),
        htmlUrl = json.stringOrNull("html_url").orEmpty(),
        assets = parseAssets(json),
    )
}

private fun parseAssets(json: JsonObject): List<ReleaseAsset> {
    val array: JsonArray = json.arrayOrNull("assets") ?: return emptyList()
    return array.mapNotNull { item ->
        val obj = item as? JsonObject ?: return@mapNotNull null
        val url = obj.stringOrNull("browser_download_url") ?: return@mapNotNull null
        val name = obj.stringOrNull("name") ?: return@mapNotNull null
        val size = (obj["size"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
        ReleaseAsset(name = name, downloadUrl = url, size = size)
    }
}

/** Release içindeki kurulabilir APK'yı seçer (önce adında "release" geçen, sonra ilk APK). */
fun pickApkAsset(assets: List<ReleaseAsset>): ReleaseAsset? {
    val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
    return apks.firstOrNull { it.name.contains("release", ignoreCase = true) }
        ?: apks.firstOrNull()
}

/** İndirme için güvenli dosya adı üretir (yol ayırıcıları ve tehlikeli karakterler temizlenir). */
fun safeAssetFileName(name: String): String {
    val base = name.substringAfterLast('/').substringAfterLast('\\').trim()
    val cleaned = base.map { ch ->
        if (ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-' || ch == '+') ch else '_'
    }.joinToString("")
    val result = cleaned.trim('.', ' ')
    return if (result.isBlank()) "guncelleme.apk" else result
}

/** Dosya boyutunu okunabilir biçime çevirir (örn. "2.5 MB"). */
fun formatFileSize(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes >= 1024L * 1024L -> {
        val tenths = ((bytes / (1024.0 * 1024.0)) * 10.0 + 0.5).toLong()
        "${tenths / 10}.${tenths % 10} MB"
    }
    bytes >= 1024L -> "${(bytes + 512) / 1024} KB"
    else -> "$bytes B"
}
