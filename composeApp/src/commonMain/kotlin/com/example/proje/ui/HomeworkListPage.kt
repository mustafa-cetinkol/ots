package com.example.proje.ui

import com.example.proje.util.*

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proje.data.HomeworkStore
import com.example.proje.model.Homework
import com.example.proje.model.Priority
import com.example.proje.platform.rememberSpeechInputLauncher
import com.example.proje.service.computeStats
import com.example.proje.util.daysFromToday
import com.example.proje.util.today

@Composable
fun HomeworkListPage(
    store: HomeworkStore,
    onAdd: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenStats: () -> Unit = {},
    initialFilter: HomeworkFilter = HomeworkFilter.ALL,
) {
    store.version
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var quickInput by remember { mutableStateOf("") }
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var celebrationTrigger by remember { mutableStateOf(0) }
    var celebrationMessage by remember { mutableStateOf("") }

    fun submitQuick(raw: String) {
        if (addHomeworkFromQuickText(store, raw)) {
            quickInput = ""
        }
    }

    val speech = rememberSpeechInputLauncher { recognized ->
        if (!recognized.isNullOrBlank()) {
            quickInput = recognized
            submitQuick(recognized)
        }
    }
    val normQuery = normalize(query)
    val base = today()

    if (store.all.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 170.dp),
            ) {
                WelcomeHome(
                    onAdd = onAdd,
                    onQuickAdd = { raw -> submitQuick(raw) },
                    onAddSamples = { addSampleHomeworks(store) },
                    onOpenStats = onOpenStats,
                    quickAddBar = {
                        QuickAddBar(
                            value = quickInput,
                            onValueChange = { quickInput = it },
                            onAdd = { submitQuick(quickInput) },
                            speechAvailable = speech.isAvailable,
                            onSpeech = { speech.start() },
                        )
                    },
                )
            }
        }
        return
    }

    val stats = remember(store.version, base) { computeStats(store.all, base) }
    val heroTodayItems = remember(store.version, base) { store.forDay(base) }

    fun filter(items: List<Homework>): List<Homework> {
        return items.filter { hw ->
            val matchesFilter = when (activeFilter) {
                HomeworkFilter.ALL -> true
                HomeworkFilter.TODAY -> hw.dueDate == base
                HomeworkFilter.OVERDUE -> !hw.isDone && hw.dueDate.isBefore(base)
                HomeworkFilter.WEEK -> !hw.isDone && !hw.dueDate.isBefore(base) && !hw.dueDate.isAfter(base.plusDays(7))
                HomeworkFilter.HIGH -> !hw.isDone && hw.priority == Priority.HIGH
            }
            if (!matchesFilter) return@filter false
            if (normQuery.isEmpty()) return@filter true
            normalize(hw.title).contains(normQuery) ||
                normalize(hw.subject).contains(normQuery) ||
                normalize(hw.note).contains(normQuery) ||
                hw.subtasks.any { s -> normalize(s.text).contains(normQuery) } ||
                hw.questions.any { q ->
                    normalize(q.question).contains(normQuery) || normalize(q.answer).contains(normQuery)
                } ||
                hw.bookAnswers.any { b ->
                    normalize(b.book).contains(normQuery) || normalize(b.unit).contains(normQuery) ||
                        normalize(b.page).contains(normQuery) || normalize(b.question).contains(normQuery) ||
                        normalize(b.answer).contains(normQuery)
                }
        }
    }

    fun toggleDoneWithCelebration(hw: Homework) {
        val wasDone = hw.isDone
        store.toggleDone(hw.id)
        if (!wasDone) {
            celebrationMessage = completionCelebrationMessage(store, base)
            celebrationTrigger += 1
        }
    }

    val pending = filter(store.pending)
    val completed = filter(store.completed)
    val hasQuery = query.trim().isNotEmpty()
    val hasActiveFilter = activeFilter != HomeworkFilter.ALL
    val overdue = ArrayList<Homework>()
    val todayItems = ArrayList<Homework>()
    val weekItems = ArrayList<Homework>()
    val laterItems = ArrayList<Homework>()
    for (hw in pending) {
        val diff = daysFromToday(hw.dueDate)
        when {
            diff < 0 -> overdue.add(hw)
            diff == 0 -> todayItems.add(hw)
            diff <= 7 -> weekItems.add(hw)
            else -> laterItems.add(hw)
        }
    }
    val sections = listOf(
        SectionData("Gecikmiş", "Teslim tarihi geçti", overdue, scheme.error, Icons.Rounded.Warning),
        SectionData("Bugün", "Bugün teslim edilmeli", todayItems, todayColor(scheme), Icons.Rounded.Today),
        SectionData("Önümüzdeki 7 Gün", "Bu hafta içinde teslim edilecek", weekItems, scheme.primary, Icons.Rounded.DateRange),
        SectionData("Daha Sonra", "Bir haftadan uzak ödevler", laterItems, scheme.primary, Icons.Rounded.EventNote),
        SectionData("Tamamlananlar", "İşaretlediğin ödevler", completed, doneColor(scheme), Icons.Rounded.TaskAlt),
    )
    val totalFound = pending.size + completed.size

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 170.dp),
        ) {
            if (!hasQuery && !hasActiveFilter) {
                HomeHero(
                    stats = stats,
                    todayItems = heroTodayItems,
                    onOpenStats = onOpenStats,
                )
                Spacer(Modifier.height(14.dp))
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                placeholder = {
                    Text(
                        "Ödev, ders veya not ara...",
                        style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant.copy(alpha = 0.7f)),
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                },
                trailingIcon = if (hasQuery) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surface,
                    unfocusedContainerColor = scheme.surface,
                    focusedBorderColor = scheme.outlineVariant,
                    unfocusedBorderColor = scheme.outlineVariant.copy(alpha = 0.6f),
                ),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (filter in HomeworkFilter.entries) {
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = {
                            Text(
                                filter.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            )
                        },
                    )
                }
            }
            if (hasQuery || hasActiveFilter) {
                Text(
                    when {
                        totalFound == 0 && hasQuery -> "Aramanla eşleşen ödev yok"
                        totalFound == 0 -> "Bu filtreye uygun ödev yok"
                        hasQuery -> "\"${query.trim()}\" için $totalFound sonuç"
                        else -> "${activeFilter.label} • $totalFound ödev"
                    },
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant),
                )
            } else {
                Spacer(Modifier.height(4.dp))
            }
            OtsCard(
                modifier = Modifier.padding(top = 8.dp),
                padding = PaddingValues(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = quickInput,
                        onValueChange = { quickInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "Hızlı ekle: Fizik 20 sayfa yarın 19:00",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant.copy(alpha = 0.7f)),
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        trailingIcon = if (speech.isAvailable) {
                            {
                                IconButton(onClick = { speech.start() }) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "Sesle ekle", tint = scheme.primary)
                                }
                            }
                        } else {
                            null
                        },
                    )
                    Spacer(Modifier.size(4.dp))
                    IconButton(
                        onClick = { submitQuick(quickInput) },
                        enabled = quickInput.isNotBlank(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Hızlı ekle", tint = scheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            if ((hasQuery || hasActiveFilter) && totalFound == 0) {
                Box(Modifier.padding(top = 20.dp)) {
                    EmptyState(
                        icon = Icons.Outlined.SearchOff,
                        title = "Sonuç bulunamadı",
                        message = when {
                            hasQuery && hasActiveFilter ->
                                "\"${query.trim()}\" araması ve ${activeFilter.label.lowercase()} filtresiyle eşleşen ödev yok."
                            hasQuery ->
                                "Farklı bir kelimeyle aramayı dene. Örn: \"matematik\" veya \"sayfa 45\"."
                            else ->
                                "${activeFilter.label} filtresine uygun ödev yok. Farklı bir filtre seçebilirsin."
                        },
                        actionLabel = if (hasActiveFilter) "Filtreyi temizle" else "Aramayı temizle",
                        onAction = {
                            activeFilter = HomeworkFilter.ALL
                            query = ""
                        },
                    )
                }
            } else {
                for (section in sections) {
                    if (section.items.isEmpty()) continue
                    SectionHeader(section)
                    for (hw in section.items) {
                        Box(Modifier.padding(bottom = 10.dp)) {
                            HomeworkCard(
                                homework = hw,
                                onTap = { onOpenDetail(hw.id) },
                                onToggleDone = { toggleDoneWithCelebration(hw) },
                                onReschedule = { newDate -> store.rescheduleHomework(hw.id, newDate) },
                            )
                        }
                    }
                }
            }
        }
        CelebrationOverlay(
            trigger = celebrationTrigger,
            message = celebrationMessage,
            onFinished = { celebrationTrigger = 0 },
        )
    }
}

enum class HomeworkFilter(val label: String) {
    ALL("Tümü"),
    TODAY("Bugün"),
    OVERDUE("Gecikmiş"),
    WEEK("Bu hafta"),
    HIGH("Yüksek öncelik"),
}

private data class SectionData(
    val title: String,
    val subtitle: String,
    val items: List<Homework>,
    val color: Color,
    val icon: ImageVector,
)

@Composable
private fun SectionHeader(section: SectionData) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(30.dp)
                .background(section.color.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(section.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = section.color)
        }
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    section.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.W700,
                        color = section.color,
                    ),
                )
                Spacer(Modifier.size(6.dp))
                Box(
                    modifier = Modifier
                        .background(section.color.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 1.dp),
                ) {
                    Text(
                        "${section.items.size}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W700,
                            color = section.color,
                        ),
                    )
                }
            }
            Text(
                section.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
            )
        }
    }
}

private fun normalize(value: String): String = value
    .lowercase()
    .replace("i\u0307", "i")
    .replace('ı', 'i')
    .replace('İ', 'i')
    .replace('I', 'i')
    .trim()
