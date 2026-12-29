package com.example.proje.util

import kotlinx.datetime.Clock

import com.example.proje.model.Homework
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private fun icsDate(day: LocalDate): String =
    "${day.year.toString().padStart(4, '0')}${day.monthNumber.toString().padStart(2, '0')}${day.dayOfMonth.toString().padStart(2, '0')}"

private fun icsStamp(instant: Instant): String {
    val dt = instant.toLocalDateTime(TimeZone.UTC)
    return buildString {
        append(dt.year.toString().padStart(4, '0'))
        append(dt.monthNumber.toString().padStart(2, '0'))
        append(dt.dayOfMonth.toString().padStart(2, '0'))
        append('T')
        append(dt.hour.toString().padStart(2, '0'))
        append(dt.minute.toString().padStart(2, '0'))
        append(dt.second.toString().padStart(2, '0'))
        append('Z')
    }
}

/** ICS metin alanlarını güvenli hale getirir (satır sonu, virgül, noktalı virgül, ters eğik çizgi). */
private fun icsEscape(value: String): String = value
    .replace("\\", "\\\\")
    .replace("\r\n", "\\n")
    .replace("\n", "\\n")
    .replace("\r", "\\n")
    .replace(",", "\\,")
    .replace(";", "\\;")

/** ICS satırlarını 75 baytlık sınırlara göre katlar (basit katlama). */
private fun foldIcsLine(line: String): String {
    if (line.length <= 73) return line
    val parts = ArrayList<String>()
    var index = 0
    while (index < line.length) {
        val chunkSize = if (index == 0) 73 else 72
        val end = minOf(index + chunkSize, line.length)
        parts.add(line.substring(index, end))
        index = end
    }
    return parts.joinToString("\r\n ")
}

/** Takvim açıklamasına ödev notu, alt görevler, sorular ve kitap cevaplarını ekler. */
private fun homeworkIcsDescription(hw: Homework): String = buildString {
    append("Ders: ${hw.subject.ifBlank { "Genel" }}")
    if (hw.note.isNotBlank()) append("\nNot: ${hw.note}")
    if (hw.subtasks.isNotEmpty()) {
        append("\nAlt görevler:")
        for (s in hw.subtasks) append("\n${if (s.done) "[x]" else "[ ]"} ${s.text}")
    }
    if (hw.questions.isNotEmpty()) {
        append("\nSorular ve Cevaplar:")
        hw.questions.forEachIndexed { i, q ->
            append("\n${i + 1}. ${q.question} -> ${q.answer.ifBlank { "Cevap girilmedi." }}")
        }
    }
    if (hw.bookAnswers.isNotEmpty()) {
        append("\nKitap Cevapları:")
        for (b in hw.bookAnswers) {
            append("\n[${b.book} • ${b.unitLabel} • ${b.pageLabel}] ${b.question} -> ${b.answer}")
        }
    }
}

/** Tek bir ödev için takvim etkinliği üretir. */
fun buildHomeworkIcs(hw: Homework, now: Instant = Clock.System.now()): String {
    val lines = ArrayList<String>()
    lines.add("BEGIN:VCALENDAR")
    lines.add("VERSION:2.0")
    lines.add("PRODID:-//OTS Odev Takip Sistemi//TR")
    lines.add("CALSCALE:GREGORIAN")
    lines.add("BEGIN:VEVENT")
    lines.add("UID:${hw.id}@ots")
    lines.add("DTSTAMP:${icsStamp(now)}")
    lines.add("DTSTART;VALUE=DATE:${icsDate(hw.dueDate)}")
    lines.add("DTEND;VALUE=DATE:${icsDate(hw.dueDate.plusDays(1))}")
    lines.add("SUMMARY:${icsEscape(hw.title.ifBlank { "Ödev" })}")
    lines.add("DESCRIPTION:${icsEscape(homeworkIcsDescription(hw))}")
    lines.add("BEGIN:VALARM")
    lines.add("ACTION:DISPLAY")
    lines.add("DESCRIPTION:${icsEscape(hw.title)}")
    lines.add("TRIGGER:-PT2H")
    lines.add("END:VALARM")
    lines.add("END:VEVENT")
    lines.add("END:VCALENDAR")
    return lines.joinToString("\r\n") { foldIcsLine(it) } + "\r\n"
}

/** Birden fazla ödevi tek bir takvim dosyasında birleştirir. */
fun buildCalendarIcs(homeworks: List<Homework>, now: Instant = Clock.System.now()): String {
    val lines = ArrayList<String>()
    lines.add("BEGIN:VCALENDAR")
    lines.add("VERSION:2.0")
    lines.add("PRODID:-//OTS Odev Takip Sistemi//TR")
    lines.add("CALSCALE:GREGORIAN")
    lines.add("X-WR-CALNAME:ÖTS Ödevler")
    for (hw in homeworks) {
        lines.add("BEGIN:VEVENT")
        lines.add("UID:${hw.id}@ots")
        lines.add("DTSTAMP:${icsStamp(now)}")
        lines.add("DTSTART;VALUE=DATE:${icsDate(hw.dueDate)}")
        lines.add("DTEND;VALUE=DATE:${icsDate(hw.dueDate.plusDays(1))}")
        lines.add("SUMMARY:${icsEscape(hw.title.ifBlank { "Ödev" })}")
        lines.add("DESCRIPTION:${icsEscape(homeworkIcsDescription(hw))}")
        lines.add("BEGIN:VALARM")
        lines.add("ACTION:DISPLAY")
        lines.add("DESCRIPTION:${icsEscape(hw.title)}")
        lines.add("TRIGGER:-PT2H")
        lines.add("END:VALARM")
        lines.add("END:VEVENT")
    }
    lines.add("END:VCALENDAR")
    return lines.joinToString("\r\n") { foldIcsLine(it) } + "\r\n"
}

/** Tek bir ödevi paylaşmak için okunaklı metin üretir (sorular ve kitap cevapları dahil). */
fun buildHomeworkShareText(hw: Homework): String = buildString {
    appendLine("📚 ${hw.title}")
    appendLine("Ders: ${hw.subject.ifBlank { "Genel" }}")
    appendLine("Teslim: ${formatLongDate(hw.dueDate)} (${relativeDueLabel(hw.dueDate, hw.isDone)})")
    if (hw.priority.key != "medium") appendLine("Öncelik: ${hw.priority.label}")
    if (hw.subtasks.isNotEmpty()) {
        appendLine("Alt görevler:")
        for (s in hw.subtasks) appendLine("  ${if (s.done) "☑" else "☐"} ${s.text}")
    }
    if (hw.questions.isNotEmpty()) {
        appendLine("Sorular ve Cevaplar:")
        hw.questions.forEachIndexed { i, item ->
            appendLine("  ${i + 1}. ${item.question}")
            appendLine("     Cevap: ${item.answer.ifBlank { "Cevap girilmedi." }}")
        }
    }
    if (hw.bookAnswers.isNotEmpty()) {
        appendLine("Kitap Cevapları:")
        for (b in hw.bookAnswers) {
            appendLine("  📖 ${b.book} • ${b.unitLabel} • ${b.pageLabel}")
            appendLine("     Soru: ${b.question}")
            appendLine("     Cevap: ${b.answer}")
        }
    }
    if (hw.note.isNotBlank()) appendLine("Not: ${hw.note.trim()}")
    append("— ÖTS (Ödev Takip Sistemi)")
}

/** HTML özel karakterlerini kaçırır. */
private fun htmlEscape(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")

private fun htmlMultiline(value: String): String = htmlEscape(value)
    .replace("\r\n", "\n")
    .replace("\n", "<br>")

private fun printableAnswerBlocks(hw: Homework): String = buildString {
    if (hw.questions.isEmpty() && hw.bookAnswers.isEmpty()) return@buildString
    appendLine("<div class=\"answers\">")
    if (hw.questions.isNotEmpty()) {
        appendLine("<div class=\"answers-title\">Sorular ve Cevaplar</div>")
        hw.questions.forEachIndexed { index, item ->
            appendLine("<div class=\"qa\">")
            appendLine("<div class=\"q\"><b>${index + 1}.</b> ${htmlMultiline(item.question)}</div>")
            appendLine("<div class=\"a\"><b>Cevap:</b> ${htmlMultiline(item.answer.ifBlank { "Cevap girilmedi." })}</div>")
            appendLine("</div>")
        }
    }
    if (hw.bookAnswers.isNotEmpty()) {
        appendLine("<div class=\"answers-title\">Kitap Cevapları</div>")
        for (b in hw.bookAnswers) {
            appendLine("<div class=\"qa\">")
            appendLine("<div class=\"qa-meta\">${htmlEscape(b.book)} • ${htmlEscape(b.unitLabel)} • ${htmlEscape(b.pageLabel)}</div>")
            appendLine("<div class=\"q\"><b>Soru:</b> ${htmlMultiline(b.question)}</div>")
            appendLine("<div class=\"a\"><b>Cevap:</b> ${htmlMultiline(b.answer)}</div>")
            appendLine("</div>")
        }
    }
    appendLine("</div>")
}

/**
 * Yazdırılabilir / PDF olarak kaydedilebilir haftalık ödev listesi (HTML).
 * Tarayıcıda açılıp "Yazdır → PDF olarak kaydet" ile kullanılabilir.
 */
fun buildWeeklyPrintableHtml(homeworks: List<Homework>, baseDate: LocalDate): String {
    val pending = homeworks.filter { !it.isDone }.sortedWith(
        compareBy<Homework> { it.dueDate }.thenByDescending { it.priority.ordinal },
    )
    val endDate = baseDate.plusDays(7)
    return buildString {
        appendLine("<!DOCTYPE html>")
        appendLine("<html lang=\"tr\"><head><meta charset=\"utf-8\">")
        appendLine("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
        appendLine("<title>ÖTS – Haftalık Ödev Listesi</title>")
        appendLine("<style>")
        appendLine("body{font-family:system-ui,-apple-system,'Segoe UI',Arial,sans-serif;margin:24px;color:#1b1b21;}")
        appendLine("h1{font-size:22px;margin:0 0 4px;color:#5A5892;}")
        appendLine(".meta{color:#666;font-size:13px;margin-bottom:18px;}")
        appendLine(".day{margin:18px 0 8px;font-size:15px;font-weight:700;border-bottom:2px solid #E2DFFF;padding-bottom:4px;}")
        appendLine(".item{display:flex;gap:10px;align-items:flex-start;padding:8px 0;border-bottom:1px solid #eee;}")
        appendLine(".box{width:16px;height:16px;border:2px solid #5A5892;border-radius:4px;flex:none;margin-top:2px;}")
        appendLine(".title{font-weight:600;font-size:14px;}")
        appendLine(".detail{color:#555;font-size:12px;margin-top:2px;}")
        appendLine(".badge{display:inline-block;padding:1px 7px;border-radius:999px;font-size:11px;font-weight:700;background:#FFE0D1;color:#B4460B;margin-left:6px;}")
        appendLine(".empty{color:#666;font-size:14px;}")
        appendLine(".answers{margin-top:5px;padding:6px 8px;background:#FAFAFF;border-left:3px solid #E2DFFF;border-radius:4px;}")
        appendLine(".answers-title{font-size:11px;font-weight:700;color:#5A5892;margin-top:4px;}")
        appendLine(".qa{font-size:11.5px;margin-top:4px;break-inside:avoid;}")
        appendLine(".qa-meta{font-weight:700;color:#5A5892;}")
        appendLine(".q{font-weight:600;}")
        appendLine(".a{color:#333;margin-top:1px;}")
        appendLine("@media print{body{margin:12mm;} .item{break-inside:avoid;}}")
        appendLine("</style></head><body>")
        appendLine("<h1>ÖTS – Haftalık Ödev Listesi</h1>")
        appendLine(
            "<div class=\"meta\">${htmlEscape(formatLongDate(baseDate))} – ${htmlEscape(formatLongDate(endDate))} " +
                "• Bekleyen ödev: ${pending.size}</div>",
        )
        if (pending.isEmpty()) {
            appendLine("<p class=\"empty\">Bekleyen ödev yok. 🎉</p>")
        } else {
            val grouped = pending.groupBy { it.dueDate }.toList().sortedBy { it.first }
            for ((day, list) in grouped) {
                appendLine("<div class=\"day\">${htmlEscape(formatLongDate(day))}</div>")
                for (hw in list) {
                    appendLine("<div class=\"item\"><div class=\"box\"></div><div>")
                    val badge = if (hw.priority == com.example.proje.model.Priority.HIGH) {
                        "<span class=\"badge\">Öncelikli</span>"
                    } else if (hw.priority == com.example.proje.model.Priority.LOW) {
                        "<span class=\"badge\" style=\"background:#EEE;color:#555\">Düşük</span>"
                    } else {
                        ""
                    }
                    appendLine("<div class=\"title\">${htmlEscape(hw.title)}$badge</div>")
                    val details = buildString {
                        append(hw.subject.ifBlank { "Genel" })
                        if (hw.subtasks.isNotEmpty()) {
                            append(" • Alt görevler: ")
                            append(hw.subtasks.joinToString(", ") { "${if (it.done) "☑" else "☐"} ${it.text}" })
                        }
                        if (hw.note.isNotBlank()) append(" • Not: ${hw.note.trim()}")
                    }
                    appendLine("<div class=\"detail\">${htmlEscape(details)}</div>")
                    append(printableAnswerBlocks(hw))
                    appendLine("</div></div>")
                }
            }
        }
        appendLine("<p class=\"meta\" style=\"margin-top:24px\">ÖTS – Ödev Takip Sistemi</p>")
        appendLine("</body></html>")
    }
}

/**
 * Tek bir ödevin soruları, seçilen kitap cevapları, notları ve fotoğrafıyla
 * birlikte yazdırılabilir / PDF olarak kaydedilebilir HTML sayfası.
 *
 * [photoDataUri] `data:image/...;base64,...` biçiminde olmalıdır; boş ya da
 * farklı bir şemaysa fotoğraf bölümü eklenmez.
 */
fun buildHomeworkPrintableHtml(
    hw: Homework,
    photoDataUri: String? = null,
    printedOn: LocalDate? = null,
): String {
    val safePhoto = photoDataUri?.takeIf { it.startsWith("data:image/") }
    return buildString {
        appendLine("<!DOCTYPE html>")
        appendLine("<html lang=\"tr\"><head><meta charset=\"utf-8\">")
        appendLine("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
        appendLine("<title>ÖTS – ${htmlEscape(hw.title.ifBlank { "Ödev" })}</title>")
        appendLine("<style>")
        appendLine("@page{size:A4;margin:14mm;}")
        appendLine("*{box-sizing:border-box;}")
        appendLine("body{font-family:system-ui,-apple-system,'Segoe UI',Arial,sans-serif;margin:24px;color:#1b1b21;line-height:1.5;}")
        appendLine(".sheet{max-width:800px;margin:0 auto;}")
        appendLine(".toolbar{margin-bottom:14px;}")
        appendLine(".toolbar button{background:#5A5892;color:#fff;border:0;border-radius:10px;padding:10px 16px;font-weight:700;font-size:14px;cursor:pointer;}")
        appendLine("h1{font-size:24px;line-height:1.25;margin:0 0 10px;color:#1b1b21;}")
        appendLine(".pills{display:flex;flex-wrap:wrap;gap:6px;margin:0 0 14px;}")
        appendLine(".pill{font-size:12px;font-weight:700;border-radius:999px;padding:4px 10px;background:#EEEBFF;color:#3B3970;}")
        appendLine(".pill.warn{background:#FFE0D1;color:#B4460B;}")
        appendLine(".pill.ok{background:#DDF5E4;color:#1F6B3B;}")
        appendLine(".card{border:1px solid #E2DFFF;border-radius:12px;padding:12px 14px;margin-top:12px;}")
        appendLine(".label{font-size:11px;font-weight:800;letter-spacing:.5px;color:#5A5892;text-transform:uppercase;margin-bottom:4px;}")
        appendLine(".note{white-space:normal;}")
        appendLine("ul.check{list-style:none;margin:0;padding:0;}")
        appendLine("ul.check li{margin:5px 0;}")
        appendLine("ul.check li.done span{text-decoration:line-through;color:#666;}")
        appendLine("h2{font-size:16px;margin:20px 0 8px;color:#3B3970;}")
        appendLine(".qa{border:1px solid #E2DFFF;border-radius:10px;padding:10px 12px;margin-bottom:8px;break-inside:avoid;}")
        appendLine(".qa-meta{font-size:11px;font-weight:700;color:#5A5892;margin-bottom:4px;}")
        appendLine(".q{font-weight:700;font-size:14px;}")
        appendLine(".a{margin-top:5px;font-size:14px;background:#F7F6FF;border-radius:8px;padding:8px 10px;}")
        appendLine(".a b{color:#3B3970;}")
        appendLine(".photo{margin-top:12px;border:1px solid #E2DFFF;border-radius:12px;padding:8px;text-align:center;break-inside:avoid;}")
        appendLine(".photo img{max-width:100%;max-height:180mm;border-radius:8px;}")
        appendLine(".footer{margin-top:24px;padding-top:8px;border-top:1px solid #E2DFFF;font-size:11px;color:#666;}")
        appendLine("@media print{body{margin:0;}.sheet{max-width:none;}.toolbar{display:none;}.qa,.photo,.card{break-inside:avoid;}}")
        appendLine("</style></head><body><div class=\"sheet\">")
        appendLine("<div class=\"toolbar\"><button onclick=\"window.print()\">Yazdır / PDF olarak kaydet</button></div>")
        appendLine("<h1>${htmlEscape(hw.title.ifBlank { "Ödev" })}</h1>")
        appendLine("<div class=\"pills\">")
        appendLine("<span class=\"pill\">Ders: ${htmlEscape(hw.subject.ifBlank { "Genel" })}</span>")
        appendLine("<span class=\"pill\">Teslim: ${htmlEscape(formatLongDate(hw.dueDate))}</span>")
        if (hw.priority != com.example.proje.model.Priority.MEDIUM) {
            appendLine("<span class=\"pill warn\">Öncelik: ${htmlEscape(hw.priority.label)}</span>")
        }
        if (hw.isDone) {
            appendLine("<span class=\"pill ok\">Tamamlandı</span>")
        } else {
            appendLine("<span class=\"pill\">${htmlEscape(relativeDueLabel(hw.dueDate, false))}</span>")
        }
        if (hw.isGroupHomework) {
            appendLine("<span class=\"pill\">Eşleşme ödevi</span>")
        }
        appendLine("</div>")
        if (hw.subtasks.isNotEmpty()) {
            appendLine("<div class=\"card\"><div class=\"label\">Alt görevler (${hw.doneSubtaskCount}/${hw.subtasks.size})</div>")
            appendLine("<ul class=\"check\">")
            for (s in hw.subtasks) {
                appendLine("<li class=\"${if (s.done) "done" else ""}\">${if (s.done) "☑" else "☐"} <span>${htmlMultiline(s.text)}</span></li>")
            }
            appendLine("</ul></div>")
        }
        if (hw.note.isNotBlank()) {
            appendLine("<div class=\"card\"><div class=\"label\">Notlar</div><div class=\"note\">${htmlMultiline(hw.note.trim())}</div></div>")
        }
        if (safePhoto != null) {
            appendLine("<div class=\"photo\"><img src=\"${htmlEscape(safePhoto)}\" alt=\"Ödev fotoğrafı\"></div>")
        }
        if (hw.questions.isNotEmpty()) {
            appendLine("<h2>Sorular ve Cevaplar</h2>")
            hw.questions.forEachIndexed { index, item ->
                appendLine("<div class=\"qa\">")
                appendLine("<div class=\"q\">${index + 1}. ${htmlMultiline(item.question)}</div>")
                appendLine("<div class=\"a\"><b>Cevap:</b> ${htmlMultiline(item.answer.ifBlank { "Cevap girilmedi." })}</div>")
                appendLine("</div>")
            }
        }
        if (hw.bookAnswers.isNotEmpty()) {
            appendLine("<h2>Kitap Cevapları</h2>")
            for (b in hw.bookAnswers) {
                appendLine("<div class=\"qa\">")
                appendLine("<div class=\"qa-meta\">${htmlEscape(b.book)} • ${htmlEscape(b.unitLabel)} • ${htmlEscape(b.pageLabel)}</div>")
                appendLine("<div class=\"q\">${htmlMultiline(b.question)}</div>")
                appendLine("<div class=\"a\"><b>Cevap:</b> ${htmlMultiline(b.answer)}</div>")
                appendLine("</div>")
            }
        }
        appendLine("<div class=\"footer\">ÖTS – Ödev Takip Sistemi")
        if (printedOn != null) append(" • ${htmlEscape(formatLongDate(printedOn))}")
        appendLine("</div>")
        appendLine("</div></body></html>")
    }
}

/** Önümüzdeki günlerin ödev listesini paylaşılabilir metin olarak üretir. */
fun buildWeeklyListText(homeworks: List<Homework>, baseDate: LocalDate): String {
    val pending = homeworks.filter { !it.isDone }.sortedWith(
        compareBy<Homework> { it.dueDate }.thenByDescending { it.priority.ordinal },
    )
    return buildString {
        appendLine("📅 ÖTS – Ödev Listesi (${formatShortDate(baseDate)})")
        if (pending.isEmpty()) {
            appendLine("Bekleyen ödev yok. 🎉")
        } else {
            val grouped = pending.groupBy { it.dueDate }
            for ((day, list) in grouped) {
                appendLine()
                appendLine("${formatLongDate(day)}:")
                for (hw in list) {
                    val subject = hw.subject.ifBlank { "Genel" }
                    val priority = if (hw.priority.key == "high") " (öncelikli)" else ""
                    appendLine("  ☐ [$subject] ${hw.title}$priority")
                }
            }
        }
        append("— ÖTS (Ödev Takip Sistemi)")
    }
}
