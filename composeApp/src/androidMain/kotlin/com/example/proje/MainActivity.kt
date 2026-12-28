package com.example.proje

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.example.proje.data.AppSettings
import com.example.proje.data.HomeworkStore
import com.example.proje.platform.AndroidNotificationScheduler
import com.example.proje.platform.AppEnvironment
import com.example.proje.platform.AppPaths
import com.example.proje.platform.PlatformContext
import com.example.proje.service.NotificationService
import com.example.proje.service.SyncService
import com.example.proje.ui.OtsApp
import com.example.proje.ui.OtsTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                try {
                    NotificationService.instance.init()
                    NotificationService.instance.rescheduleDailySummary()
                    NotificationService.instance.rescheduleAll(HomeworkStore.instance.all)
                } catch (_: Exception) {
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlatformContext.init(applicationContext)
        AppPaths.setRoot(File(filesDir, "ots_data").absolutePath)
        // Android'de hatırlatıcılar AlarmManager + NotificationManager ile planlanır.
        // Bu atama setContent'ten önce yapılmalı; aksi halde uygulama varsayılan
        // NoopNotificationScheduler kullanır ve hiçbir bildirim planlanmaz.
        AppEnvironment.notificationScheduler = AndroidNotificationScheduler
        AppSettings.instance.load()

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            OtsTheme { OtsApp() }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            SyncService.instance.requestSync()
        } catch (_: Exception) {
        }
    }
}
