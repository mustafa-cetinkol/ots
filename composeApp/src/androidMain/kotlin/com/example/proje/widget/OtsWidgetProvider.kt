package com.example.proje.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.proje.MainActivity
import com.example.proje.R
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Android ana ekran widget'ı: bekleyen en yakın ödevleri gösterir. */
class OtsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onEnabled(context: Context) {
        updateAll(context)
    }

    companion object {
        fun updateAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, OtsWidgetProvider::class.java))
                for (id in ids) updateWidget(context, manager, id)
            } catch (e: Exception) {
                println("ÖTS: Widget güncellenemedi: $e")
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_ots)
            val lines = readUpcomingLines(context)
            views.setTextViewText(R.id.widget_title, "ÖTS • Ödevler")
            views.setTextViewText(R.id.widget_badge, "${lines.size}")
            if (lines.isEmpty()) {
                views.setTextViewText(R.id.widget_content, "Bekleyen ödev yok 🎉\nYeni ödev eklemek için dokun.")
            } else {
                views.setTextViewText(
                    R.id.widget_content,
                    lines.take(4).joinToString("\n") + if (lines.size > 4) "\n+${lines.size - 4} ödev daha" else "",
                )
            }
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pending = PendingIntent.getActivity(context, 0, intent, flags)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(widgetId, views)
        }

        private fun readUpcomingLines(context: Context): List<String> {
            return try {
                val file = File(context.filesDir, "ots_data/homeworks.json")
                if (!file.exists()) return emptyList()
                val root = JSONObject(file.readText(Charsets.UTF_8))
                val array = root.optJSONArray("homeworks") ?: return emptyList()
                val today = LocalDate.now()
                data class Row(val due: LocalDate, val priority: Int, val text: String)
                val rows = ArrayList<Row>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    if (obj.optBoolean("isDone", false)) continue
                    val due = try {
                        LocalDate.parse(obj.optString("dueDate", ""))
                    } catch (_: Exception) {
                        continue
                    }
                    val title = obj.optString("title", "Ödev").trim().ifEmpty { "Ödev" }
                    val subject = obj.optString("subject", "").trim().ifEmpty { "Genel" }
                    val priority = when (obj.optString("priority", "medium")) {
                        "high" -> 2
                        "low" -> 0
                        else -> 1
                    }
                    val dayDiff = ChronoUnit.DAYS.between(today, due)
                    val dayLabel = when {
                        dayDiff < 0 -> "Gecikti"
                        dayDiff == 0L -> "Bugün"
                        dayDiff == 1L -> "Yarın"
                        else -> due.format(DateTimeFormatter.ofPattern("dd.MM"))
                    }
                    rows.add(Row(due, priority, "• $dayLabel • [$subject] $title"))
                }
                rows.sortedWith(compareBy<Row> { it.due }.thenByDescending { it.priority }).map { it.text }
            } catch (e: Exception) {
                println("ÖTS: Widget verisi okunamadı: $e")
                emptyList()
            }
        }
    }
}
