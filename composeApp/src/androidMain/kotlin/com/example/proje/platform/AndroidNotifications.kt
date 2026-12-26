package com.example.proje.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.proje.MainActivity
import com.example.proje.R
import org.json.JSONObject
import java.io.File
import java.util.Calendar

/** Uygulama genelinde erişim için Application context'i. */
object PlatformContext {
    lateinit var app: Context
        private set

    fun init(context: Context) {
        app = context.applicationContext
    }
}

private const val CHANNEL_ID = "ots_reminders"
private const val CHANNEL_NAME = "Ödev Hatırlatıcıları"
private const val PREFS_PENDING = "ots_pending_notifications"
private const val PREFS_DAILY = "ots_daily_summary"
private const val DAILY_SUMMARY_ID = 700001
private const val ACTION_DAILY_SUMMARY = "com.example.proje.DAILY_SUMMARY"
private const val ACTION_SNOOZE = "com.example.proje.SNOOZE"

private fun createChannel(ctx: Context) {
    val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Ödev teslim tarihi yaklaştığında gönderilen hatırlatıcılar"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }
}

private fun hasNotificationPermission(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun appLaunchIntent(ctx: Context, requestCode: Int): PendingIntent? {
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return null
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getActivity(ctx, requestCode, launch, flags)
}

/** Android'de AlarmManager + NotificationManager ile hatırlatıcı bildirimleri. */
object AndroidNotificationScheduler : NotificationScheduler {
    private fun pendingPrefs(ctx: Context) = ctx.getSharedPreferences(PREFS_PENDING, Context.MODE_PRIVATE)

    private fun dailyPrefs(ctx: Context) = ctx.getSharedPreferences(PREFS_DAILY, Context.MODE_PRIVATE)

    private fun alarmManager(ctx: Context) = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun immutableFlag(): Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun pendingIntent(
        ctx: Context,
        id: Int,
        title: String?,
        body: String?,
    ): PendingIntent {
        val intent = Intent(ctx, NotificationReceiver::class.java).apply {
            action = "com.example.proje.NOTIFICATION_$id"
            putExtra("id", id)
            if (title != null) putExtra("title", title)
            if (body != null) putExtra("body", body)
        }
        return PendingIntent.getBroadcast(ctx, id, intent, immutableFlag())
    }

    fun snoozeIntent(
        ctx: Context,
        id: Int,
        title: String,
        body: String,
        minutes: Int,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(ctx, NotificationReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra("id", id)
            putExtra("title", title)
            putExtra("body", body)
            putExtra("minutes", minutes)
        }
        return PendingIntent.getBroadcast(ctx, requestCode, intent, immutableFlag())
    }

    private fun dailyPendingIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, DailySummaryReceiver::class.java).apply {
            action = ACTION_DAILY_SUMMARY
        }
        return PendingIntent.getBroadcast(ctx, DAILY_SUMMARY_ID, intent, immutableFlag())
    }

    override fun init() {
        val ctx = PlatformContext.app
        createChannel(ctx)
        reschedulePersisted(ctx)
        restoreDailySummary(ctx)
    }

    override fun cancelAll() {
        val ctx = PlatformContext.app
        val am = alarmManager(ctx)
        val p = pendingPrefs(ctx)
        for (key in p.all.keys) {
            val id = key.toIntOrNull() ?: continue
            am.cancel(pendingIntent(ctx, id, null, null))
        }
        p.edit().clear().apply()
    }

    override fun schedule(id: Int, triggerAtMillis: Long, title: String, body: String) {
        val ctx = PlatformContext.app
        createChannel(ctx)
        val record = JSONObject()
            .put("trigger", triggerAtMillis)
            .put("title", title)
            .put("body", body)
        pendingPrefs(ctx).edit().putString(id.toString(), record.toString()).apply()
        try {
            val intent = pendingIntent(ctx, id, title, body)
            alarmManager(ctx).setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                intent,
            )
        } catch (e: Exception) {
            println("ÖTS: Alarm kurulamadı: $e")
        }
    }

    override fun scheduleDailySummary(enabled: Boolean, hour: Int, minute: Int) {
        val ctx = PlatformContext.app
        dailyPrefs(ctx).edit()
            .putBoolean("enabled", enabled)
            .putInt("hour", hour)
            .putInt("minute", minute)
            .apply()
        val am = alarmManager(ctx)
        val pi = dailyPendingIntent(ctx)
        if (!enabled) {
            am.cancel(pi)
            return
        }
        createChannel(ctx)
        val trigger = nextDailyTrigger(hour, minute)
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
        } catch (e: Exception) {
            println("ÖTS: Günlük özet planlanamadı: $e")
        }
    }

    /** Günlük özet ayarı açıksa yeniden planlar. */
    fun restoreDailySummary(ctx: Context) {
        val p = dailyPrefs(ctx)
        if (!p.getBoolean("enabled", false)) return
        val hour = p.getInt("hour", 8).coerceIn(0, 23)
        val minute = p.getInt("minute", 0).coerceIn(0, 59)
        try {
            alarmManager(ctx).setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextDailyTrigger(hour, minute),
                dailyPendingIntent(ctx),
            )
        } catch (_: Exception) {
        }
    }

    fun nextDailyTrigger(hour: Int, minute: Int, notBeforeMillis: Long = System.currentTimeMillis()): Long {
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= notBeforeMillis) target.add(Calendar.DAY_OF_YEAR, 1)
        return target.timeInMillis
    }

    /** Cihaz yeniden başladıktan sonra saklı bildirimleri AlarmManager'a geri yazar. */
    fun reschedulePersisted(ctx: Context) {
        createChannel(ctx)
        val p = pendingPrefs(ctx)
        val now = System.currentTimeMillis()
        for ((key, value) in p.all) {
            val id = key.toIntOrNull() ?: continue
            val raw = value as? String ?: continue
            try {
                val obj = JSONObject(raw)
                val trigger = obj.optLong("trigger", 0L)
                val title = obj.optString("title", "")
                val body = obj.optString("body", "")
                if (trigger <= now) {
                    p.edit().remove(key).apply()
                    continue
                }
                alarmManager(ctx).setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    trigger,
                    pendingIntent(ctx, id, title, body),
                )
            } catch (_: Exception) {
            }
        }
    }

    /** Bildirim gösterildikten sonra kaydı temizler. */
    fun removeRecord(ctx: Context, id: Int) {
        pendingPrefs(ctx).edit().remove(id.toString()).apply()
    }
}

/** Planlanan hatırlatıcı zamanı gelince bildirimi gösterir; erteleme (snooze) isteklerini de işler. */
class NotificationReceiver : BroadcastReceiver() {
    // İzin kontrolü hasNotificationPermission() ile yapılır; lint yardımcı metodu göremiyor.
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SNOOZE) {
            handleSnooze(context, intent)
            return
        }
        val id = intent.getIntExtra("id", 0)
        val title = intent.getStringExtra("title") ?: "ÖTS"
        val body = intent.getStringExtra("body") ?: ""
        AndroidNotificationScheduler.removeRecord(context, id)

        if (!hasNotificationPermission(context)) return

        try {
            if (!PlatformContext_initialize(context)) return
            AndroidNotificationScheduler.init()
            createChannel(context)
            val contentIntent = appLaunchIntent(context, id)

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
            if (contentIntent != null) builder.setContentIntent(contentIntent)
            builder.addAction(
                R.drawable.ic_notification,
                "10 dk ertele",
                AndroidNotificationScheduler.snoozeIntent(context, id, title, body, 10, id + 100000),
            )
            builder.addAction(
                R.drawable.ic_notification,
                "1 saat ertele",
                AndroidNotificationScheduler.snoozeIntent(context, id, title, body, 60, id + 200000),
            )

            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (e: Exception) {
            println("ÖTS: Bildirim gösterilemedi: $e")
        }
    }

    private fun handleSnooze(context: Context, intent: Intent) {
        try {
            if (!PlatformContext_initialize(context)) return
            val id = intent.getIntExtra("id", 0)
            val title = intent.getStringExtra("title") ?: "ÖTS"
            val body = intent.getStringExtra("body") ?: ""
            val minutes = intent.getIntExtra("minutes", 10).coerceIn(1, 24 * 60)
            val trigger = System.currentTimeMillis() + minutes * 60_000L
            AndroidNotificationScheduler.schedule(id, trigger, title, body)
            NotificationManagerCompat.from(context).cancel(id)
        } catch (e: Exception) {
            println("ÖTS: Hatırlatıcı ertelenemedi: $e")
        }
    }
}

/** Her sabah ayarlanan saatte günün özetini gösterir. */
class DailySummaryReceiver : BroadcastReceiver() {
    // İzin kontrolü hasNotificationPermission() ile yapılır; lint yardımcı metodu göremiyor.
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        try {
            if (!PlatformContext_initialize(context)) return
            createChannel(context)
            val prefs = context.getSharedPreferences(PREFS_DAILY, Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean("enabled", false)
            if (!enabled) return
            val hour = prefs.getInt("hour", 8)
            val minute = prefs.getInt("minute", 0)

            // Günlük özeti bir sonraki güne planla.
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val nextIntent = Intent(context, DailySummaryReceiver::class.java).apply {
                    action = ACTION_DAILY_SUMMARY
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                val pi = PendingIntent.getBroadcast(context, DAILY_SUMMARY_ID, nextIntent, flags)
                am.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    AndroidNotificationScheduler.nextDailyTrigger(hour, minute, System.currentTimeMillis() + 10_000L),
                    pi,
                )
            } catch (_: Exception) {
            }

            if (!hasNotificationPermission(context)) return

            val (title, body) = buildDailySummary(context)
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            appLaunchIntent(context, DAILY_SUMMARY_ID)?.let { builder.setContentIntent(it) }
            NotificationManagerCompat.from(context).notify(DAILY_SUMMARY_ID, builder.build())
        } catch (e: Exception) {
            println("ÖTS: Günlük özet gösterilemedi: $e")
        }
    }

    private fun buildDailySummary(context: Context): Pair<String, String> {
        return try {
            val file = File(context.filesDir, "ots_data/homeworks.json")
            if (!file.exists()) return "Günaydın ☀️" to "Bugün planlanan ödevin yok. ÖTS ile takipte kal!"
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val array = root.optJSONArray("homeworks") ?: return "Günaydın ☀️" to "Bugün planlanan ödevin yok."
            val today = java.time.LocalDate.now()
            var dueToday = 0
            var overdue = 0
            val titles = ArrayList<String>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (obj.optBoolean("isDone", false)) continue
                val due = try {
                    java.time.LocalDate.parse(obj.optString("dueDate", ""))
                } catch (_: Exception) {
                    continue
                }
                val title = obj.optString("title", "Ödev")
                when {
                    due == today -> {
                        dueToday++
                        titles.add(title)
                    }
                    due.isBefore(today) -> overdue++
                }
            }
            if (dueToday == 0 && overdue == 0) {
                "Günaydın ☀️" to "Bugün teslim edilecek ödevin yok. Harika iş!"
            } else {
                val head = when {
                    dueToday > 0 && overdue > 0 -> "Günaydın ☀️ Bugün $dueToday ödevin var, $overdue ödev gecikmiş."
                    dueToday > 0 -> "Günaydın ☀️ Bugün $dueToday ödevin var."
                    else -> "Günaydın ☀️ $overdue gecikmiş ödevin var."
                }
                val body = if (titles.isEmpty()) head else head + "\n• " + titles.take(3).joinToString("\n• ")
                head to body
            }
        } catch (e: Exception) {
            "Günaydın ☀️" to "Bugünkü ödevlerini kontrol etmeyi unutma."
        }
    }
}

/** Cihaz yeniden başlatıldığında hatırlatıcıları yeniden kurar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            try {
                if (!PlatformContext_initialize(context)) return
                AndroidNotificationScheduler.reschedulePersisted(context)
                AndroidNotificationScheduler.restoreDailySummary(context)
            } catch (e: Exception) {
                println("ÖTS: Hatırlatıcılar geri yüklenemedi: $e")
            }
        }
    }
}

private fun PlatformContext_initialize(context: Context): Boolean {
    return try {
        PlatformContext.app
        true
    } catch (_: Exception) {
        try {
            PlatformContext.init(context)
            true
        } catch (_: Exception) {
            false
        }
    }
}
