package com.example.proje.model

import com.example.proje.util.boolOrNull
import com.example.proje.util.isoMillis
import com.example.proje.util.parseInstantOrNull
import com.example.proje.util.stringOrNull
import kotlinx.datetime.Instant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Kitap cevabı alanlarının güvenli uzunluk sınırları (Firestore grup boyutuyla uyumlu). */
const val kMaxBookAnswerBookLength = 80
const val kMaxBookAnswerUnitLength = 120
const val kMaxBookAnswerPageLength = 40
const val kMaxBookAnswerQuestionLength = 600
const val kMaxBookAnswerTextLength = 4000
const val kMaxBookAnswersPerHomework = 20
const val kMaxCustomBookAnswers = 500

/**
 * 10. sınıf ders kitaplarına yardımcı olacak tek bir cevap kaydı.
 *
 * Kayıtlar ÖTS için özgün hazırlanmış konu soruları/cevapları olabileceği gibi
 * öğrencinin kendi eklediği ([custom] = true) cevaplar da olabilir. Bir ödeve
 * eklendiğinde bu nesnenin anlık kopyası ödevle birlikte saklanır; böylece
 * eşleşme grubundaki arkadaşlar da cevabı görebilir ve yazdırabilir.
 */
data class BookAnswer(
    val id: String,
    val book: String,
    val unit: String = "",
    val page: String = "",
    val question: String,
    val answer: String,
    val custom: Boolean = false,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
) {
    val pageLabel: String get() = page.trim().ifEmpty { "Sayfa belirtilmedi" }
    val unitLabel: String get() = unit.trim().ifEmpty { "Genel" }

    fun toJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("book", book)
        put("unit", unit)
        put("page", page)
        put("question", question)
        put("answer", answer)
        put("custom", custom)
        createdAt?.let { put("createdAt", isoMillis(it)) }
        updatedAt?.let { put("updatedAt", isoMillis(it)) }
    }

    companion object {
        fun fromJson(json: JsonObject): BookAnswer = BookAnswer(
            id = json.stringOrNull("id") ?: newId(),
            book = json.stringOrNull("book") ?: "Genel",
            unit = json.stringOrNull("unit") ?: "",
            page = json.stringOrNull("page") ?: "",
            question = json.stringOrNull("question") ?: "",
            answer = json.stringOrNull("answer") ?: "",
            custom = json.boolOrNull("custom") ?: false,
            createdAt = parseInstantOrNull(json.stringOrNull("createdAt")),
            updatedAt = parseInstantOrNull(json.stringOrNull("updatedAt")),
        )
    }
}

private fun normalizeBookSearch(value: String): String = value
    .lowercase()
    .replace("i\u0307", "i")
    .replace('ı', 'i')
    .replace('İ', 'i')
    .replace('I', 'i')
    .trim()

/** Kitap filtresi ve Türkçe harf duyarlı olmayan arama ile cevapları süzer. */
fun filterBookAnswers(
    answers: List<BookAnswer>,
    query: String,
    book: String? = null,
): List<BookAnswer> {
    val q = normalizeBookSearch(query)
    return answers.filter { item ->
        val bookMatches = book.isNullOrBlank() || item.book == book
        if (!bookMatches) return@filter false
        if (q.isEmpty()) return@filter true
        listOf(item.book, item.unit, item.page, item.question, item.answer)
            .any { normalizeBookSearch(it).contains(q) }
    }
}
