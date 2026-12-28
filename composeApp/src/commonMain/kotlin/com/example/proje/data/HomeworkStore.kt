package com.example.proje.data

import kotlinx.datetime.Clock

import com.example.proje.util.*

import androidx.compose.runtime.mutableStateOf
import com.example.proje.model.Homework
import com.example.proje.model.Subtask
import com.example.proje.model.newId
import com.example.proje.platform.AppPaths
import com.example.proje.platform.refreshWidgets
import com.example.proje.service.NotificationService
import com.example.proje.service.SyncService
import com.example.proje.util.arrayOrNull
import com.example.proje.util.dateKey
import com.example.proje.util.daysFromToday
import com.example.proje.util.isoMillis
import com.example.proje.util.parseInstantOrNull
import com.example.proje.util.stringOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.example.proje.platform.OtsFile
import com.example.proje.platform.compressJpeg
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** Ödevlerin cihazdaki tek kaynağı. */
class HomeworkStore private constructor() {
    companion object {
        val instance: HomeworkStore by lazy { HomeworkStore() }
    }

    private val items = ArrayList<Homework>()
    private val versionState = mutableStateOf(0)
    val version: Int get() = versionState.value

    private var isLoaded = false
    val loaded: Boolean get() = isLoaded

    /** Fotoğraf eklenirken oluşan son hata; kullanıcıya gösterilmek üzere tutulur. */
    var lastPhotoError: String? = null
        private set

    /** Yerel bir değişiklik olduğunda çağrılır (eşleşme servisi bunu kullanır). */
    var onLocalMutation: (() -> Unit)? = null

    private val extraMutationListeners = ArrayList<() -> Unit>()

    /** Ek dinleyiciler (hesap yedekleme servisi gibi) için yerel değişiklik aboneliği. */
    fun addOnLocalMutation(listener: () -> Unit) {
        extraMutationListeners.add(listener)
    }

    /** Silinen herhangi bir ödev için çağrılır (hesap yedeğinde silme kaydı tutmak için). */
    var onHomeworkDeleted: ((Homework) -> Unit)? = null

    /** Silinen ödev eşleşme ödeviyse çağrılır. */
    var onGroupHomeworkDeleted: ((Homework) -> Unit)? = null

    /** Tüm ödevler (kopya liste). */
    val all: List<Homework> get() {
        versionState.value
        return items.toList()
    }

    private fun bump() {
        versionState.value++
    }

    private fun notifyAndSync() {
        bump()
        try {
            NotificationService.instance.rescheduleAll(items.toList())
        } catch (_: Exception) {
        }
        onLocalMutation?.invoke()
        for (listener in extraMutationListeners) {
            try {
                listener()
            } catch (e: Exception) {
                println("ÖTS: Değişiklik dinleyicisi hata verdi: $e")
            }
        }
    }

    private val backupFile: OtsFile get() = OtsFile(AppPaths.root, "homeworks.bak.json")

    private fun persist() {
        try {
            AppPaths.root.mkdirs()
            val data = buildJsonObject {
                put("version", 1)
                put("homeworks", buildJsonArray { items.forEach { add(it.toJson()) } })
            }.toString()
            val target = AppPaths.dataFile
            val temp = OtsFile(AppPaths.root, "homeworks.json.tmp")
            temp.writeText(data)
            if (target.exists()) {
                try {
                    target.copyTo(backupFile, overwrite = true)
                } catch (_: Exception) {
                }
            }
            temp.moveReplacing(target)
        } catch (e: Exception) {
            println("ÖTS: Veriler kaydedilemedi: $e")
        }
        try {
            refreshWidgets()
        } catch (_: Exception) {
        }
    }

    private fun readHomeworks(file: OtsFile): List<Homework>? {
        if (!file.exists()) return null
        return try {
            val raw = file.readText()
            if (raw.isBlank()) return null
            val decoded = Json.parseToJsonElement(raw) as? JsonObject ?: return null
            val list = decoded.arrayOrNull("homeworks") ?: return null
            list.mapNotNull { it as? JsonObject }.map { Homework.fromJson(it) }
        } catch (e: Exception) {
            println("ÖTS: ${file.name} okunamadı: $e")
            null
        }
    }

    fun load() {
        if (isLoaded) return
        try {
            AppPaths.root.mkdirs()
            AppPaths.photosDir.mkdirs()
            var loaded = readHomeworks(AppPaths.dataFile)
            if (loaded == null && backupFile.exists()) {
                loaded = readHomeworks(backupFile)
                if (loaded != null) {
                    println("ÖTS: Ana veri dosyası okunamadı, yedekten geri yüklendi.")
                }
            }
            if (loaded != null) {
                items.clear()
                items.addAll(loaded)
            }
        } catch (e: Exception) {
            println("ÖTS: Veriler yüklenemedi: $e")
        }
        isLoaded = true
        bump()
        try {
            refreshWidgets()
        } catch (_: Exception) {
        }
    }

    private fun importPhoto(sourcePath: String): String? {
        val source = OtsFile(sourcePath)
        val isWebTempPick = sourcePath.replace('\\', '/').contains("/tmp/pick_")
        fun cleanupTemp() {
            if (!isWebTempPick) return
            try {
                source.delete()
            } catch (_: Exception) {
            }
        }
        return try {
            if (!source.exists()) {
                lastPhotoError = "Seçilen fotoğraf bulunamadı. Lütfen fotoğrafı yeniden seç."
                return null
            }
            val rawBytes = source.readBytes()
            if (rawBytes.isEmpty()) {
                lastPhotoError = "Seçilen fotoğraf boş ya da okunamadı."
                cleanupTemp()
                return null
            }
            val fileName = "img_${newId()}.jpg"
            val target = OtsFile(AppPaths.photosDir, fileName)
            // Fotoğrafları cihazda da sıkıştır: web'de tarayıcı kotasını,
            // tüm platformlarda bulut eşitleme boyutunu küçük tutar.
            // Depolama dolarsa daha küçük/düşük kaliteli sürümlerle tekrar dene.
            val attempts = listOf(1280 to 82, 960 to 70, 720 to 56)
            var writeFailed = false
            for ((index, attempt) in attempts.withIndex()) {
                val compressed = compressJpeg(rawBytes, attempt.first, attempt.second)
                if (compressed == null) {
                    cleanupTemp()
                    lastPhotoError = "Bu fotoğraf açılamadı (desteklenmeyen bir biçim olabilir). JPEG veya PNG bir fotoğraf seçmeyi dene."
                    return null
                }
                // Web'de geçici seçim dosyasını nihai dosyadan önce sil ki
                // iki kopya aynı anda localStorage kotasını doldurmasın.
                if (index == 0) cleanupTemp()
                try {
                    AppPaths.photosDir.mkdirs()
                    target.writeBytes(compressed)
                    return fileName
                } catch (e: Exception) {
                    writeFailed = true
                    try {
                        if (target.exists()) target.delete()
                    } catch (_: Exception) {
                    }
                    println("ÖTS: Fotoğraf yazılamadı (deneme ${index + 1}): $e")
                }
            }
            cleanupTemp()
            lastPhotoError = if (writeFailed) {
                "Fotoğraf kaydedilemedi: cihazda yeterli depolama alanı yok olabilir."
            } else {
                "Bu fotoğraf açılamadı (desteklenmeyen bir biçim olabilir)."
            }
            null
        } catch (e: Exception) {
            cleanupTemp()
            println("ÖTS: Fotoğraf kopyalanamadı: $e")
            lastPhotoError = "Fotoğraf kaydedilemedi: ${e.message ?: "bilinmeyen hata"}"
            null
        }
    }

    /** Eşitleme sonrası indirilen fotoğrafların arayüze yansıması için. */
    fun refreshAfterPhotoSync() {
        bump()
    }

    private fun deletePhotoFile(name: String?) {
        if (name == null) return
        try {
            val file = OtsFile(AppPaths.photosDir, name)
            if (file.exists()) file.delete()
        } catch (e: Exception) {
            println("ÖTS: Fotoğraf silinemedi: $e")
        }
    }

    /** Fotoğraf adına karşılık gelen dosyayı döndürür (dosya yoksa null). */
    fun photoFile(name: String?): OtsFile? {
        if (name.isNullOrEmpty()) return null
        val file = OtsFile(AppPaths.photosDir, name)
        return if (file.exists()) file else null
    }

    // ---------------------------------------------------------------- Sorgular

    /** Belirli bir gündeki ödevler. Yapılmamışlar üstte, sonra oluşturulma sırası. */
    fun forDay(day: LocalDate): List<Homework> {
        versionState.value
        val key = dateKey(day)
        return items.filter { dateKey(it.dueDate) == key }.sortedWith(
            compareBy<Homework> { it.isDone }
                .thenByDescending { it.priority.ordinal }
                .thenBy { it.createdAt },
        )
    }

    /** Henüz tamamlanmamış tüm ödevler, teslim tarihine göre (en yakın önce), aynı günde yüksek öncelik önce. */
    val pending: List<Homework>
        get() {
            versionState.value
            return items.filter { !it.isDone }.sortedWith(
                compareBy<Homework> { it.dueDate }.thenByDescending { it.priority.ordinal },
            )
        }

    /** Tamamlanmış ödevler, en yeni teslim tarihi üstte. */
    val completed: List<Homework>
        get() {
            versionState.value
            return items.filter { it.isDone }.sortedByDescending { it.dueDate }
        }

    /** Teslim tarihi geçmiş ve tamamlanmamış ödevler. */
    val overdue: List<Homework>
        get() = pending.filter { daysFromToday(it.dueDate) < 0 }

    /** Belirli bir güne ait ödevlerden yapılmış ve yapılmamış sayısı. */
    fun countsForDay(day: LocalDate): Pair<Int, Int> {
        val key = dateKey(day)
        var pendingCount = 0
        var doneCount = 0
        for (h in items) {
            if (dateKey(h.dueDate) != key) continue
            if (h.isDone) doneCount++ else pendingCount++
        }
        return pendingCount to doneCount
    }

    // -------------------------------------------------------------------- CRUD

    /** Ödev ekler. Fotoğraf verildiyse ve kaydedilemezse false döner ve [lastPhotoError] dolar. */
    fun addHomework(homework: Homework, photoSourcePath: String? = null): Boolean {
        lastPhotoError = null
        if (photoSourcePath != null) {
            val imported = importPhoto(photoSourcePath) ?: return false
            homework.photoName = imported
        }
        items.add(homework)
        notifyAndSync()
        persist()
        return true
    }

    /** Birden fazla ödevi tek seferde ekler (örnek ödevler gibi toplu eklemeler için). */
    fun addHomeworks(homeworks: List<Homework>) {
        if (homeworks.isEmpty()) return
        items.addAll(homeworks)
        notifyAndSync()
        persist()
    }

    /** Ödevi günceller. Yeni fotoğraf kaydedilemezse false döner ve [lastPhotoError] dolar. */
    fun updateHomework(
        homework: Homework,
        newPhotoSourcePath: String? = null,
        removePhoto: Boolean = false,
    ): Boolean {
        val index = items.indexOfFirst { it.id == homework.id }
        if (index < 0) return false
        lastPhotoError = null
        val oldPhoto = items[index].photoName

        var importedName: String? = null
        if (newPhotoSourcePath != null) {
            importedName = importPhoto(newPhotoSourcePath) ?: return false
        }

        if (importedName != null) {
            homework.photoName = importedName
            deletePhotoFile(oldPhoto)
        } else if (removePhoto) {
            homework.photoName = null
            deletePhotoFile(oldPhoto)
        } else {
            homework.photoName = oldPhoto
        }

        items[index] = homework
        notifyAndSync()
        persist()
        return true
    }

    fun deleteHomework(id: String) {
        val index = items.indexOfFirst { it.id == id }
        if (index < 0) return
        val removed = items.removeAt(index)
        deletePhotoFile(removed.photoName)
        onHomeworkDeleted?.invoke(removed)
        if (removed.isGroupHomework) {
            onGroupHomeworkDeleted?.invoke(removed)
        }
        notifyAndSync()
        persist()
    }

    /** Eşleşme grubundan ayrılırken o gruba ait ödevleri cihazdan kaldırır. */
    fun removeGroupHomeworks(groupCode: String) {
        val removed = items.filter { it.groupCode == groupCode }
        if (removed.isEmpty()) return
        for (hw in removed) {
            items.remove(hw)
            deletePhotoFile(hw.photoName)
        }
        bump()
        try {
            NotificationService.instance.rescheduleAll(items.toList())
        } catch (_: Exception) {
        }
        persist()
    }

    /**
     * Hesap yedeğinden gelen kişisel ödev birleştirme sonucunu uygular.
     * Grup ödevlerine dokunmaz; onlar eşleşme senkronizasyonuyla yönetilir.
     */
    fun applyAccountMerge(
        add: List<JsonObject>,
        update: List<JsonObject>,
        deleteIds: List<String>,
    ) {
        var changed = false
        for (id in deleteIds) {
            val index = items.indexOfFirst { it.id == id && !it.isGroupHomework }
            if (index >= 0) {
                val removed = items.removeAt(index)
                deletePhotoFile(removed.photoName)
                changed = true
            }
        }
        val updateById = HashMap<String, JsonObject>()
        for (item in update) {
            val id = item.stringOrNull("id")
            if (!id.isNullOrEmpty()) updateById[id] = item
        }
        if (updateById.isNotEmpty()) {
            for (hw in items) {
                if (hw.isGroupHomework) continue
                val remote = updateById[hw.id] ?: continue
                val rawUpdated = remote.stringOrNull("updatedAt") ?: continue
                val remoteTime = parseInstantOrNull(rawUpdated) ?: continue
                if (remoteTime.isAfter(hw.updatedAt)) {
                    hw.applyAccountJson(remote)
                    changed = true
                }
            }
        }
        for (item in add) {
            val id = item.stringOrNull("id")
            if (id.isNullOrEmpty()) continue
            if (items.any { it.id == id }) continue
            val merged = buildJsonObject {
                for ((k, v) in item) {
                    if (k != "groupCode" && k != "deleted") put(k, v)
                }
                put("groupCode", kotlinx.serialization.json.JsonNull)
            }
            items.add(Homework.fromJson(merged))
            changed = true
        }
        if (!changed) return
        bump()
        try {
            NotificationService.instance.rescheduleAll(items.toList())
        } catch (_: Exception) {
        }
        persist()
    }

    /** Eşleşme senkronizasyonundan gelen birleştirme sonucunu uygular. */
    fun applySyncMerge(
        groupCode: String,
        add: List<JsonObject>,
        update: List<JsonObject>,
        deleteIds: List<String>,
    ) {
        var changed = false

        for (id in deleteIds) {
            val index = items.indexOfFirst { it.id == id }
            if (index >= 0) {
                val removed = items.removeAt(index)
                deletePhotoFile(removed.photoName)
                changed = true
            }
        }

        val updateById = HashMap<String, JsonObject>()
        for (item in update) {
            val id = item.stringOrNull("id")
            if (!id.isNullOrEmpty()) updateById[id] = item
        }
        if (updateById.isNotEmpty()) {
            for (hw in items) {
                val remote = updateById[hw.id] ?: continue
                val rawUpdated = remote.stringOrNull("updatedAt") ?: continue
                val remoteTime = parseInstantOrNull(rawUpdated) ?: continue
                if (remoteTime.isAfter(hw.updatedAt)) {
                    hw.applySyncJson(remote)
                    changed = true
                }
            }
        }

        for (item in add) {
            val id = item.stringOrNull("id")
            if (id.isNullOrEmpty()) continue
            if (items.any { it.id == id }) continue
            val merged = buildJsonObject {
                for ((k, v) in item) {
                    if (k != "groupCode" && k != "isDone") put(k, v)
                }
                put("groupCode", groupCode)
                put("isDone", false)
            }
            items.add(Homework.fromJson(merged))
            changed = true
        }

        if (!changed) return
        bump()
        try {
            NotificationService.instance.rescheduleAll(items.toList())
        } catch (_: Exception) {
        }
        persist()
    }

    /** Kimliğe göre ödev bulur (yoksa null). */
    fun findById(id: String): Homework? {
        versionState.value
        return items.firstOrNull { it.id == id }
    }

    /** Belirli bir eşleşme grubuna ait ödevler. */
    fun groupHomeworks(groupCode: String): List<Homework> {
        versionState.value
        return items.filter { it.groupCode == groupCode }
    }

    fun toggleDone(id: String) {
        val hw = items.firstOrNull { it.id == id } ?: return
        hw.isDone = !hw.isDone
        val now = Clock.System.now()
        hw.completedAt = if (hw.isDone) now else null
        if (hw.isGroupHomework) {
            val who = SyncService.instance.displayNameValue.trim().ifEmpty { "Öğrenci" }
            hw.completedBy = if (hw.isDone) {
                (hw.completedBy + who).distinct()
            } else {
                hw.completedBy.filterNot { it == who }
            }
        }
        hw.updatedAt = now
        notifyAndSync()
        persist()
    }

    /** Ödevin teslim tarihini tek adımda değiştirir; hatırlatıcılar yeni tarihe göre yeniden planlanır. */
    fun rescheduleHomework(id: String, newDate: LocalDate) {
        val hw = items.firstOrNull { it.id == id } ?: return
        if (hw.isDone || hw.dueDate == newDate) return
        hw.dueDate = newDate
        hw.updatedAt = Clock.System.now()
        notifyAndSync()
        persist()
    }

    /** Alt görevin tamamlanma durumunu değiştirir. */
    fun toggleSubtask(homeworkId: String, subtaskId: String) {
        val hw = items.firstOrNull { it.id == homeworkId } ?: return
        val index = hw.subtasks.indexOfFirst { it.id == subtaskId }
        if (index < 0) return
        val updated = hw.subtasks.toMutableList()
        val current = updated[index]
        updated[index] = current.copy(done = !current.done)
        hw.subtasks = updated
        hw.updatedAt = Clock.System.now()
        notifyAndSync()
        persist()
    }

    /** Eşleşme ödevine yorum ekler. */
    fun addComment(homeworkId: String, text: String) {
        val hw = items.firstOrNull { it.id == homeworkId } ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val who = SyncService.instance.displayNameValue.trim().ifEmpty { "Öğrenci" }
        val now = Clock.System.now()
        hw.comments = hw.comments + com.example.proje.model.HomeworkComment(
            id = newId(),
            author = who,
            text = trimmed,
            createdAt = now,
        )
        hw.updatedAt = now
        notifyAndSync()
        persist()
    }

    /** Eşleşme ödevini üstlenme durumunu değiştirir. */
    fun setClaimedBy(homeworkId: String, claimed: Boolean) {
        val hw = items.firstOrNull { it.id == homeworkId } ?: return
        if (!hw.isGroupHomework) return
        val who = SyncService.instance.displayNameValue.trim().ifEmpty { "Öğrenci" }
        hw.claimedBy = if (claimed) who else ""
        hw.updatedAt = Clock.System.now()
        notifyAndSync()
        persist()
    }

    /** Tüm ödevleri sürüm ve dışa aktarma bilgisiyle JSON yedeğine çevirir. */
    fun exportBackupJson(): String {
        versionState.value
        return buildJsonObject {
            put("app", "ÖTS")
            put("version", 1)
            put("exportedAt", isoMillis(Clock.System.now()))
            put("homeworks", buildJsonArray { items.forEach { add(it.toJson()) } })
        }.toString()
    }

    /** JSON yedeğini içe aktarır. Aynı kimlikli ödevlerde yalnızca daha yeni sürüm güncellenir. */
    fun importBackupJson(raw: String): ImportResult {
        val text = raw.trim()
        if (text.isEmpty()) throw IllegalArgumentException("Yedek dosyası boş.")
        val decoded = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: throw IllegalArgumentException("Geçerli bir ÖTS yedek dosyası değil.")
        val list = decoded.arrayOrNull("homeworks")
            ?: throw IllegalArgumentException("Yedek dosyasında ödev listesi bulunamadı.")
        var added = 0
        var updated = 0
        var skipped = 0
        for (element in list) {
            val obj = element as? JsonObject
            if (obj == null) {
                skipped++
                continue
            }
            val id = obj.stringOrNull("id")
            if (id.isNullOrEmpty()) {
                skipped++
                continue
            }
            val existing = items.firstOrNull { it.id == id }
            if (existing == null) {
                items.add(Homework.fromJson(obj))
                added++
            } else {
                val remoteTime = parseInstantOrNull(obj.stringOrNull("updatedAt"))
                if (remoteTime != null && remoteTime.isAfter(existing.updatedAt)) {
                    if (existing.isGroupHomework) existing.applySyncJson(obj) else existing.applyAccountJson(obj)
                    updated++
                } else {
                    skipped++
                }
            }
        }
        if (added > 0 || updated > 0) {
            notifyAndSync()
            persist()
        }
        return ImportResult(added = added, updated = updated, skipped = skipped)
    }

    /** Testlerde depoyu sıfırdan yüklemek için. */
    fun resetForTests() {
        items.clear()
        isLoaded = false
        versionState.value++
    }

    fun touchNow(): Instant = Clock.System.now()
}

/** Yedek içe aktarma sonucu. */
data class ImportResult(
    val added: Int,
    val updated: Int,
    val skipped: Int,
)
