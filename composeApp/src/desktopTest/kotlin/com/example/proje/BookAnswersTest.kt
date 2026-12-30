package com.example.proje

import com.example.proje.data.BookAnswerStore
import com.example.proje.data.kGrade10AnswerBank
import com.example.proje.model.BookAnswer
import com.example.proje.model.Homework
import com.example.proje.model.QuestionItem
import com.example.proje.model.filterBookAnswers
import com.example.proje.model.kMaxBookAnswerBookLength
import com.example.proje.model.kMaxBookAnswerPageLength
import com.example.proje.model.kMaxBookAnswerQuestionLength
import com.example.proje.model.kMaxBookAnswerTextLength
import com.example.proje.model.kMaxBookAnswerUnitLength
import com.example.proje.platform.AppPaths
import com.example.proje.service.mergeGroupItems
import com.example.proje.util.*
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BookAnswersTest {
    private val sampleAnswer = BookAnswer(
        id = "custom-ornek",
        book = "Matematik",
        unit = "1. Ünite: Sayma ve Olasılık",
        page = "s. 12-15",
        question = "5 farklı kalem arasından 2'si kaç şekilde seçilir?",
        answer = "C(5,2) = 10",
        custom = true,
        createdAt = Instant.parse("2026-12-29T08:00:00Z"),
        updatedAt = Instant.parse("2026-12-29T09:30:00Z"),
    )

    @Test
    fun builtInBankIsCompleteAndWithinLimits() {
        assertTrue(kGrade10AnswerBank.size >= 300, "Beklenen hazır cevap sayısı en az 300")
        val books = kGrade10AnswerBank.map { it.book }.distinct()
        assertTrue(books.contains("Matematik"))
        assertTrue(books.contains("Fizik"))
        assertTrue(books.contains("Kimya"))
        assertTrue(books.contains("Biyoloji"))
        assertTrue(books.contains("Türk Dili ve Edebiyatı"))
        assertTrue(books.contains("Tarih"))
        assertTrue(books.contains("Coğrafya"))
        assertTrue(books.contains("İngilizce"))
        assertTrue(books.contains("Felsefe"))
        assertTrue(books.contains("Din Kültürü ve Ahlak Bilgisi"))
        assertTrue(books.contains("Peygamberimizin Hayatı"))
        assertTrue(books.contains("Kur'an-ı Kerim"))
        assertTrue(books.contains("Siyer"))

        val ids = kGrade10AnswerBank.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "Hazır cevap kimlikleri benzersiz olmalı")
        for (answer in kGrade10AnswerBank) {
            assertFalse(answer.custom, "Hazır kitap cevapları custom=false olmalı")
            assertTrue(answer.book.isNotBlank())
            assertTrue(answer.unit.isNotBlank())
            assertTrue(answer.page.isNotBlank())
            assertTrue(answer.question.isNotBlank())
            assertTrue(answer.answer.isNotBlank())
            assertTrue(answer.book.length <= kMaxBookAnswerBookLength)
            assertTrue(answer.unit.length <= kMaxBookAnswerUnitLength)
            assertTrue(answer.page.length <= kMaxBookAnswerPageLength)
            assertTrue(answer.question.length <= kMaxBookAnswerQuestionLength)
            assertTrue(answer.answer.length <= kMaxBookAnswerTextLength)
        }
    }

    @Test
    fun filteringHandlesTurkishCharactersBookAndAnswerText() {
        val all = kGrade10AnswerBank
        val math = filterBookAnswers(all, "", "Matematik")
        assertTrue(math.isNotEmpty())
        assertTrue(math.all { it.book == "Matematik" })

        val caseInsensitive = filterBookAnswers(all, "FELSEFE")
        assertTrue(caseInsensitive.any { it.book == "Felsefe" })

        val withDotlessI = filterBookAnswers(all, "fizik")
        assertTrue(withDotlessI.any { it.book == "Fizik" })

        val byAnswer = filterBookAnswers(all, "Pisagor")
        assertTrue(byAnswer.any { it.book == "Matematik" })

        val unmatched = filterBookAnswers(all, "bu metin hiçbir cevapta yok", "Matematik")
        assertTrue(unmatched.isEmpty())
    }

    @Test
    fun answerJsonRoundTripKeepsAllFields() {
        val copy = BookAnswer.fromJson(sampleAnswer.toJson())
        assertEquals(sampleAnswer, copy)
        val minimal = BookAnswer.fromJson(
            buildJsonObject {
                put("id", "x")
                put("question", "Soru")
                put("answer", "Cevap")
            },
        )
        assertEquals("Genel", minimal.book)
        assertEquals("Sayfa belirtilmedi", minimal.pageLabel)
        assertEquals("Genel", minimal.unitLabel)
        assertFalse(minimal.custom)
        assertNull(minimal.createdAt)
    }

    @Test
    fun customAnswerStorePersistsValidatesAndProtectsBuiltIns() {
        val dir = Files.createTempDirectory("ots-bookanswers").toFile()
        AppPaths.setRoot(dir.absolutePath)
        val store = BookAnswerStore.instance
        store.resetForTests()
        store.load()
        assertEquals(0, store.custom.size)

        assertNotNull(store.addCustom("", "", "", "Soru", "Cevap"))
        assertNotNull(store.addCustom("Matematik", "", "", "", "Cevap"))
        assertNotNull(store.addCustom("Matematik", "", "", "Soru", "   "))
        assertNotNull(store.addCustom("x".repeat(kMaxBookAnswerBookLength + 1), "", "", "Soru", "Cevap"))
        assertNotNull(store.addCustom("Matematik", "u".repeat(kMaxBookAnswerUnitLength + 1), "", "Soru", "Cevap"))
        assertNotNull(store.addCustom("Matematik", "", "p".repeat(kMaxBookAnswerPageLength + 1), "Soru", "Cevap"))
        assertNotNull(store.addCustom("Matematik", "", "", "q".repeat(kMaxBookAnswerQuestionLength + 1), "Cevap"))
        assertNotNull(store.addCustom("Matematik", "", "", "Soru", "a".repeat(kMaxBookAnswerTextLength + 1)))
        assertEquals(0, store.custom.size)

        assertNull(store.addCustom("  Matematik  ", "1. Ünite", "42", "  Soru metni  ", "  Cevap metni  "))
        assertEquals(1, store.custom.size)
        val added = store.custom.first()
        assertTrue(added.custom)
        assertEquals("Matematik", added.book)
        assertEquals("42", added.page)
        assertEquals("Soru metni", added.question)
        assertEquals("Cevap metni", added.answer)
        assertNotNull(added.createdAt)
        assertTrue(store.all.contains(added))
        assertEquals(kGrade10AnswerBank.size + 1, store.all.size)

        assertNull(store.updateCustom(added.id, "Fizik", "2. Ünite", "58", "Güncel soru", "Güncel cevap"))
        assertEquals("Güncel cevap", store.findById(added.id)?.answer)
        assertNotNull(store.updateCustom("olmayan-id", "Fizik", "", "", "S", "C"))

        // Diskten yeniden yükleme kalıcılığı doğrular.
        store.resetForTests()
        store.load()
        assertEquals(1, store.custom.size)
        assertEquals("Güncel cevap", store.custom.first().answer)
        assertEquals("Fizik", store.custom.first().book)

        // Hazır bankadaki cevaplar silinemez.
        val builtInId = kGrade10AnswerBank.first().id
        store.deleteCustom(builtInId)
        assertNotNull(store.findById(builtInId))

        val id = store.custom.first().id
        store.deleteCustom(id)
        assertEquals(0, store.custom.size)
        assertNull(store.findById(id))

        store.resetForTests()
        store.load()
        assertEquals(0, store.custom.size)
        assertEquals(kGrade10AnswerBank.size, store.all.size)
        store.resetForTests()
    }

    @Test
    fun customAnswersExportAndBulkImportRoundTrip() {
        val dir1 = Files.createTempDirectory("ots-bookexport1").toFile()
        AppPaths.setRoot(dir1.absolutePath)
        val store = BookAnswerStore.instance
        store.resetForTests()
        store.load()
        assertNull(store.addCustom("Matematik", "1. Ünite", "12", "Soru 1?", "Cevap 1"))
        assertNull(store.addCustom("Fizik", "2. Ünite", "30", "Soru 2?", "Cevap 2"))
        val exported = store.exportCustomJson()
        assertTrue(exported.contains("Soru 1?"))
        assertTrue(exported.contains("Cevap 2"))

        val dir2 = Files.createTempDirectory("ots-bookexport2").toFile()
        AppPaths.setRoot(dir2.absolutePath)
        store.resetForTests()
        store.load()
        assertEquals(0, store.custom.size)

        val result = store.importCustomJson(exported)
        assertNull(result.error)
        assertEquals(2, result.added)
        assertEquals(0, result.skipped)
        assertEquals(setOf("Soru 1?", "Soru 2?"), store.custom.map { it.question }.toSet())
        assertTrue(store.custom.all { it.custom })

        val again = store.importCustomJson(exported)
        assertNull(again.error)
        assertEquals(0, again.added)
        assertEquals(2, again.skipped)

        val rootArray =
            """[{"book":"Kimya","page":"8","question":"Asit nedir?","answer":"H+ veren madde"},{"book":"","question":"","answer":""}]"""
        val arrResult = store.importCustomJson(rootArray)
        assertNull(arrResult.error)
        assertEquals(1, arrResult.added)
        assertEquals(1, arrResult.skipped)

        assertNotNull(store.importCustomJson("bu json değil").error)
        assertNotNull(store.importCustomJson("{\"foo\":1}").error)

        store.resetForTests()
        store.load()
        assertEquals(3, store.custom.size)
        store.resetForTests()
    }

    @Test
    fun homeworkSerializationAndAccountSyncCarryBookAnswers() {
        val hw = Homework(
            id = "hw-book",
            title = "Matematik ödevi",
            subject = "Matematik",
            dueDate = LocalDate.of(2026, 12, 31),
            note = "Kitaptan çözülecek",
            questions = listOf(QuestionItem("q1", "Ek soru", "Ek cevap")),
            bookAnswers = listOf(sampleAnswer),
        )
        val fromJson = Homework.fromJson(hw.toJson())
        assertEquals(1, fromJson.bookAnswers.size)
        assertEquals(sampleAnswer, fromJson.bookAnswers.first())

        val syncJson = hw.toSyncJson()
        assertEquals(1, (syncJson["bookAnswers"] as JsonArray).size)
        val fromSync = Homework.fromJson(syncJson)
        assertEquals(sampleAnswer, fromSync.bookAnswers.first())

        val oldJson = Homework.fromJson(
            buildJsonObject {
                put("id", "old")
                put("title", "Eski kayıt")
                put("dueDate", "2026-12-20")
            },
        )
        assertTrue(oldJson.bookAnswers.isEmpty())

        val remote = Homework(
            id = "hw-book",
            title = "Matematik ödevi (güncel)",
            subject = "Matematik",
            dueDate = LocalDate.of(2027, 1, 2),
            bookAnswers = listOf(sampleAnswer, sampleAnswer.copy(id = "ikinci", answer = "İkinci cevap")),
            updatedAt = Instant.parse("2026-12-29T12:00:00Z"),
        )
        val local = Homework(
            id = "hw-book",
            title = "Matematik ödevi",
            subject = "Matematik",
            dueDate = LocalDate.of(2026, 12, 31),
            bookAnswers = emptyList(),
            isDone = true,
            updatedAt = Instant.parse("2026-12-29T10:00:00Z"),
        )
        local.applySyncJson(remote.toSyncJson())
        assertEquals(2, local.bookAnswers.size)
        assertEquals("İkinci cevap", local.bookAnswers.last().answer)
        assertTrue(local.isDone, "Yerel tamamlanma durumu korunmalı")

        local.applyAccountJson(remote.toJson())
        assertEquals("Matematik ödevi (güncel)", local.title)
        assertEquals(2, local.bookAnswers.size)
        assertEquals("İkinci cevap", local.bookAnswers.last().answer)
    }

    @Test
    fun groupSyncMergeKeepsBookAnswersOnNewerVersion() {
        val older = Homework(
            id = "g1",
            title = "Grup ödevi",
            subject = "Fizik",
            dueDate = LocalDate.of(2026, 12, 30),
            groupCode = "ABC123",
            addedBy = "Ali",
            bookAnswers = emptyList(),
            updatedAt = Instant.parse("2026-12-29T09:00:00Z"),
        )
        val newer = Homework(
            id = "g1",
            title = "Grup ödevi",
            subject = "Fizik",
            dueDate = LocalDate.of(2026, 12, 30),
            groupCode = "ABC123",
            addedBy = "Ali",
            bookAnswers = listOf(sampleAnswer),
            updatedAt = Instant.parse("2026-12-29T10:00:00Z"),
        )

        val remoteNewer = mergeGroupItems(
            localItems = listOf(older.toSyncJson()),
            remoteItems = listOf(newer.toSyncJson()),
            localTombstones = emptyMap(),
        )
        assertTrue(remoteNewer.toUpdate.isNotEmpty())
        assertFalse(remoteNewer.pushNeeded)
        val mergedJson = remoteNewer.toUpdate.single()
        val merged = Homework.fromJson(mergedJson)
        assertEquals(1, merged.bookAnswers.size)
        assertEquals(sampleAnswer.answer, merged.bookAnswers.first().answer)
        assertTrue((mergedJson["bookAnswers"] as JsonArray).isNotEmpty())

        val localNewer = mergeGroupItems(
            localItems = listOf(newer.toSyncJson()),
            remoteItems = listOf(older.toSyncJson()),
            localTombstones = emptyMap(),
        )
        assertTrue(localNewer.toUpdate.isEmpty())
        assertTrue(localNewer.pushNeeded)
        val pushedAnswers = localNewer.toPush.single()["bookAnswers"] as JsonArray
        assertEquals(1, pushedAnswers.size)
    }

    @Test
    fun shareIcsWeeklyAndIndividualPrintIncludeAttachedAnswers() {
        val hw = Homework(
            id = "print-hw",
            title = "Ödev <script> & \"test\"",
            subject = "Matematik",
            dueDate = LocalDate.of(2026, 12, 31),
            note = "Not <b>kalın</b>",
            questions = listOf(QuestionItem("q1", "Ek soru <1>", "Ek cevap & 2")),
            bookAnswers = listOf(sampleAnswer),
        )

        val share = buildHomeworkShareText(hw)
        assertTrue(share.contains("Kitap Cevapları:"))
        assertTrue(share.contains(sampleAnswer.book))
        assertTrue(share.contains(sampleAnswer.unit))
        assertTrue(share.contains(sampleAnswer.page))
        assertTrue(share.contains(sampleAnswer.question))
        assertTrue(share.contains(sampleAnswer.answer))
        assertTrue(share.contains("Ek soru <1>"))

        val ics = buildHomeworkIcs(hw, Instant.parse("2026-12-29T08:00:00Z"))
        assertTrue(ics.contains("Kitap Cevaplar"))
        assertTrue(ics.contains("Matematik"))
        assertTrue(ics.contains("Cevap"))

        val weekly = buildWeeklyPrintableHtml(listOf(hw), LocalDate.of(2026, 12, 29))
        assertTrue(weekly.contains("Kitap Cevapları"))
        assertTrue(weekly.contains("Matematik • 1. Ünite: Sayma ve Olasılık • s. 12-15"))
        assertTrue(weekly.contains("C(5,2) = 10"))
        assertTrue(weekly.contains("Ek soru &lt;1&gt;"))
        assertTrue(weekly.contains("Ek cevap &amp; 2"))
        assertFalse(weekly.contains("<script>"))

        val print = buildHomeworkPrintableHtml(
            hw,
            photoDataUri = "data:image/jpeg;base64,QUJD",
            printedOn = LocalDate.of(2026, 12, 29),
        )
        assertTrue(print.contains("<!DOCTYPE html>"))
        assertTrue(print.contains("window.print()"))
        assertTrue(print.contains("@media print"))
        assertTrue(print.contains("Ödev &lt;script&gt; &amp; &quot;test&quot;"))
        assertFalse(print.contains("<script>"))
        assertTrue(print.contains("Not &lt;b&gt;kalın&lt;/b&gt;"))
        assertTrue(print.contains("Kitap Cevapları"))
        assertTrue(print.contains("Matematik • 1. Ünite: Sayma ve Olasılık • s. 12-15"))
        assertTrue(print.contains("C(5,2) = 10"))
        assertTrue(print.contains("Ek soru &lt;1&gt;"))
        assertTrue(print.contains("Ek cevap &amp; 2"))
        assertTrue(print.contains("data:image/jpeg;base64,QUJD"))
        assertFalse(print.contains("javascript:"))
    }

    @Test
    fun individualPrintRejectsUnsafePhotoUriAndHandlesMissingPhoto() {
        val hw = Homework(
            id = "no-photo",
            title = "Fotoğrafsız ödev",
            subject = "Tarih",
            dueDate = LocalDate.of(2026, 12, 31),
            bookAnswers = listOf(sampleAnswer),
        )
        val withoutPhoto = buildHomeworkPrintableHtml(hw, null)
        assertFalse(withoutPhoto.contains("<img"))
        assertTrue(withoutPhoto.contains("Kitap Cevapları"))

        val unsafe = buildHomeworkPrintableHtml(hw, "javascript:alert(1)")
        assertFalse(unsafe.contains("javascript:"))
        assertFalse(unsafe.contains("<img"))

        val nonImage = buildHomeworkPrintableHtml(hw, "data:text/html;base64,PHNjcmlwdD4=")
        assertFalse(nonImage.contains("<img"))
        assertFalse(nonImage.contains("PHNjcmlwdD4="))
    }
}
