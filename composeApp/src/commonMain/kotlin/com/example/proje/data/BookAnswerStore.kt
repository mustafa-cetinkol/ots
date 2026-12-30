package com.example.proje.data

import androidx.compose.runtime.mutableStateOf
import com.example.proje.model.BookAnswer
import com.example.proje.model.kMaxBookAnswerBookLength
import com.example.proje.model.kMaxBookAnswerPageLength
import com.example.proje.model.kMaxBookAnswerQuestionLength
import com.example.proje.model.kMaxBookAnswerTextLength
import com.example.proje.model.kMaxBookAnswerUnitLength
import com.example.proje.model.kMaxCustomBookAnswers
import com.example.proje.model.newId
import com.example.proje.platform.AppPaths
import com.example.proje.platform.OtsFile
import com.example.proje.util.arrayOrNull
import com.example.proje.util.isoMillis
import com.example.proje.util.stringOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val kEpochInstant: Instant = Instant.fromEpochMilliseconds(0)

/** Kitap cevabı JSON içe aktarma sonucu. */
data class BookAnswerImportResult(
    val added: Int,
    val skipped: Int,
    val error: String? = null,
)

private fun answerDedupeKey(book: String, unit: String, page: String, question: String, answer: String): String =
    listOf(book, unit, page, question, answer)
        .joinToString("\u0001") { it.trim().replace(Regex("\\s+"), " ").lowercase() }

/**
 * 10. sınıf kitap cevaplarının cihazdaki kaynağı.
 *
 * Hazır (Evvel Cevap kaynaklı) cevaplar uygulamayla gelir; öğrencinin eklediği cevaplar
 * `book_answers.json` dosyasında saklanır. Bir cevap ödeve eklendiğinde
 * ödevin içine kopyalanır, böylece eşleşme grubu ve yedeklerle birlikte taşınır.
 */
class BookAnswerStore private constructor() {
    companion object {
        val instance: BookAnswerStore by lazy { BookAnswerStore() }
    }

    private val customAnswers = ArrayList<BookAnswer>()
    private val versionState = mutableStateOf(0)
    val version: Int get() = versionState.value

    private var loaded = false
    private val file: OtsFile get() = OtsFile(AppPaths.root, "book_answers.json")

    private fun bump() {
        versionState.value++
    }

    private fun ensureLoaded() {
        if (!loaded) load()
    }

    /** Kayıtlı kullanıcı cevaplarını okur (uygulama açılışında bir kez çağrılır). */
    fun load() {
        if (loaded) return
        loaded = true
        try {
            AppPaths.root.mkdirs()
            if (file.exists()) {
                val raw = file.readText()
                if (raw.isNotBlank()) {
                    val data = Json.parseToJsonElement(raw) as? JsonObject
                    val list = data?.arrayOrNull("answers")
                    if (list != null) {
                        customAnswers.clear()
                        customAnswers.addAll(
                            list.mapNotNull { it as? JsonObject }
                                .map { BookAnswer.fromJson(it).copy(custom = true) }
                                .filter { it.id.isNotEmpty() && it.question.isNotBlank() && it.answer.isNotBlank() },
                        )
                    }
                }
            }
        } catch (e: Exception) {
            println("ÖTS: Kitap cevapları okunamadı: $e")
        }
        bump()
    }

    private fun persist() {
        try {
            AppPaths.root.mkdirs()
            val data = buildJsonObject {
                put("version", 1)
                put("answers", buildJsonArray { customAnswers.forEach { add(it.toJson()) } })
            }.toString()
            val temp = OtsFile(AppPaths.root, "book_answers.json.tmp")
            temp.writeText(data)
            temp.moveReplacing(file)
        } catch (e: Exception) {
            println("ÖTS: Kitap cevapları kaydedilemedi: $e")
        }
    }

    /** Hazır kitap cevabı bankası (Evvel Cevap kaynaklı). */
    val builtIn: List<BookAnswer> get() = kGrade10AnswerBank

    /** Kullanıcının eklediği cevaplar (en son güncellenen üstte). */
    val custom: List<BookAnswer>
        get() {
            ensureLoaded()
            versionState.value
            return customAnswers.sortedByDescending { it.updatedAt ?: it.createdAt ?: kEpochInstant }
        }

    /** Hazır ve kullanıcı cevaplarının tamamı. */
    val all: List<BookAnswer>
        get() {
            ensureLoaded()
            versionState.value
            return kGrade10AnswerBank + customAnswers.sortedByDescending {
                it.updatedAt ?: it.createdAt ?: kEpochInstant
            }
        }

    /** Cevaplarda geçen farklı kitap/ders adları (hazır bankadaki sırayla). */
    fun books(): List<String> {
        ensureLoaded()
        versionState.value
        val seen = HashSet<String>()
        val result = ArrayList<String>()
        for (item in all) {
            val key = item.book.trim()
            if (key.isNotEmpty() && seen.add(key)) result.add(key)
        }
        return result
    }

    fun findById(id: String): BookAnswer? {
        ensureLoaded()
        versionState.value
        return all.firstOrNull { it.id == id }
    }

    private data class Draft(
        val book: String,
        val unit: String,
        val page: String,
        val question: String,
        val answer: String,
    )

    private fun normalizeDraft(
        book: String,
        unit: String,
        page: String,
        question: String,
        answer: String,
    ): Any {
        val b = book.trim().replace(Regex("\\s+"), " ")
        val u = unit.trim().replace(Regex("\\s+"), " ")
        val p = page.trim().replace(Regex("\\s+"), " ")
        val q = question.trim()
        val a = answer.trim()
        if (b.isEmpty()) return "Kitap / ders adı boş olamaz."
        if (b.length > kMaxBookAnswerBookLength) return "Kitap adı en fazla $kMaxBookAnswerBookLength karakter olabilir."
        if (u.length > kMaxBookAnswerUnitLength) return "Ünite / konu en fazla $kMaxBookAnswerUnitLength karakter olabilir."
        if (p.length > kMaxBookAnswerPageLength) return "Sayfa bilgisi en fazla $kMaxBookAnswerPageLength karakter olabilir."
        if (q.isEmpty()) return "Soru boş olamaz."
        if (q.length > kMaxBookAnswerQuestionLength) return "Soru en fazla $kMaxBookAnswerQuestionLength karakter olabilir."
        if (a.isEmpty()) return "Cevap boş olamaz."
        if (a.length > kMaxBookAnswerTextLength) return "Cevap en fazla $kMaxBookAnswerTextLength karakter olabilir."
        return Draft(b, u, p, q, a)
    }

    /** Kullanıcı cevabı ekler. Başarılıysa null, aksi hâlde kullanıcıya gösterilecek hata metnini döner. */
    fun addCustom(
        book: String,
        unit: String,
        page: String,
        question: String,
        answer: String,
    ): String? {
        ensureLoaded()
        if (customAnswers.size >= kMaxCustomBookAnswers) {
            return "En fazla $kMaxCustomBookAnswers kendi cevabını ekleyebilirsin."
        }
        val draft = normalizeDraft(book, unit, page, question, answer)
        if (draft is String) return draft
        draft as Draft
        val now = Clock.System.now()
        customAnswers.add(
            BookAnswer(
                id = "custom-${newId()}",
                book = draft.book,
                unit = draft.unit,
                page = draft.page,
                question = draft.question,
                answer = draft.answer,
                custom = true,
                createdAt = now,
                updatedAt = now,
            ),
        )
        persist()
        bump()
        return null
    }

    /** Kullanıcı cevabını günceller. Başarılıysa null, aksi hâlde hata metnini döner. */
    fun updateCustom(
        id: String,
        book: String,
        unit: String,
        page: String,
        question: String,
        answer: String,
    ): String? {
        ensureLoaded()
        val index = customAnswers.indexOfFirst { it.id == id }
        if (index < 0) return "Cevap bulunamadı."
        val draft = normalizeDraft(book, unit, page, question, answer)
        if (draft is String) return draft
        draft as Draft
        val old = customAnswers[index]
        customAnswers[index] = old.copy(
            book = draft.book,
            unit = draft.unit,
            page = draft.page,
            question = draft.question,
            answer = draft.answer,
            updatedAt = Clock.System.now(),
        )
        persist()
        bump()
        return null
    }

    /** Kullanıcı cevabını siler (hazır bankadaki cevaplar silinemez). */
    fun deleteCustom(id: String) {
        ensureLoaded()
        val removed = customAnswers.removeAll { it.id == id }
        if (removed) {
            persist()
            bump()
        }
    }

    /**
     * Kullanıcının kendi cevaplarını JSON metni olarak dışa aktarır.
     * Biçim: `{"version":1,"answers":[{book,unit,page,question,answer}, ...]}`.
     */
    fun exportCustomJson(): String {
        ensureLoaded()
        versionState.value
        return buildJsonObject {
            put("version", 1)
            put("exportedAt", isoMillis(Clock.System.now()))
            put(
                "answers",
                buildJsonArray {
                    customAnswers.sortedByDescending { it.updatedAt ?: it.createdAt ?: kEpochInstant }.forEach { add(it.toJson()) }
                },
            )
        }.toString()
    }

    /**
     * JSON dosyasından toplu kullanıcı cevabı içe aktarır. Hem
     * `{"answers":[...]}` hem de düz `[...]` listesi kabul edilir; geçersiz,
     * tekrar eden ya da sınırı aşan kayıtlar atlanır.
     */
    fun importCustomJson(raw: String): BookAnswerImportResult {
        ensureLoaded()
        val parsed = try {
            Json.parseToJsonElement(raw)
        } catch (_: Exception) {
            return BookAnswerImportResult(0, 0, "Dosya geçerli bir JSON değil.")
        }
        val array: JsonArray = when (parsed) {
            is JsonArray -> parsed
            is JsonObject -> parsed.arrayOrNull("answers")
                ?: return BookAnswerImportResult(0, 0, "JSON içinde 'answers' listesi bulunamadı.")
            else -> return BookAnswerImportResult(0, 0, "JSON içinde cevap listesi bulunamadı.")
        }
        var added = 0
        var skipped = 0
        val existingKeys = HashSet<String>()
        for (item in customAnswers) {
            existingKeys.add(answerDedupeKey(item.book, item.unit, item.page, item.question, item.answer))
        }
        val now = Clock.System.now()
        for (element in array) {
            val obj = element as? JsonObject
            if (obj == null) {
                skipped++
                continue
            }
            val item = BookAnswer.fromJson(obj)
            val draft = normalizeDraft(item.book, item.unit, item.page, item.question, item.answer)
            if (draft is String) {
                skipped++
                continue
            }
            draft as Draft
            if (!existingKeys.add(answerDedupeKey(draft.book, draft.unit, draft.page, draft.question, draft.answer))) {
                skipped++
                continue
            }
            if (customAnswers.size >= kMaxCustomBookAnswers) {
                skipped++
                continue
            }
            customAnswers.add(
                BookAnswer(
                    id = "custom-${newId()}",
                    book = draft.book,
                    unit = draft.unit,
                    page = draft.page,
                    question = draft.question,
                    answer = draft.answer,
                    custom = true,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            added++
        }
        if (added > 0) {
            persist()
            bump()
        }
        return BookAnswerImportResult(added, skipped)
    }

    /** Testlerde depoyu sıfırdan yüklemek için. */
    fun resetForTests() {
        customAnswers.clear()
        loaded = false
        bump()
    }
}
