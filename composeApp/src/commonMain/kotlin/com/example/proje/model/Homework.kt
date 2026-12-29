package com.example.proje.model

import com.example.proje.util.*

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.proje.util.arrayOrNull
import com.example.proje.util.boolOrNull
import com.example.proje.util.dateKey
import com.example.proje.util.daysFromToday
import com.example.proje.util.intOrNull
import com.example.proje.util.isoMillis
import com.example.proje.util.parseDateKey
import com.example.proje.util.parseInstantOrNull
import com.example.proje.util.stringOrNull
import com.example.proje.util.today
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.example.proje.platform.OtsFile
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.random.Random

/** Benzersiz kimlik üretir (zaman + rastgele sayı). */
fun newId(): String {
    val time = (Clock.System.now().toEpochMilliseconds() * 1000).toString(36)
    val rnd = Random.nextInt(1 shl 30).toString(36)
    return "$time$rnd"
}

/** Ödeve bağlı tek bir soru ve cevabı. */
data class QuestionItem(
    val id: String,
    val question: String,
    val answer: String,
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("question", question)
        put("answer", answer)
    }

    companion object {
        fun fromJson(json: JsonObject): QuestionItem = QuestionItem(
            id = json.stringOrNull("id") ?: newId(),
            question = json.stringOrNull("question") ?: "",
            answer = json.stringOrNull("answer") ?: "",
        )
    }
}

/** Ödevin öncelik seviyesi. */
enum class Priority(val label: String, val key: String) {
    LOW("Düşük", "low"),
    MEDIUM("Orta", "medium"),
    HIGH("Yüksek", "high");

    companion object {
        fun fromKey(value: String?): Priority =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

/** Ödeve bağlı kontrol listesi maddesi. */
data class Subtask(
    val id: String,
    val text: String,
    val done: Boolean = false,
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("text", text)
        put("done", done)
    }

    companion object {
        fun fromJson(json: JsonObject): Subtask = Subtask(
            id = json.stringOrNull("id") ?: newId(),
            text = json.stringOrNull("text") ?: "",
            done = json.boolOrNull("done") ?: false,
        )
    }
}

/** Eşleşme ödevine eklenen yorum. */
data class HomeworkComment(
    val id: String,
    val author: String,
    val text: String,
    val createdAt: Instant = Clock.System.now(),
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("author", author)
        put("text", text)
        put("createdAt", isoMillis(createdAt))
    }

    companion object {
        fun fromJson(json: JsonObject): HomeworkComment = HomeworkComment(
            id = json.stringOrNull("id") ?: newId(),
            author = json.stringOrNull("author") ?: "",
            text = json.stringOrNull("text") ?: "",
            createdAt = parseInstantOrNull(json.stringOrNull("createdAt")) ?: Clock.System.now(),
        )
    }
}

/** Teslim tarihinden [daysBefore] gün önce, [hour]:[minute] saatinde gönderilecek hatırlatıcı. */
data class Reminder(
    val daysBefore: Int,
    val hour: Int,
    val minute: Int,
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("daysBefore", daysBefore)
        put("hour", hour)
        put("minute", minute)
    }

    /** Örn: "09:00" */
    val timeText: String
        get() = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    /** Örn: "Teslim günü", "1 gün önce", "1 hafta önce" */
    val label: String
        get() = when {
            daysBefore <= 0 -> "Teslim günü"
            daysBefore == 1 -> "1 gün önce"
            daysBefore == 7 -> "1 hafta önce"
            else -> "$daysBefore gün önce"
        }

    /** Örn: "1 gün önce, 19:00" */
    val fullLabel: String get() = "$label, $timeText"

    companion object {
        fun fromJson(json: JsonObject): Reminder = Reminder(
            daysBefore = json.intOrNull("daysBefore") ?: 0,
            hour = json.intOrNull("hour") ?: 9,
            minute = json.intOrNull("minute") ?: 0,
        )
    }
}

/** Yeni ödevlere otomatik eklenen varsayılan hatırlatıcılar. */
fun defaultReminders(): List<Reminder> = listOf(
    Reminder(daysBefore = 1, hour = 19, minute = 0),
    Reminder(daysBefore = 0, hour = 9, minute = 0),
)

/** Ödevin teslim durumu. */
enum class HomeworkStatus { OVERDUE, TODAY, UPCOMING, DONE }

/** Tek bir ödev kaydı. Değişebilen alanlar Compose durumu olarak tutulur ki arayüz anında güncellensin. */
@androidx.compose.runtime.Stable
class Homework(
    val id: String,
    title: String,
    subject: String,
    dueDate: LocalDate,
    note: String = "",
    photoName: String? = null,
    questions: List<QuestionItem>? = null,
    bookAnswers: List<BookAnswer>? = null,
    reminders: List<Reminder>? = null,
    isDone: Boolean = false,
    groupCode: String? = null,
    addedBy: String = "",
    createdAt: Instant? = null,
    updatedAt: Instant? = null,
    priority: Priority = Priority.MEDIUM,
    subtasks: List<Subtask>? = null,
    completedAt: Instant? = null,
    claimedBy: String = "",
    completedBy: List<String> = emptyList(),
    comments: List<HomeworkComment> = emptyList(),
) {
    var title: String by androidx.compose.runtime.mutableStateOf(title)
    var subject: String by androidx.compose.runtime.mutableStateOf(subject)
    var dueDate: LocalDate by androidx.compose.runtime.mutableStateOf(dueDate)
    var note: String by androidx.compose.runtime.mutableStateOf(note)
    var photoName: String? by androidx.compose.runtime.mutableStateOf(photoName)
    var questions: List<QuestionItem> by androidx.compose.runtime.mutableStateOf(questions ?: emptyList())
    var bookAnswers: List<BookAnswer> by androidx.compose.runtime.mutableStateOf(bookAnswers ?: emptyList())
    var reminders: List<Reminder> by androidx.compose.runtime.mutableStateOf(reminders ?: defaultReminders())
    var isDone: Boolean by androidx.compose.runtime.mutableStateOf(isDone)
    var groupCode: String? by androidx.compose.runtime.mutableStateOf(groupCode)
    var addedBy: String by androidx.compose.runtime.mutableStateOf(addedBy)
    var priority: Priority by androidx.compose.runtime.mutableStateOf(priority)
    var subtasks: List<Subtask> by androidx.compose.runtime.mutableStateOf(subtasks ?: emptyList())
    var completedAt: Instant? by androidx.compose.runtime.mutableStateOf(completedAt)
    var claimedBy: String by androidx.compose.runtime.mutableStateOf(claimedBy)
    var completedBy: List<String> by androidx.compose.runtime.mutableStateOf(completedBy)
    var comments: List<HomeworkComment> by androidx.compose.runtime.mutableStateOf(comments)
    val createdAt: Instant = createdAt ?: Clock.System.now()
    var updatedAt: Instant by androidx.compose.runtime.mutableStateOf(updatedAt ?: this.createdAt)

    /** Tamamlanan alt görev sayısı. */
    val doneSubtaskCount: Int get() = subtasks.count { it.done }

    /** Alt görev ilerlemesi (0..1); alt görev yoksa 0. */
    val subtaskProgress: Float
        get() = if (subtasks.isEmpty()) 0f else doneSubtaskCount.toFloat() / subtasks.size

    val isGroupHomework: Boolean get() = !groupCode.isNullOrEmpty()

    val status: HomeworkStatus
        get() {
            if (isDone) return HomeworkStatus.DONE
            val diff = daysFromToday(dueDate)
            if (diff < 0) return HomeworkStatus.OVERDUE
            if (diff == 0) return HomeworkStatus.TODAY
            return HomeworkStatus.UPCOMING
        }

    fun toJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("title", title)
        put("subject", subject)
        put("dueDate", dateKey(dueDate))
        put("note", note)
        put("photoName", photoName?.let(::JsonPrimitive) ?: JsonNull)
        put("questions", buildJsonArray { questions.forEach { add(it.toJson()) } })
        put("bookAnswers", buildJsonArray { bookAnswers.forEach { add(it.toJson()) } })
        put("reminders", buildJsonArray { reminders.forEach { add(it.toJson()) } })
        put("isDone", isDone)
        put("groupCode", groupCode?.let(::JsonPrimitive) ?: JsonNull)
        put("addedBy", addedBy)
        put("priority", priority.key)
        put("subtasks", buildJsonArray { subtasks.forEach { add(it.toJson()) } })
        put("completedAt", completedAt?.let { JsonPrimitive(isoMillis(it)) } ?: JsonNull)
        put("claimedBy", claimedBy)
        put("completedBy", buildJsonArray { completedBy.forEach { add(JsonPrimitive(it)) } })
        put("comments", buildJsonArray { comments.forEach { add(it.toJson()) } })
        put("updatedAt", isoMillis(updatedAt))
        put("createdAt", isoMillis(createdAt))
    }

    /**
     * Eşleşme grubuna gönderilen biçim. Tamamlanma durumu (`isDone`) kişiye özel
     * kalır; fotoğraf adı (`photoName`) paylaşılır ve grup fotoğraf deposu üzerinden
     * diğer üyelere indirilir.
     */
    fun toSyncJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("title", title)
        put("subject", subject)
        put("dueDate", dateKey(dueDate))
        put("note", note)
        put("photoName", photoName?.let(::JsonPrimitive) ?: JsonNull)
        put("questions", buildJsonArray { questions.forEach { add(it.toJson()) } })
        put("bookAnswers", buildJsonArray { bookAnswers.forEach { add(it.toJson()) } })
        put("reminders", buildJsonArray { reminders.forEach { add(it.toJson()) } })
        put("priority", priority.key)
        put("subtasks", buildJsonArray { subtasks.forEach { add(it.toJson()) } })
        put("claimedBy", claimedBy)
        put("completedBy", buildJsonArray { completedBy.forEach { add(JsonPrimitive(it)) } })
        put("comments", buildJsonArray { comments.forEach { add(it.toJson()) } })
        put("addedBy", addedBy)
        put("updatedAt", isoMillis(updatedAt))
    }

    /** Hesap yedeklemesinden gelen daha yeni kişisel ödev içeriğini uygular (tamamlanma dahil). */
    fun applyAccountJson(json: JsonObject) {
        val remote = fromJson(json)
        title = remote.title
        subject = remote.subject
        dueDate = remote.dueDate
        note = remote.note
        questions = remote.questions
        bookAnswers = remote.bookAnswers
        reminders = remote.reminders
        addedBy = remote.addedBy
        priority = remote.priority
        subtasks = remote.subtasks
        completedAt = remote.completedAt
        claimedBy = remote.claimedBy
        completedBy = remote.completedBy
        comments = remote.comments
        updatedAt = remote.updatedAt
        isDone = remote.isDone
        // Fotoğraf adı uzak sürümde varsa (ya da null ile kaldırıldıysa) onu benimse;
        // dosya bu cihazda yoksa eşitleme sırasında indirilir.
        if (json.containsKey("photoName")) {
            val old = photoName
            photoName = remote.photoName
            if (old != null && old != remote.photoName) {
                try {
                    com.example.proje.platform.OtsFile(com.example.proje.platform.AppPaths.photosDir, old).delete()
                } catch (_: Exception) {
                }
            }
        }
    }

    /** Sunucudan gelen daha yeni bir sürümü bu ödeve uygular. Yerel `isDone` ve grup bilgisi korunur. */
    fun applySyncJson(json: JsonObject) {
        val remote = fromJson(json)
        title = remote.title
        subject = remote.subject
        dueDate = remote.dueDate
        note = remote.note
        if (json.containsKey("photoName")) {
            val old = photoName
            photoName = remote.photoName
            if (old != null && old != remote.photoName) {
                try {
                    com.example.proje.platform.OtsFile(com.example.proje.platform.AppPaths.photosDir, old).delete()
                } catch (_: Exception) {
                }
            }
        }
        questions = remote.questions
        bookAnswers = remote.bookAnswers
        reminders = remote.reminders
        addedBy = remote.addedBy
        priority = remote.priority
        subtasks = remote.subtasks
        claimedBy = remote.claimedBy
        completedBy = remote.completedBy
        comments = remote.comments
        updatedAt = remote.updatedAt
    }

    companion object {
        fun fromJson(json: JsonObject): Homework = Homework(
            id = json.stringOrNull("id") ?: newId(),
            title = json.stringOrNull("title") ?: "",
            subject = json.stringOrNull("subject") ?: "Genel",
            dueDate = parseDateKey(json.stringOrNull("dueDate") ?: dateKey(LocalDate.now())),
            note = json.stringOrNull("note") ?: "",
            photoName = json.stringOrNull("photoName"),
            questions = json.arrayOrNull("questions")
                ?.mapNotNull { it as? JsonObject }
                ?.map { QuestionItem.fromJson(it) }
                ?: emptyList(),
            bookAnswers = json.arrayOrNull("bookAnswers")
                ?.mapNotNull { it as? JsonObject }
                ?.map { BookAnswer.fromJson(it) }
                ?: emptyList(),
            reminders = if (json["reminders"] is JsonArray) {
                (json["reminders"] as JsonArray)
                    .mapNotNull { it as? JsonObject }
                    .map { Reminder.fromJson(it) }
            } else {
                defaultReminders()
            },
            isDone = json.boolOrNull("isDone") ?: false,
            groupCode = json.stringOrNull("groupCode"),
            addedBy = json.stringOrNull("addedBy") ?: "",
            createdAt = parseInstantOrNull(json.stringOrNull("createdAt")),
            updatedAt = parseInstantOrNull(json.stringOrNull("updatedAt")),
            priority = Priority.fromKey(json.stringOrNull("priority")),
            subtasks = json.arrayOrNull("subtasks")
                ?.mapNotNull { it as? JsonObject }
                ?.map { Subtask.fromJson(it) }
                ?: emptyList(),
            completedAt = parseInstantOrNull(json.stringOrNull("completedAt")),
            claimedBy = json.stringOrNull("claimedBy") ?: "",
            completedBy = json.arrayOrNull("completedBy")
                ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
                ?: emptyList(),
            comments = json.arrayOrNull("comments")
                ?.mapNotNull { it as? JsonObject }
                ?.map { HomeworkComment.fromJson(it) }
                ?: emptyList(),
        )
    }
}
