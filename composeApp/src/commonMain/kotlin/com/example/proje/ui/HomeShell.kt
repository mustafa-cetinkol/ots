package com.example.proje.ui

import com.example.proje.util.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proje.data.HomeworkStore
import com.example.proje.kAppLongName
import com.example.proje.kAppName
import com.example.proje.service.SyncService
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Uygulamanın ana ekranı: alt sekmeler (Takvim / Ödevler / Eşleşme) ve ekleme butonları. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShell(
    onOpenDetail: (String) -> Unit,
    onAdd: () -> Unit,
    onAddForDay: (LocalDate) -> Unit,
    onAddGroup: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenStats: () -> Unit,
) {
    var index by remember { mutableStateOf(0) }
    val store = HomeworkStore.instance
    val sync = SyncService.instance
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    var initialTabChosen by remember { mutableStateOf(false) }
    var listFilter by remember { mutableStateOf(HomeworkFilter.ALL) }

    // Depo ve servis değişikliklerine abone ol.
    store.version
    sync.version
    val overdueCount = store.overdue.size
    val inGroup = sync.inGroup

    // İlk açılışta boş uygulama karşılama ekranıyla (Ödevler sekmesi) karşılaşsın.
    LaunchedEffect(store.loaded, store.version) {
        if (!initialTabChosen && store.loaded) {
            initialTabChosen = true
            if (store.all.isEmpty()) index = 1
        }
    }

    fun showSnack(message: String, error: Boolean = false) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun handleGroupAdd() {
        if (!inGroup) {
            index = 3
            showSnack("Eşleşme ödevi eklemek için önce Eşleşme sekmesinden grup oluştur ya da koda katıl.")
            return
        }
        onAddGroup()
    }

    fun syncNowAndToast() {
        if (sync.isSyncing) return
        scope.launch {
            sync.syncNow()
            val error = sync.lastErrorValue
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(error ?: "Eşleşme güncellendi.")
        }
    }

    Scaffold(
        containerColor = scheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.primary)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                kAppName,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = scheme.onPrimary,
                                    fontWeight = FontWeight.W900,
                                    fontSize = 17.sp,
                                    letterSpacing = 0.5.sp,
                                ),
                            )
                        }
                        Spacer(Modifier.size(10.dp))
                        Text(
                            kAppLongName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.W600,
                                color = scheme.onSurfaceVariant,
                            ),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenStats) {
                        Icon(
                            Icons.Outlined.BarChart,
                            contentDescription = "İstatistik ve Ayarlar",
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenUpdates) {
                        Icon(
                            Icons.Outlined.SystemUpdate,
                            contentDescription = "Güncellemeler",
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                    if (inGroup) {
                        IconButton(
                            onClick = { syncNowAndToast() },
                            enabled = !sync.isSyncing,
                        ) {
                            if (sync.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = if (sync.lastErrorValue == null) Icons.Outlined.CloudSync else Icons.Outlined.CloudOff,
                                    contentDescription = if (sync.lastErrorValue == null) "Eşleşmeyi şimdi senkronize et"
                                    else "Senkronizasyon hatası: ${sync.lastErrorValue}",
                                    tint = if (sync.lastErrorValue == null) scheme.onSurfaceVariant else scheme.error,
                                )
                            }
                        }
                    }
                    if (overdueCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(scheme.errorContainer)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = "$overdueCount gecikmiş ödev",
                                    modifier = Modifier.size(16.dp),
                                    tint = scheme.onErrorContainer,
                                )
                                Spacer(Modifier.size(3.dp))
                                Text(
                                    "$overdueCount",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.W800,
                                        color = scheme.onErrorContainer,
                                    ),
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surface,
                    scrolledContainerColor = scheme.surface,
                ),
            )
        },
        floatingActionButton = {
            if (index == 0 || index == 1) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { handleGroupAdd() },
                        containerColor = if (inGroup) scheme.tertiaryContainer else scheme.surfaceContainerHighest,
                        contentColor = if (inGroup) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        icon = { Icon(Icons.Outlined.GroupAdd, contentDescription = "Eşleşme Ödevi Ekle") },
                        text = { Text("Eşleşme Ödevi Ekle") },
                    )
                    ExtendedFloatingActionButton(
                        onClick = onAdd,
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        icon = { Icon(Icons.Rounded.Add, contentDescription = "Ödev Ekle") },
                        text = { Text("Ödev Ekle") },
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = scheme.surface) {
                NavigationBarItem(
                    selected = index == 0,
                    onClick = { index = 0 },
                    icon = {
                        Icon(
                            if (index == 0) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                        )
                    },
                    label = { Text("Takvim") },
                )
                NavigationBarItem(
                    selected = index == 1,
                    onClick = {
                        listFilter = HomeworkFilter.ALL
                        index = 1
                    },
                    icon = {
                        Icon(
                            if (index == 1) Icons.Rounded.Checklist else Icons.Outlined.Checklist,
                            contentDescription = null,
                        )
                    },
                    label = { Text("Ödevler") },
                )
                NavigationBarItem(
                    selected = index == 2,
                    onClick = { index = 2 },
                    icon = {
                        Icon(
                            if (index == 2) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                            contentDescription = null,
                        )
                    },
                    label = { Text("Cevaplar") },
                )
                NavigationBarItem(
                    selected = index == 3,
                    onClick = { index = 3 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (inGroup && sync.lastErrorValue != null) {
                                    Badge(containerColor = scheme.error)
                                }
                            },
                        ) {
                            Icon(
                                if (index == 3) Icons.Rounded.Group else Icons.Outlined.Group,
                                contentDescription = null,
                            )
                        }
                    },
                    label = { Text("Eşleşme") },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(luminousBackground())
                .padding(padding),
        ) {
            when (index) {
                0 -> CalendarPage(
                    store = store,
                    onOpenDetail = onOpenDetail,
                    onAddForDay = onAddForDay,
                    onSeeAll = { filter ->
                        listFilter = filter
                        index = 1
                    },
                )
                1 -> HomeworkListPage(
                    store = store,
                    onAdd = onAdd,
                    onOpenDetail = onOpenDetail,
                    onOpenStats = onOpenStats,
                    initialFilter = listFilter,
                )
                2 -> BookAnswersPage()
                else -> SyncPage()
            }
        }
    }
}
