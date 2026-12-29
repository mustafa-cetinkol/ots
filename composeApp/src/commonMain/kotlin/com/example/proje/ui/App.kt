package com.example.proje.ui

import com.example.proje.util.*

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.proje.data.BookAnswerStore
import com.example.proje.data.HomeworkStore
import com.example.proje.data.ScheduleStore
import com.example.proje.platform.PlatformBackHandler
import com.example.proje.service.AccountService
import com.example.proje.service.NotificationService
import com.example.proje.service.SyncService
import com.example.proje.service.UpdateService
import kotlinx.datetime.LocalDate

/** Uygulama içi ekranlar. */
private sealed interface Route {
    data object Home : Route
    data object Update : Route
    data object Stats : Route
    data class Detail(val id: String) : Route
    data class Form(
        val existingId: String? = null,
        val initialDate: LocalDate? = null,
        val groupMode: Boolean = false,
    ) : Route
}

@Composable
fun OtsApp() {
    val store = HomeworkStore.instance
    val sync = SyncService.instance
    var stack by remember { mutableStateOf(listOf<Route>(Route.Home)) }

    LaunchedEffect(Unit) {
        if (!store.loaded) {
            NotificationService.instance.init()
            NotificationService.instance.rescheduleDailySummary()
            ScheduleStore.instance.load()
            BookAnswerStore.instance.load()
            store.load()
            NotificationService.instance.rescheduleAll(store.all)
            sync.attachStore(store)
            sync.load()
            AccountService.instance.attach(store, sync)
            AccountService.instance.load()
            sync.start()
            AccountService.instance.start()
            UpdateService.instance.load()
        }
    }

    fun push(route: Route) {
        stack = stack + route
    }

    fun pop() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    PlatformBackHandler(enabled = stack.size > 1) { pop() }

    val current = stack.last()
    when (current) {
        is Route.Home -> HomeShell(
            onOpenDetail = { id -> push(Route.Detail(id)) },
            onAdd = { push(Route.Form()) },
            onAddForDay = { day -> push(Route.Form(initialDate = day)) },
            onAddGroup = { push(Route.Form(groupMode = true)) },
            onOpenUpdates = { push(Route.Update) },
            onOpenStats = { push(Route.Stats) },
        )

        is Route.Update -> UpdatePage(onBack = { pop() })

        is Route.Stats -> StatsPage(onBack = { pop() })

        is Route.Detail -> HomeworkDetailPage(
            homeworkId = current.id,
            onBack = { pop() },
            onEdit = { id -> push(Route.Form(existingId = id)) },
        )

        is Route.Form -> HomeworkFormPage(
            existingId = current.existingId,
            initialDate = current.initialDate,
            groupMode = current.groupMode,
            onBack = { pop() },
            onSaved = { pop() },
        )
    }
}
