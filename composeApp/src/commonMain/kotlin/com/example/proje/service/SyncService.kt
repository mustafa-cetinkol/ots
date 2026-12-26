package com.example.proje.service

import kotlinx.datetime.Clock

import com.example.proje.util.*

import androidx.compose.runtime.mutableStateOf
import com.example.proje.data.HomeworkStore
import com.example.proje.data.ScheduleStore
import com.example.proje.kFirebaseApiKey
import com.example.proje.kFirebaseProjectId
import com.example.proje.kHasBuiltInFirebase
import com.example.proje.kMaarifSubjects
import com.example.proje.model.Homework
import com.example.proje.platform.AppPaths
import com.example.proje.platform.HttpNetworkException
import com.example.proje.platform.HttpTimeoutException
import com.example.proje.platform.OtsFile
import com.example.proje.platform.OtsHttpClient
import com.example.proje.platform.compressJpeg
import com.example.proje.platform.otsIoDispatcher
import com.example.proje.platform.secureRandomInt
import com.example.proje.util.intOrNull
import com.example.proje.util.isoMillis
import com.example.proje.util.parseInstantOrNull
import com.example.proje.util.stringOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.datetime.Instant
import kotlin.time.Duration.Companion.minutes

/** Kullanıcıya gösterilebilecek, anlaşılır eşleşme hatası. */
class SyncException(message: String) : Exception(message) {
    override fun toString(): String = message ?: ""
}

/** Sunucudan gelen ham HTTP hatası (iç kullanım). */
private class HttpFailure(val status: Int, override val message: String?) : Exception(message) {
    val friendly: String
        get() {
            val m = message.orEmpty()
            val lower = m.lowercase()
            if (status == 408 || m == "TIMEOUT") {
                return "Sunucuya ulaşılamadı (zaman aşımı). İnternet bağlantını kontrol edip tekrar dene."
            }
            if (status == 0 || m == "NO_INTERNET") {
                return "İnternet bağlantısı kurulamadı. Bağlantını kontrol edip tekrar dene."
            }
            if (m.contains("API_KEY_INVALID") || lower.contains("api key not valid") || lower.contains("api-key")) {
                return "Sunucu yapılandırması geçersiz (API anahtarı reddedildi). " +
                    "Uygulamayı güncelleyip tekrar dene; sorun sürerse hesabı kapatıp aç."
            }
            if (m.contains("OPERATION_NOT_ALLOWED") ||
                m.contains("ADMIN_ONLY_OPERATION") ||
                lower.contains("signups not allowed") ||
                lower.contains("anonymous")
            ) {
                return "Firebase projesinde \"Anonymous\" (anonim) oturum açma kapalı. " +
                    "Firebase Konsolu → Authentication → Sign-in method → Anonymous → Enable yap."
            }
            if (m.contains("CONFIGURATION_NOT_FOUND") ||
                lower.contains("firestore api has not been used") ||
                lower.contains("database (default) does not exist") ||
                lower.contains("does not exist for project")
            ) {
                return "Firestore veritabanı bulunamadı. Firebase Konsolu → Firestore Database → " +
                    "Create database adımlarını tamamlamalısın."
            }
            if (m.contains("PERMISSION_DENIED") || status == 403) {
                return "İzin reddedildi. Firestore güvenlik kurallarının depodaki güncel firestore.rules " +
                    "dosyasıyla yayınlandığından ve Anonymous oturum açmanın açık olduğundan emin ol."
            }
            if (m.contains("UNAUTHENTICATED") || status == 401) {
                return "Oturum doğrulanamadı. Lütfen tekrar dene."
            }
            if (m.contains("NOT_FOUND") || status == 404) {
                return "Sunucuda bulunamadı. Eşleşme kodu yanlış olabilir ya da grup silinmiş."
            }
            return "Sunucu hatası ($status). İnternetini ve Firebase ayarlarını kontrol et."
        }
}

private class GroupDoc(
    val members: List<String>,
    val names: Map<String, String>,
    val itemsJson: String,
    val subjects: List<String>,
    val scheduleJson: String,
    val updateTime: String,
) {
    val items: List<JsonObject>
        get() = parseJsonObjects(itemsJson)

    /** Gruptaki ders programı kayıtları (silme işaretli kayıtlar dahil). */
    val schedule: List<JsonObject>
        get() = parseJsonObjects(scheduleJson)

    private fun parseJsonObjects(raw: String): List<JsonObject> {
        if (raw.trim().isEmpty()) return emptyList()
        return try {
            val decoded = Json.parseToJsonElement(raw)
            (decoded as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}

/**
 * Eşleşme (ortak ödev) servisi.
 *
 * Firebase Authentication + Cloud Firestore REST API kullanır.
 * Her grup `groups/{kod}` belgesinde tutulur:
 *   * members : [uid, ...]
 *   * names   : {uid: "Ad"}
 *   * itemsJson : JSON metni olarak ödev listesi + silme kayıtları
 *   * subjects : ["Ders", ...] gruba özel (Maarif listesinde olmayan) dersler
 *   * scheduleJson : JSON metni olarak ortak haftalık ders programı + silme kayıtları
 */
class SyncService private constructor() {
    companion object {
        val instance: SyncService by lazy { SyncService() }

        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val codeLength = 6
        const val maxMembers = 10
        const val pollIntervalMs = 15_000L

        fun normalizeCode(raw: String): String = raw.uppercase().replace(Regex("[^A-Z0-9]"), "")
    }

    private val client = OtsHttpClient()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val versionState = mutableStateOf(0)
    val version: Int get() = versionState.value
    private fun bump() {
        versionState.value++
    }

    private var store: HomeworkStore? = null
    private var pollJob: Job? = null
    private var debounceJob: Job? = null
    private var syncing = false
    private var pendingSync = false

    private var projectId = kFirebaseProjectId
    private var apiKey = kFirebaseApiKey

    private var displayName = ""

    private var uid: String? = null
    private var idToken: String? = null
    private var refreshToken: String? = null
    private var tokenExpiry: Instant? = null

    private var groupCode: String? = null
    private var members: Map<String, String> = emptyMap()
    private var tombstones: Map<String, String> = emptyMap()
    private var customSubjects: List<String> = emptyList()
    private var subjectsError: String? = null
    private var subjectsPushBlocked = false
    private var scheduleError: String? = null
    private var schedulePushBlocked = false
    private var lastSyncAt: Instant? = null
    private var lastError: String? = null

    // Fotoğraf eşitleme önbelleği: sahip yolu (users/uid veya groups/kod) -> uzaktaki fotoğraf adları.
    private val photoRemoteNames = mutableMapOf<String, MutableSet<String>>()
    private val photoUnavailableNames = mutableMapOf<String, MutableSet<String>>()
    private val photoBlockedOwners = mutableSetOf<String>()

    // ----------------------------------------------------------------- Getter'lar

    val isConfigured: Boolean get() = projectId.isNotEmpty() && apiKey.isNotEmpty()

    /** Ayarlar uygulamayla gömülü mü (kullanıcıdan Firebase bilgisi istenmez)? */
    val hasBuiltInConfig: Boolean get() = kHasBuiltInFirebase
    val projectIdValue: String get() = projectId
    val apiKeyValue: String get() = apiKey
    val inGroup: Boolean get() = !groupCode.isNullOrEmpty()
    val currentGroupCode: String? get() = groupCode
    val displayNameValue: String get() = displayName
    val uidValue: String? get() = uid
    val isSyncing: Boolean get() = syncing
    val lastSyncAtValue: Instant? get() = lastSyncAt
    val lastErrorValue: String? get() = lastError
    val membersMap: Map<String, String> get() = members

    /** Eşleşme grubuna eklenen özel dersler (alfabetik). */
    val groupSubjects: List<String> get() = if (inGroup) customSubjects else emptyList()

    /** Grup dersleri sunucuya yazılamadıysa açıklayıcı hata. */
    val groupSubjectsError: String? get() = if (inGroup) subjectsError else null

    /** Grup ders programı sunucuya yazılamadıysa açıklayıcı hata. */
    val groupScheduleError: String? get() = if (inGroup) scheduleError else null
    val memberCount: Int get() = if (inGroup) (if (members.isEmpty()) 1 else members.size) else 0

    /** Gruptaki diğer kişilerin adları. */
    val otherMemberNames: List<String>
        get() = members.entries.filter { it.key != uid }.map { it.value }

    /** Gruptaki herkesin adları (önce kendisi). */
    val memberNames: List<String>
        get() = listOf(effectiveName) + otherMemberNames

    private val effectiveName: String
        get() {
            val name = displayName.trim()
            return if (name.isEmpty()) "Öğrenci" else name
        }

    private val baseUrl: String
        get() = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents"

    // --------------------------------------------------------- Yükleme / kayıt

    fun load() {
        projectId = kFirebaseProjectId
        apiKey = kFirebaseApiKey
        try {
            AppPaths.root.mkdirs()
            val file = AppPaths.syncFile
            if (file.exists()) {
                val raw = file.readText()
                if (raw.isNotBlank()) {
                    val data = Json.parseToJsonElement(raw) as? JsonObject
                    if (data != null) fromJson(data)
                }
            }
        } catch (e: Exception) {
            println("ÖTS: Eşleşme ayarları yüklenemedi: $e")
        }
        bump()
    }

    private fun fromJson(data: JsonObject) {
        displayName = data.stringOrNull("displayName") ?: ""
        val savedProjectId = data.stringOrNull("projectId")?.trim().orEmpty()
        val savedApiKey = data.stringOrNull("apiKey")?.trim().orEmpty()
        // Gömülü yapılandırma varsa her zaman o kullanılır. Eski bir projeye
        // ait kayıtlı bilgiler (silinen ots-odev gibi) yok sayılır ve o projeye
        // ait oturum/grup verileri temizlenir.
        val savedForDifferentProject = kHasBuiltInFirebase &&
            (savedProjectId.isNotEmpty() && savedProjectId != kFirebaseProjectId ||
                savedApiKey.isNotEmpty() && savedApiKey != kFirebaseApiKey)
        if (kHasBuiltInFirebase) {
            projectId = kFirebaseProjectId
            apiKey = kFirebaseApiKey
        } else {
            projectId = savedProjectId.ifEmpty { kFirebaseProjectId }
            apiKey = savedApiKey.ifEmpty { kFirebaseApiKey }
        }
        if (savedForDifferentProject) {
            uid = null
            idToken = null
            refreshToken = null
            tokenExpiry = null
            groupCode = null
            members = emptyMap()
            tombstones = emptyMap()
            customSubjects = emptyList()
            lastSyncAt = null
            lastError = null
            save()
        } else {
            uid = data.stringOrNull("uid")
            idToken = data.stringOrNull("idToken")
            refreshToken = data.stringOrNull("refreshToken")
            tokenExpiry = parseInstantOrNull(data.stringOrNull("tokenExpiry"))
            groupCode = data.stringOrNull("groupCode")
            members = stringMap(data["members"])
            tombstones = stringMap(data["tombstones"])
            customSubjects = stringList(data["subjects"])
            lastSyncAt = parseInstantOrNull(data.stringOrNull("lastSyncAt"))
        }
    }

    private fun stringMap(value: JsonElement?): Map<String, String> {
        val obj = value as? JsonObject ?: return emptyMap()
        val result = LinkedHashMap<String, String>()
        for ((k, v) in obj) {
            val primitive = v as? JsonPrimitive
            result[k] = if (primitive == null || primitive is JsonNull) "" else primitive.content
        }
        return result
    }

    private fun stringList(value: JsonElement?): List<String> {
        val array = value as? JsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            val primitive = element as? JsonPrimitive
            if (primitive != null && primitive.isString) primitive.content else null
        }
    }

    private fun toJson(): JsonObject = buildJsonObject {
        put("projectId", projectId)
        put("apiKey", apiKey)
        put("displayName", displayName)
        put("uid", uid?.let(::JsonPrimitive) ?: JsonNull)
        put("idToken", idToken?.let(::JsonPrimitive) ?: JsonNull)
        put("refreshToken", refreshToken?.let(::JsonPrimitive) ?: JsonNull)
        put("tokenExpiry", tokenExpiry?.let { JsonPrimitive(isoMillis(it)) } ?: JsonNull)
        put("groupCode", groupCode?.let(::JsonPrimitive) ?: JsonNull)
        put("members", buildJsonObject { members.forEach { (k, v) -> put(k, v) } })
        put("tombstones", buildJsonObject { tombstones.forEach { (k, v) -> put(k, v) } })
        put("subjects", buildJsonArray { customSubjects.forEach { add(JsonPrimitive(it)) } })
        put("lastSyncAt", lastSyncAt?.let { JsonPrimitive(isoMillis(it)) } ?: JsonNull)
    }

    private fun save() {
        try {
            AppPaths.root.mkdirs()
            AppPaths.syncFile.writeText(toJson().toString())
        } catch (e: Exception) {
            println("ÖTS: Eşleşme ayarları kaydedilemedi: $e")
        }
    }

    // ------------------------------------------------------------- Bağlantılar

    /** Ödev deposunu bağlar; yerel değişiklikler otomatik olarak sunucuya itilir. */
    fun attachStore(store: HomeworkStore) {
        this.store = store
        store.onLocalMutation = { requestSync() }
        store.onGroupHomeworkDeleted = { recordDeleted(it) }
        ScheduleStore.instance.onLocalMutation = { requestSync() }
    }

    /** Uygulama açılışında çağrılır: gruptaysak periyodik senkronizasyonu başlatır. */
    fun start() {
        if (inGroup) {
            startPolling()
            scope.launch { syncNow() }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                delay(pollIntervalMs)
                if (inGroup) syncNow()
            }
        }
    }

    // ---------------------------------------------------------------- Ayarlar

    /** Firebase proje kimliği ve Web API anahtarını kaydeder. */
    fun configure(newProjectId: String, newApiKey: String) {
        val p = newProjectId.trim()
        val k = newApiKey.trim()
        if (p.isEmpty() || k.isEmpty()) {
            throw SyncException("Proje kimliği ve API anahtarı boş olamaz.")
        }
        val changed = p != projectId || k != apiKey
        projectId = p
        apiKey = k
        if (changed) {
            uid = null
            idToken = null
            refreshToken = null
            tokenExpiry = null
            lastError = null
        }
        save()
        bump()
    }

    /** Firebase ayarlarını sıfırlar; gömülü varsayılan ayarlar geri yüklenir (sadece grupta değilken). */
    fun resetConfig() {
        if (inGroup) {
            throw SyncException("Önce eşleşmeden ayrılmalısın.")
        }
        projectId = kFirebaseProjectId
        apiKey = kFirebaseApiKey
        uid = null
        idToken = null
        refreshToken = null
        tokenExpiry = null
        lastError = null
        save()
        bump()
    }

    /** Firebase bilgilerinin doğru olduğunu ve anonim oturum açılabildiğini kontrol eder. */
    suspend fun verifyConnection() {
        if (!isConfigured) {
            throw SyncException("Eşleşme için önce Firebase ayarlarını gir.")
        }
        try {
            authed { }
        } catch (e: HttpFailure) {
            throw SyncException(e.friendly)
        }
    }

    /** Arkadaşlara görünecek adı kaydeder. */
    fun setDisplayName(name: String) {
        displayName = name.trim()
        save()
        bump()
        AccountService.instance.requestBackup()
    }

    // -------------------------------------------------------------- Hesap oturumu

    /**
     * Kayıtlı hesap oturumunu (uygulama yeniden açıldığında) eşleşme servisine aktarır.
     * Ağ isteği yapmaz; token gerekirse [authed] tarafından yenilenir.
     */
    fun setAccountSession(newUid: String, newIdToken: String, newRefreshToken: String, newExpiry: Instant) {
        uid = newUid
        idToken = newIdToken
        refreshToken = newRefreshToken
        tokenExpiry = newExpiry
        lastError = null
        save()
        bump()
    }

    /**
     * E-posta/şifre hesabına giriş yapıldığında oturumu hesap kimliğine geçirir.
     * Cihazda bir eşleşme grubu varsa eski (anonim) üyelik yeni hesap kimliğine taşınır.
     */
    suspend fun adoptAccountSession(newUid: String, newIdToken: String, newRefreshToken: String, newExpiry: Instant) {
        val previousUid = uid
        uid = newUid
        idToken = newIdToken
        refreshToken = newRefreshToken
        tokenExpiry = newExpiry
        lastError = null
        save()
        bump()
        if (inGroup && previousUid != null && previousUid != newUid) {
            try {
                migrateGroupMember(previousUid, newUid)
            } catch (e: Exception) {
                println("ÖTS: Grup üyeliği hesaba taşınamadı: $e")
            }
        }
        if (inGroup) {
            startPolling()
            scope.launch { syncNow() }
        }
    }

    private suspend fun migrateGroupMember(oldUid: String, newUid: String) {
        val code = groupCode ?: return
        try {
            authed { headers ->
                var joinFallback = false
                for (attempt in 0 until 4) {
                    val doc = fetchGroup(headers, code) ?: return@authed
                    if (joinFallback) {
                        // Güvenlik kuralları başka bir üyeyi listeden çıkarmaya izin
                        // vermez; yeni hesap kimliği gruba kendisi katılır. Eski
                        // kimlik üye listesinde kalabilir (güvenli biçimde silinemez).
                        if (doc.members.contains(newUid)) return@authed
                        if (doc.members.size >= maxMembers) {
                            throw SyncException("Bu eşleşme dolu (en fazla $maxMembers kişi katılabilir).")
                        }
                        val joinedMembers = doc.members.toMutableList().apply { add(newUid) }
                        val joinedNames = doc.names.toMutableMap().apply { put(newUid, effectiveName) }
                        try {
                            patchGroup(headers, code, doc.updateTime, members = joinedMembers, names = joinedNames)
                            members = joinedNames
                            return@authed
                        } catch (e: HttpFailure) {
                            if (isPreconditionFailed(e) && attempt < 3) continue
                            throw e
                        }
                    }
                    val newMembers = doc.members.filter { it != oldUid }.toMutableList()
                    if (!newMembers.contains(newUid)) newMembers.add(newUid)
                    val newNames = doc.names.toMutableMap()
                    val oldName = newNames.remove(oldUid)
                    if (newNames[newUid].isNullOrBlank()) newNames[newUid] = oldName ?: effectiveName
                    newNames.keys.retainAll(newMembers.toSet())
                    if (newMembers == doc.members && newNames == doc.names) return@authed
                    try {
                        patchGroup(headers, code, doc.updateTime, members = newMembers, names = newNames)
                        members = newNames
                        return@authed
                    } catch (e: HttpFailure) {
                        if (isPreconditionFailed(e) && attempt < 3) continue
                        if (isPermissionDenied(e)) {
                            joinFallback = true
                            continue
                        }
                        throw e
                    }
                }
            }
        } catch (e: HttpFailure) {
            throw SyncException(e.friendly)
        }
    }

    /**
     * Hesaptan çıkıldığında oturumu anonime çevirir. Grupta kalınmışsa hesap kimliği
     * üyelikten çıkarılır (grup çıkışı normalde [leaveGroup] ile önceden yapılır).
     */
    suspend fun detachAccountSession() {
        val oldUid = uid
        val code = groupCode
        pollJob?.cancel()
        pollJob = null
        debounceJob?.cancel()
        debounceJob = null
        if (inGroup && oldUid != null && code != null && isConfigured) {
            try {
                authed { headers ->
                    for (attempt in 0 until 3) {
                        val doc = fetchGroup(headers, code) ?: return@authed
                        val newMembers = doc.members.filter { it != oldUid }
                        if (newMembers.size == doc.members.size) return@authed
                        val newNames = doc.names.toMutableMap()
                        newNames.remove(oldUid)
                        newNames.keys.retainAll(newMembers.toSet())
                        try {
                            patchGroup(headers, code, doc.updateTime, members = newMembers, names = newNames)
                            members = newNames
                            return@authed
                        } catch (e: HttpFailure) {
                            if (isPreconditionFailed(e) && attempt < 2) continue
                            throw e
                        }
                    }
                }
            } catch (e: Exception) {
                println("ÖTS: Gruptaki hesap kimliği kaldırılamadı: $e")
            }
        }
        uid = null
        idToken = null
        refreshToken = null
        tokenExpiry = null
        lastError = null
        save()
        bump()
        if (inGroup) {
            startPolling()
            scope.launch { syncNow() }
        }
    }

    /** Hesap yedekleme servisinin kimliği doğrulanmış Firestore istekleri için kullanılır. */
    suspend fun <T> authedWithUid(action: suspend (headers: Map<String, String>, uid: String) -> T): T =
        authed { headers -> action(headers, uid ?: throw SyncException("Oturum açılamadı.")) }

    suspend fun getDocumentAuthed(path: String): JsonObject? = try {
        authed { headers ->
            try {
                firestore(headers, "GET", "$baseUrl/$path")
            } catch (e: HttpFailure) {
                if (e.status == 404) null else throw e
            }
        }
    } catch (e: HttpFailure) {
        throw SyncException(e.friendly)
    }

    suspend fun patchDocumentAuthed(path: String, fields: Map<String, JsonElement>): JsonObject = try {
        authed { headers ->
            firestore(
                headers,
                "PATCH",
                "$baseUrl/$path",
                buildJsonObject { put("fields", JsonObject(fields)) },
            )
        }
    } catch (e: HttpFailure) {
        throw SyncException(e.friendly)
    }

    fun documentFields(doc: JsonObject): JsonObject = doc["fields"] as? JsonObject ?: buildJsonObject { }

    fun readStringField(field: JsonElement?): String = readString(field)

    fun readStringArrayField(field: JsonElement?): List<String> = readStringArray(field)

    fun stringField(value: String): JsonObject = buildJsonObject { put("stringValue", value) }

    fun stringArrayField(values: List<String>): JsonObject = encodeStringArray(values)

    // -------------------------------------------------------------- Grup işlemleri

    private fun generateCode(): String = buildString {
        repeat(codeLength) { append(CODE_ALPHABET[secureRandomInt(CODE_ALPHABET.length)]) }
    }

    /** Yeni bir eşleşme grubu oluşturur ve 6 karakterli kodu döndürür. */
    suspend fun createGroup(): String {
        if (!AccountService.instance.isSignedIn) {
            throw SyncException("Eşleşme grubu oluşturmak için önce hesap oluştur ya da giriş yap.")
        }
        if (!isConfigured) {
            throw SyncException("Eşleşme için önce Firebase ayarlarını gir.")
        }
        val newCode: String
        try {
            newCode = authed {
                var result: String? = null
                for (attempt in 0 until 8) {
                    val code = generateCode()
                    val url = "$baseUrl/groups/$code?currentDocument.exists=false"
                    try {
                        firestore(it, "PATCH", url, body = buildJsonObject {
                            put(
                                "fields",
                                groupFields(
                                    members = listOf(uid!!),
                                    names = mapOf(uid!! to effectiveName),
                                    itemsJson = "[]",
                                ),
                            )
                        })
                        result = code
                        break
                    } catch (e: HttpFailure) {
                        val m = e.message.orEmpty()
                        if (e.status == 409 || m.contains("ALREADY_EXISTS") || m.uppercase().contains("ALREADY_EXISTS")) {
                            continue
                        }
                        throw e
                    }
                }
                result ?: throw SyncException("Uygun bir eşleşme kodu bulunamadı. Lütfen tekrar dene.")
            }
        } catch (e: HttpFailure) {
            throw SyncException(e.friendly)
        }

        groupCode = newCode
        members = mapOf(uid!! to effectiveName)
        tombstones = emptyMap()
        customSubjects = emptyList()
        subjectsError = null
        subjectsPushBlocked = false
        scheduleError = null
        schedulePushBlocked = false
        lastError = null
        save()
        startPolling()
        bump()
        AccountService.instance.requestBackup()
        return newCode
    }

    /** Var olan bir eşleşmeye kod ile katılır. */
    suspend fun joinGroup(rawCode: String) {
        if (!AccountService.instance.isSignedIn) {
            throw SyncException("Eşleşme grubuna katılmak için önce hesap oluştur ya da giriş yap.")
        }
        if (!isConfigured) {
            throw SyncException("Eşleşme için önce Firebase ayarlarını gir.")
        }
        val code = normalizeCode(rawCode)
        if (code.length != codeLength) {
            throw SyncException("Eşleşme kodu $codeLength karakter olmalı. Örn: K7M2QX")
        }
        if (!code.matches(Regex("^[A-Z2-9]{6}$"))) {
            throw SyncException("Eşleşme kodu yalnızca harf ve 2-9 rakamlarından oluşmalı (örn. K7M2QX). 0 ve 1 kullanılmaz.")
        }

        val remoteSubjects: List<String> = try {
            authed { headers ->
                for (attempt in 0 until 4) {
                    val doc = fetchGroup(headers, code)
                        ?: throw SyncException("Bu kodla bir eşleşme bulunamadı. Kodu arkadaşından tekrar iste.")
                    val currentUid = uid!!
                    val newMembers = doc.members.toMutableList()
                    val newNames = doc.names.toMutableMap()
                    if (!newMembers.contains(currentUid)) {
                        if (newMembers.size >= maxMembers) {
                            throw SyncException("Bu eşleşme dolu (en fazla $maxMembers kişi katılabilir).")
                        }
                        newMembers.add(currentUid)
                    }
                    newNames.keys.retainAll(newMembers.toSet())
                    newNames[currentUid] = effectiveName
                    try {
                        patchGroup(headers, code, doc.updateTime, members = newMembers, names = newNames)
                        members = newNames
                        return@authed doc.subjects
                    } catch (e: HttpFailure) {
                        if (isPreconditionFailed(e) && attempt < 3) continue
                        throw e
                    }
                }
                throw SyncException("Eşleşmeye katılırken çakışma oldu. Lütfen tekrar dene.")
            }
        } catch (e: HttpFailure) {
            throw SyncException(e.friendly)
        }

        groupCode = code
        tombstones = emptyMap()
        customSubjects = mergeGroupSubjects(emptyList(), remoteSubjects)
        subjectsError = null
        subjectsPushBlocked = false
        scheduleError = null
        schedulePushBlocked = false
        lastError = null
        save()
        startPolling()
        bump()
        AccountService.instance.requestBackup()
        syncNow()
    }

    /** Eşleşmeden ayrılır ve o gruba ait ödevleri cihazdan kaldırır. */
    suspend fun leaveGroup() {
        val code = groupCode ?: return
        pollJob?.cancel()
        pollJob = null
        debounceJob?.cancel()
        debounceJob = null

        if (isConfigured) {
            try {
                authed { headers ->
                    val doc = fetchGroup(headers, code)
                    if (doc != null) {
                        val newMembers = doc.members.filter { it != uid }
                        val newNames = doc.names.toMutableMap()
                        newNames.remove(uid)
                        newNames.keys.retainAll(newMembers.toSet())
                        if (newMembers.isEmpty()) {
                            // Grup silinince alt koleksiyondaki fotoğraflara erişim de
                            // kalmayacağı için önce onları temizle.
                            deleteOwnerPhotos(headers, "groups/$code")
                            deleteGroup(headers, code)
                        } else {
                            patchGroup(headers, code, doc.updateTime, members = newMembers, names = newNames)
                        }
                    }
                }
            } catch (e: Exception) {
                println("ÖTS: Gruptan ayrılırken sunucu güncellenemedi: $e")
            }
        }

        groupCode = null
        members = emptyMap()
        tombstones = emptyMap()
        customSubjects = emptyList()
        subjectsError = null
        subjectsPushBlocked = false
        scheduleError = null
        schedulePushBlocked = false
        lastError = null
        save()
        store?.removeGroupHomeworks(code)
        bump()
        // Hesap açıksa boş grup bilgisini hemen buluta yaz (eski grup koda geri katılmasın).
        try {
            AccountService.instance.syncNow()
        } catch (e: Exception) {
            println("ÖTS: Grup bilgisi hesaba kaydedilemedi: $e")
        }
    }

    /**
     * Eşleşme grubuna özel bir ders ekler (Maarif Modeli listesinde olmayan dersler için).
     * Ders önce cihaza kaydedilir, ardından gruptaki diğer kişilerle eşitlenir.
     */
    fun addGroupSubject(raw: String) {
        if (!inGroup) {
            throw SyncException("Ders eklemek için önce bir eşleşme grubuna katıl.")
        }
        val name = normalizeSubjectName(raw)
        if (name.isEmpty()) {
            throw SyncException("Ders adı boş olamaz.")
        }
        if (name.length > kMaxSubjectLength) {
            throw SyncException("Ders adı en fazla $kMaxSubjectLength karakter olabilir.")
        }
        if (kMaarifSubjects.any { it.equals(name, ignoreCase = true) }) {
            throw SyncException("Bu ders Maarif Modeli listesinde zaten var.")
        }
        if (customSubjects.any { it.equals(name, ignoreCase = true) }) {
            throw SyncException("Bu ders zaten grubun ders listesinde var.")
        }
        if (customSubjects.size >= kMaxGroupSubjects) {
            throw SyncException("Gruba en fazla $kMaxGroupSubjects özel ders eklenebilir.")
        }
        customSubjects = mergeGroupSubjects(customSubjects + name, emptyList())
        save()
        bump()
        requestSync()
        AccountService.instance.requestBackup()
    }

    // ---------------------------------------------------------- Değişiklik yayını

    /** Yerel bir değişiklik olduğunda kısa bir gecikmeyle senkronizasyon ister. */
    fun requestSync() {
        if (!inGroup) return
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(600)
            syncNow()
        }
    }

    /** Eşleşme ödevi silindiğinde silme kaydı bırakır (diğer cihazlar da silsin). */
    fun recordDeleted(homework: Homework) {
        val code = homework.groupCode
        if (code == null || code != groupCode) return
        tombstones = tombstones + (homework.id to isoMillis(Clock.System.now()))
        save()
        requestSync()
    }

    // ------------------------------------------------------------------ Senkronize

    /** Gruptaki tüm ödevleri iki yönlü senkronize eder. Hata olursa [lastError] alanına yazar (fırlatmaz). */
    suspend fun syncNow() {
        if (!inGroup || !isConfigured) return
        if (syncing) {
            pendingSync = true
            return
        }
        syncing = true
        bump()
        try {
            syncOnce()
            val currentStore = store
            val currentCode = groupCode
            if (currentStore != null && currentCode != null) {
                syncGroupPhotos(currentCode, currentStore)
            }
            lastError = null
            lastSyncAt = Clock.System.now()
        } catch (e: SyncException) {
            lastError = e.message
        } catch (e: HttpFailure) {
            lastError = e.friendly
        } catch (e: Exception) {
            println("ÖTS: Senkronizasyon hatası: $e")
            lastError = "Senkronizasyon sırasında beklenmeyen bir hata oluştu. Lütfen tekrar dene."
        } finally {
            syncing = false
            save()
            bump()
            if (pendingSync) {
                pendingSync = false
                scope.launch { syncNow() }
            }
        }
    }

    private suspend fun syncOnce() {
        val store = store ?: return
        val code = groupCode ?: return

        for (attempt in 0 until 3) {
            val doc = authed { headers -> fetchGroup(headers, code) }
                ?: throw SyncException("Eşleşme sunucuda bulunamadı. Gruptan ayrılıp yeniden kod oluşturabilirsin.")

            val localItems = store.groupHomeworks(code).map { it.toSyncJson() }
            val result = mergeGroupItems(
                localItems = localItems,
                remoteItems = doc.items,
                localTombstones = tombstones,
            )

            if (result.toAdd.isNotEmpty() || result.toUpdate.isNotEmpty() || result.toDeleteIds.isNotEmpty()) {
                store.applySyncMerge(
                    groupCode = code,
                    add = result.toAdd,
                    update = result.toUpdate,
                    deleteIds = result.toDeleteIds,
                )
            }
            tombstones = result.tombstones

            // Ortak ders programı: gruptaki herkesin programı tek listede birleşir.
            val scheduleStore = ScheduleStore.instance
            val scheduleResult = mergeGroupItems(
                localItems = scheduleStore.exportSyncItems(),
                remoteItems = doc.schedule,
                localTombstones = scheduleStore.syncTombstones,
            )
            if (scheduleResult.toAdd.isNotEmpty() || scheduleResult.toUpdate.isNotEmpty() ||
                scheduleResult.toDeleteIds.isNotEmpty() || scheduleResult.tombstones != scheduleStore.syncTombstones
            ) {
                scheduleStore.applySyncMerge(
                    add = scheduleResult.toAdd,
                    update = scheduleResult.toUpdate,
                    deleteIds = scheduleResult.toDeleteIds,
                    tombstones = scheduleResult.tombstones,
                )
            }
            val scheduleJson = if (scheduleResult.pushNeeded) JsonArray(scheduleResult.toPush).toString() else null

            val mergedSubjects = mergeGroupSubjects(customSubjects, doc.subjects)
            val subjectsChangedLocally = mergedSubjects != customSubjects
            val subjectsNeedPatch = mergedSubjects != doc.subjects
            if (subjectsChangedLocally) customSubjects = mergedSubjects

            val currentUid = uid!!
            if (!doc.members.contains(currentUid)) {
                // Güvenlik kuralları üye olmayanın gruba yazmasına izin vermez ve
                // istemci kendi kendine yeniden katılmaz; kullanıcı gruptan ayrılıp
                // kodu yeniden girerse joinGroup ile katılabilir.
                throw SyncException(
                    "Bu eşleşmeye artık üye değilsin. Gruptan ayrılıp kodu yeniden girerek tekrar katılabilirsin.",
                )
            }
            val names = doc.names.toMutableMap()
            val newMembers = doc.members.toMutableList()
            var membershipDirty = false
            if (names[currentUid] != effectiveName) {
                names[currentUid] = effectiveName
                membershipDirty = true
            }
            names.keys.retainAll(newMembers.toSet())
            members = names

            val itemsJson = if (result.pushNeeded) JsonArray(result.toPush).toString() else null
            val membershipOrItemsDirty = membershipDirty || itemsJson != null
            val trySubjectsPatch = subjectsNeedPatch && !subjectsPushBlocked
            val trySchedulePatch = scheduleJson != null && !schedulePushBlocked

            if (!trySubjectsPatch && !trySchedulePatch && !membershipOrItemsDirty) {
                if (!subjectsNeedPatch) {
                    subjectsError = null
                    subjectsPushBlocked = false
                }
                if (scheduleJson == null) {
                    scheduleError = null
                    schedulePushBlocked = false
                }
                return
            }

            var updateTime = doc.updateTime
            if (trySubjectsPatch) {
                try {
                    val patched = authed { headers ->
                        patchGroup(headers, code, updateTime, subjects = mergedSubjects)
                    }
                    updateTime = patched.stringOrNull("updateTime") ?: updateTime
                    subjectsError = null
                    subjectsPushBlocked = false
                    if (!membershipOrItemsDirty && !trySchedulePatch) return
                } catch (e: HttpFailure) {
                    if (isPreconditionFailed(e) && attempt < 2) continue
                    if (isPermissionDenied(e)) {
                        subjectsPushBlocked = true
                        subjectsError = "Grup dersleri sunucuya kaydedilemedi. " +
                            "Firebase güvenlik kuralları \"subjects\" alanına izin vermiyor olabilir."
                    } else {
                        throw e
                    }
                }
            }

            if (trySchedulePatch && scheduleJson != null) {
                try {
                    val patched = authed { headers ->
                        patchGroup(headers, code, updateTime, scheduleJson = scheduleJson)
                    }
                    updateTime = patched.stringOrNull("updateTime") ?: updateTime
                    scheduleError = null
                    schedulePushBlocked = false
                    if (!membershipOrItemsDirty) return
                } catch (e: HttpFailure) {
                    if (isPreconditionFailed(e) && attempt < 2) continue
                    if (isPermissionDenied(e)) {
                        schedulePushBlocked = true
                        scheduleError = "Grup ders programı sunucuya kaydedilemedi. " +
                            "Firebase güvenlik kuralları \"scheduleJson\" alanına izin vermiyor olabilir " +
                            "(güncel firestore.rules dosyasını Firebase Konsolu'ndan yayınla)."
                    } else {
                        throw e
                    }
                }
            }

            if (!membershipOrItemsDirty) return

            try {
                authed { headers ->
                    patchGroup(
                        headers,
                        code,
                        updateTime,
                        members = if (membershipDirty) newMembers else null,
                        names = if (membershipDirty) names else null,
                        itemsJson = itemsJson,
                    )
                }
                return
            } catch (e: HttpFailure) {
                if (isPreconditionFailed(e) && attempt < 2) continue
                throw e
            }
        }
        throw SyncException("Eşleşme aynı anda güncellendi. Birkaç saniye sonra tekrar dene.")
    }

    // ------------------------------------------------------- Fotoğraf eşitleme

    /**
     * Hesap yedeğindeki kişisel ödev fotoğraflarını `users/{uid}/photos/{ad}`
     * alt koleksiyonu üzerinden eşitler. Hata durumunda yedeklemeyi bozmaz.
     */
    suspend fun syncPersonalPhotos(uid: String, store: HomeworkStore) {
        syncPhotosForOwner("users/$uid", store.all.filter { !it.isGroupHomework }, store)
    }

    /**
     * Eşleşme grubundaki ödev fotoğraflarını `groups/{kod}/photos/{ad}`
     * alt koleksiyonu üzerinden eşitler. Gerekirse sıkıştırarak yükler,
     * cihazda eksik olanları indirir.
     */
    internal suspend fun syncGroupPhotos(code: String, store: HomeworkStore) {
        syncPhotosForOwner("groups/$code", store.groupHomeworks(code), store)
    }

    private fun isSafePhotoName(name: String): Boolean {
        if (name.length !in 5..80) return false
        return name.none { it == '/' || it == '\\' || it == '?' || it == '#' || it == '%' }
    }

    private suspend fun syncPhotosForOwner(
        ownerPath: String,
        homeworks: List<Homework>,
        store: HomeworkStore,
    ) {
        if (ownerPath in photoBlockedOwners) return
        val names = homeworks.mapNotNull { it.photoName?.takeIf { n -> n.isNotBlank() } }
            .filter { isSafePhotoName(it) }
            .distinct()
        if (names.isEmpty()) return
        val photosDir = AppPaths.photosDir
        val unavailable = photoUnavailableNames.getOrPut(ownerPath) { mutableSetOf() }
        val known = photoRemoteNames[ownerPath]
        val missingLocal = names.filter { !OtsFile(photosDir, it).exists() && it !in unavailable }
        val unknownLocal = names.filter { OtsFile(photosDir, it).exists() && (known == null || it !in known) }
        if (missingLocal.isEmpty() && unknownLocal.isEmpty()) return
        try {
            val remote = authed { headers -> listOwnerPhotos(headers, ownerPath) }.toMutableSet()
            var downloadedAny = false
            for (name in missingLocal) {
                if (name in remote) {
                    if (downloadOwnerPhoto(ownerPath, name)) {
                        downloadedAny = true
                    } else {
                        unavailable.add(name)
                    }
                } else {
                    unavailable.add(name)
                }
            }
            for (name in names) {
                if (name in unavailable || name in remote) continue
                val file = OtsFile(photosDir, name)
                if (file.exists()) {
                    if (uploadOwnerPhoto(ownerPath, name, file.readBytes())) {
                        remote.add(name)
                    }
                }
            }
            photoRemoteNames[ownerPath] = remote
            if (downloadedAny) store.refreshAfterPhotoSync()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val denied = (e is HttpFailure && e.status == 403) ||
                e.message.orEmpty().let { it.contains("PERMISSION_DENIED") || it.contains("İzin reddedildi") }
            if (denied) {
                photoBlockedOwners.add(ownerPath)
                println("ÖTS: Fotoğraf eşitleme izni yok; güncel firestore.rules dosyasını yayınla.")
            } else {
                println("ÖTS: Fotoğraf eşitleme hatası: $e")
            }
        }
    }

    private suspend fun listOwnerPhotos(headers: Map<String, String>, ownerPath: String): Set<String> {
        val res = firestore(
            headers,
            "GET",
            "$baseUrl/$ownerPath/photos?pageSize=300&mask.fieldPaths=updatedAt",
        )
        val docs = res["documents"] as? JsonArray ?: return emptySet()
        val out = LinkedHashSet<String>()
        for (el in docs) {
            val obj = el as? JsonObject ?: continue
            val docName = obj.stringOrNull("name") ?: continue
            val id = docName.substringAfterLast('/')
            if (isSafePhotoName(id)) out.add(id)
        }
        return out
    }

    /** Sahibin tüm bulut fotoğraflarını siler (grup silinmeden önce temizlik için). */
    private suspend fun deleteOwnerPhotos(headers: Map<String, String>, ownerPath: String) {
        var pageToken: String? = null
        do {
            val url = buildString {
                append("$baseUrl/$ownerPath/photos?pageSize=300&mask.fieldPaths=updatedAt")
                if (!pageToken.isNullOrEmpty()) append("&pageToken=${encodeQuery(pageToken!!)}")
            }
            val res = try {
                firestore(headers, "GET", url)
            } catch (e: HttpFailure) {
                if (e.status == 403 || e.status == 404) return
                throw e
            }
            val docs = res["documents"] as? JsonArray ?: return
            for (el in docs) {
                val obj = el as? JsonObject ?: continue
                val docName = obj.stringOrNull("name") ?: continue
                val id = docName.substringAfterLast('/')
                if (!isSafePhotoName(id)) continue
                try {
                    firestore(headers, "DELETE", "$baseUrl/$ownerPath/photos/$id")
                } catch (e: HttpFailure) {
                    if (e.status != 404 && e.status != 403) throw e
                }
            }
            pageToken = res.stringOrNull("nextPageToken")
        } while (!pageToken.isNullOrEmpty())
    }

    private suspend fun downloadOwnerPhoto(ownerPath: String, name: String): Boolean {
        val bytes = try {
            authed { headers ->
                val doc = try {
                    firestore(headers, "GET", "$baseUrl/$ownerPath/photos/$name")
                } catch (e: HttpFailure) {
                    if (e.status == 404) null else throw e
                }
                val fields = doc?.get("fields") as? JsonObject ?: return@authed null
                val data = readString(fields["data"])
                if (data.isEmpty()) null else base64Decode(data)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val denied = (e is HttpFailure && e.status == 403) ||
                e.message.orEmpty().let { it.contains("PERMISSION_DENIED") || it.contains("İzin reddedildi") }
            if (denied) throw e
            println("ÖTS: Fotoğraf indirilemedi ($name): $e")
            return false
        } ?: return false
        if (bytes.isEmpty()) return false
        return try {
            AppPaths.photosDir.mkdirs()
            val target = OtsFile(AppPaths.photosDir, name)
            val temp = OtsFile(AppPaths.photosDir, "$name.part")
            temp.writeBytes(bytes)
            temp.moveReplacing(target)
            true
        } catch (e: Exception) {
            println("ÖTS: Fotoğraf kaydedilemedi ($name): $e")
            false
        }
    }

    private suspend fun uploadOwnerPhoto(ownerPath: String, name: String, raw: ByteArray): Boolean {
        val compact = compactForSync(raw)
        if (compact.isEmpty() || base64Encode(compact).length > 880_000) {
            println("ÖTS: Fotoğraf eşitleme için çok büyük: $name")
            return false
        }
        val body = buildJsonObject {
            put(
                "fields",
                buildJsonObject {
                    put("data", buildJsonObject { put("stringValue", base64Encode(compact)) })
                    put("updatedAt", buildJsonObject { put("stringValue", isoMillis(Clock.System.now())) })
                },
            )
        }
        return try {
            authed { headers ->
                firestore(headers, "PATCH", "$baseUrl/$ownerPath/photos/$name", body = body)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val denied = (e is HttpFailure && e.status == 403) ||
                e.message.orEmpty().let { it.contains("PERMISSION_DENIED") || it.contains("İzin reddedildi") }
            if (denied) throw e
            println("ÖTS: Fotoğraf yüklenemedi ($name): $e")
            false
        }
    }

    /** Bulut için fotoğrafı sıkıştırır: önce 1024 px/%72, gerekirse 800 px/%60. */
    private fun compactForSync(raw: ByteArray): ByteArray {
        val first = compressJpeg(raw, 1024, 72) ?: raw
        if (first.size <= 620_000) return first
        val second = compressJpeg(raw, 800, 60) ?: first
        return if (second.size <= 620_000) second else first
    }

    // ------------------------------------------------------------- Firebase REST

    private fun isPreconditionFailed(e: HttpFailure): Boolean {
        val m = e.message.orEmpty().uppercase()
        return e.status == 409 || (e.status == 400 && m.contains("FAILED_PRECONDITION"))
    }

    private fun isPermissionDenied(e: HttpFailure): Boolean {
        val m = e.message.orEmpty().uppercase()
        return e.status == 403 || m.contains("PERMISSION_DENIED")
    }

    private fun authHeaders(): Map<String, String> = mapOf(
        "Authorization" to "Bearer $idToken",
        "Content-Type" to "application/json; charset=utf-8",
    )

    /** İstekleri geçerli bir oturumla yapar; 401 alırsa oturumu yenileyip isteği bir kez daha dener. */
    private suspend fun <T> authed(action: suspend (Map<String, String>) -> T): T {
        ensureAuth()
        try {
            return action(authHeaders())
        } catch (e: HttpFailure) {
            if (e.status == 401) {
                ensureAuth(force = true)
                return action(authHeaders())
            }
            throw e
        }
    }

    private suspend fun ensureAuth(force: Boolean = false) {
        if (!isConfigured) {
            throw SyncException("Eşleşme için önce Firebase ayarlarını gir.")
        }
        val now = Clock.System.now()
        val expiry = tokenExpiry
        if (!force && uid != null && idToken != null && expiry != null &&
            now.isBefore(expiry - 2.minutes)
        ) {
            return
        }

        // 1) Refresh token varsa oturumu yenile.
        if (!refreshToken.isNullOrEmpty()) {
            try {
                val res = httpJson(
                    "POST",
                    "https://securetoken.googleapis.com/v1/token?key=$apiKey",
                    body = buildJsonObject {
                        put("grant_type", "refresh_token")
                        put("refresh_token", refreshToken!!)
                    },
                )
                idToken = res.stringOrNull("id_token")
                refreshToken = res.stringOrNull("refresh_token") ?: refreshToken
                uid = res.stringOrNull("user_id") ?: uid
                val expiresIn = res.stringOrNull("expires_in")?.toIntOrNull() ?: res.intOrNull("expires_in") ?: 3600
                tokenExpiry = now.plusSeconds(expiresIn.toLong())
                if (idToken != null && uid != null) {
                    save()
                    return
                }
            } catch (e: Exception) {
                println("ÖTS: Oturum yenilenemedi, yeniden anonim giriş denenecek: $e")
                refreshToken = null
                idToken = null
            }
        }

        // 2) Anonim (misafir) oturum aç.
        val res = httpJson(
            "POST",
            "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey",
            body = buildJsonObject { put("returnSecureToken", true) },
        )
        idToken = res.stringOrNull("idToken")
        refreshToken = res.stringOrNull("refreshToken")
        uid = res.stringOrNull("localId")
        val expiresIn = res.stringOrNull("expiresIn")?.toIntOrNull() ?: res.intOrNull("expiresIn") ?: 3600
        tokenExpiry = now.plusSeconds(expiresIn.toLong())
        if (idToken == null || uid == null) {
            throw SyncException("Firebase oturumu açılamadı. API anahtarını kontrol et.")
        }
        save()
    }

    private suspend fun httpJson(
        method: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        body: JsonObject? = null,
    ): JsonObject = withContext(otsIoDispatcher()) {
        val upper = method.uppercase()
        val payload = when (upper) {
            "GET", "DELETE", "HEAD" -> null
            else -> (body ?: buildJsonObject { }).toString().encodeToByteArray()
        }
        val response = try {
            client.execute(
                method = upper,
                url = url,
                headers = headers,
                body = payload,
                contentType = "application/json; charset=utf-8",
            )
        } catch (_: HttpTimeoutException) {
            throw HttpFailure(408, "TIMEOUT")
        } catch (_: HttpNetworkException) {
            throw HttpFailure(0, "NO_INTERNET")
        } catch (_: Exception) {
            throw HttpFailure(0, "NO_INTERNET")
        }

        val raw = response.bodyText
        val decoded: JsonObject = try {
            if (raw.isNotBlank()) Json.parseToJsonElement(raw) as? JsonObject ?: buildJsonObject { }
            else buildJsonObject { }
        } catch (_: Exception) {
            buildJsonObject { }
        }

        if (response.code < 200 || response.code >= 300) {
            val error = decoded["error"]
            val message: String? = when (error) {
                is JsonObject -> error.stringOrNull("message")
                is JsonPrimitive -> if (error.isString) error.content else error.content
                else -> null
            }
            if (response.code == 408 || message == "TIMEOUT") throw HttpFailure(408, "TIMEOUT")
            if (response.code == 0 || message == "NO_INTERNET") throw HttpFailure(0, "NO_INTERNET")
            throw HttpFailure(response.code, message ?: "HTTP ${response.code}")
        }
        decoded
    }

    private suspend fun firestore(
        headers: Map<String, String>,
        method: String,
        url: String,
        body: JsonObject? = null,
    ): JsonObject {
        try {
            return httpJson(method, url, headers, body)
        } catch (e: HttpFailure) {
            if (e.status == 408) {
                throw SyncException("Sunucuya ulaşılamadı (zaman aşımı). İnternet bağlantını kontrol et.")
            }
            if (e.status == 0) {
                throw SyncException("İnternet bağlantısı kurulamadı. Bağlantını kontrol edip tekrar dene.")
            }
            throw e
        }
    }

    private suspend fun fetchGroup(headers: Map<String, String>, code: String): GroupDoc? {
        val data = try {
            firestore(headers, "GET", "$baseUrl/groups/$code")
        } catch (e: SyncException) {
            throw e
        } catch (e: HttpFailure) {
            if (e.status == 404) return null
            throw e
        }
        val fields = data["fields"] as? JsonObject ?: return null
        return GroupDoc(
            members = readStringArray(fields["members"]),
            names = readStringMap(fields["names"]),
            itemsJson = readString(fields["itemsJson"]),
            subjects = readStringArray(fields["subjects"]),
            scheduleJson = readString(fields["scheduleJson"]),
            updateTime = data.stringOrNull("updateTime") ?: "",
        )
    }

    private suspend fun patchGroup(
        headers: Map<String, String>,
        code: String,
        updateTime: String,
        members: List<String>? = null,
        names: Map<String, String>? = null,
        itemsJson: String? = null,
        subjects: List<String>? = null,
        scheduleJson: String? = null,
    ): JsonObject {
        val masks = ArrayList<String>()
        val fields = LinkedHashMap<String, JsonElement>()
        if (members != null) {
            masks.add("members")
            fields["members"] = encodeStringArray(members)
        }
        if (names != null) {
            masks.add("names")
            fields["names"] = encodeStringMap(names)
        }
        if (itemsJson != null) {
            masks.add("itemsJson")
            fields["itemsJson"] = buildJsonObject { put("stringValue", itemsJson) }
        }
        if (subjects != null) {
            masks.add("subjects")
            fields["subjects"] = encodeStringArray(subjects)
        }
        if (scheduleJson != null) {
            masks.add("scheduleJson")
            fields["scheduleJson"] = buildJsonObject { put("stringValue", scheduleJson) }
        }
        val params = ArrayList<String>()
        params.add("currentDocument.updateTime=${encodeQuery(updateTime)}")
        for (m in masks) params.add("updateMask.fieldPaths=$m")
        val url = "$baseUrl/groups/$code?${params.joinToString("&")}"
        val body = buildJsonObject { put("fields", JsonObject(fields)) }
        return firestore(headers, "PATCH", url, body)
    }

    private suspend fun deleteGroup(headers: Map<String, String>, code: String) {
        firestore(headers, "DELETE", "$baseUrl/groups/$code")
    }

    private fun encodeQuery(value: String): String = buildString {
        val hex = "0123456789ABCDEF"
        for (byte in value.encodeToByteArray()) {
            val c = byte.toInt() and 0xFF
            val ch = c.toChar()
            if (c < 128 && (ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch == '.' || ch == '~')) {
                append(ch)
            } else {
                append('%')
                append(hex[c shr 4])
                append(hex[c and 15])
            }
        }
    }

    // --------------------------------------------------- Firestore alan dönüşümü

    private fun groupFields(
        members: List<String>,
        names: Map<String, String>,
        itemsJson: String,
    ): JsonObject = buildJsonObject {
        put("members", encodeStringArray(members))
        put("names", encodeStringMap(names))
        put("itemsJson", buildJsonObject { put("stringValue", itemsJson) })
    }

    private fun encodeStringArray(values: List<String>): JsonObject = buildJsonObject {
        if (values.isEmpty()) {
            put("arrayValue", buildJsonObject { })
        } else {
            put(
                "arrayValue",
                buildJsonObject {
                    put(
                        "values",
                        buildJsonArray {
                            for (v in values) add(buildJsonObject { put("stringValue", v) })
                        },
                    )
                },
            )
        }
    }

    private fun encodeStringMap(values: Map<String, String>): JsonObject = buildJsonObject {
        put(
            "mapValue",
            buildJsonObject {
                put(
                    "fields",
                    buildJsonObject {
                        for ((k, v) in values) put(k, buildJsonObject { put("stringValue", v) })
                    },
                )
            },
        )
    }

    private fun readStringArray(field: JsonElement?): List<String> {
        val obj = field as? JsonObject ?: return emptyList()
        val array = obj["arrayValue"] as? JsonObject ?: return emptyList()
        val values = array["values"] as? JsonArray ?: return emptyList()
        return values.mapNotNull { v ->
            (v as? JsonObject)?.stringOrNull("stringValue")
        }
    }

    private fun readStringMap(field: JsonElement?): Map<String, String> {
        val obj = field as? JsonObject ?: return emptyMap()
        val mapValue = obj["mapValue"] as? JsonObject ?: return emptyMap()
        val fields = mapValue["fields"] as? JsonObject ?: return emptyMap()
        val result = LinkedHashMap<String, String>()
        for ((key, value) in fields) {
            val s = (value as? JsonObject)?.stringOrNull("stringValue")
            if (s != null) result[key] = s
        }
        return result
    }

    private fun readString(field: JsonElement?): String =
        (field as? JsonObject)?.stringOrNull("stringValue") ?: ""
}
