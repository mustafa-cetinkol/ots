package com.example.proje.ui

import kotlinx.datetime.Clock

import com.example.proje.util.*

import kotlinx.datetime.TimeZone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAlarm
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proje.data.HomeworkStore
import com.example.proje.data.ScheduleStore
import com.example.proje.kCollapsedSubjectCount
import com.example.proje.kMaarifSubjects
import com.example.proje.model.BookAnswer
import com.example.proje.model.Homework
import com.example.proje.model.Priority
import com.example.proje.model.QuestionItem
import com.example.proje.model.Reminder
import com.example.proje.model.Subtask
import com.example.proje.model.defaultReminders
import com.example.proje.model.newId
import com.example.proje.platform.AppEnvironment
import com.example.proje.platform.recognizeTextFromImage
import com.example.proje.platform.rememberPhotoPicker
import com.example.proje.platform.rememberSpeechInputLauncher
import com.example.proje.service.LessonDueSuggestionKind
import com.example.proje.service.SyncException
import com.example.proje.service.SyncService
import com.example.proje.service.lessonDaysLabel
import com.example.proje.service.lessonDueSuggestions
import com.example.proje.service.parseQuickAdd
import com.example.proje.service.resolveQuickAddDueDate
import com.example.proje.util.dateOnly
import com.example.proje.util.formatLongDate
import com.example.proje.util.formatShortDate
import com.example.proje.util.kDayNames
import com.example.proje.util.relativeDueLabel
import com.example.proje.util.today
import kotlinx.coroutines.launch
import com.example.proje.platform.OtsFile
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

private class QuestionDraft(
    val id: String,
    question: String = "",
    answer: String = "",
) {
    var question: String by mutableStateOf(question)
    var answer: String by mutableStateOf(answer)
}

private data class ReminderPreset(
    val label: String,
    val daysBefore: Int,
    val hour: Int,
    val minute: Int,
)

private class SubtaskDraft(
    val id: String,
    text: String = "",
    done: Boolean = false,
) {
    var text: String by mutableStateOf(text)
    var done: Boolean by mutableStateOf(done)
}

private val reminderComparator = Comparator<Reminder> { a, b ->
    if (a.daysBefore != b.daysBefore) b.daysBefore.compareTo(a.daysBefore)
    else if (a.hour != b.hour) a.hour.compareTo(b.hour)
    else a.minute.compareTo(b.minute)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeworkFormPage(
    existingId: String? = null,
    initialDate: LocalDate? = null,
    groupMode: Boolean = false,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val store = HomeworkStore.instance
    val sync = SyncService.instance
    sync.version
    val scheme = MaterialTheme.colorScheme
    val existing = remember(existingId) { existingId?.let { store.findById(it) } }
    val editing = existing != null
    val schedule = ScheduleStore.instance
    schedule.version
    val baseToday = remember { today() }

    var titleValue by remember { mutableStateOf(existing?.title ?: "") }
    var subjectValue by remember { mutableStateOf(existing?.subject ?: "") }
    var showAllSubjects by remember { mutableStateOf(false) }
    var noteValue by remember { mutableStateOf(existing?.note ?: "") }
    var dueDate by remember {
        mutableStateOf(dateOnly(existing?.dueDate ?: initialDate ?: today()))
    }
    // Teslim tarihi ders programından otomatik mi geliyor? Kullanıcı elle tarih seçerse false olur.
    var dueDateAuto by remember { mutableStateOf(existing == null) }
    var showScheduleEditor by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }

    /** Ders değişince (yeni ödevde) teslim tarihini ders programına göre günceller. */
    fun onSubjectChanged(newSubject: String) {
        subjectValue = newSubject
        if (editing) return
        val next = schedule.suggestedDueDate(newSubject, baseToday, initialDate)
        if (next != null) {
            dueDate = next
            dueDateAuto = true
        } else if (dueDateAuto) {
            dueDate = dateOnly(initialDate ?: baseToday)
        }
    }

    // Ders programı düzenlenip kapatıldığında otomatik tarihi tazele.
    LaunchedEffect(schedule.version) {
        if (!editing && dueDateAuto) {
            val next = schedule.suggestedDueDate(subjectValue, baseToday, initialDate)
            if (next != null) dueDate = next
        }
    }

    val questions = remember {
        mutableStateListOf<QuestionDraft>().apply {
            existing?.questions?.forEach { add(QuestionDraft(it.id, it.question, it.answer)) }
        }
    }
    val bookAnswers = remember {
        mutableStateListOf<BookAnswer>().apply {
            addAll(existing?.bookAnswers ?: emptyList())
        }
    }
    var showBookAnswerPicker by remember { mutableStateOf(false) }
    val reminders = remember {
        mutableStateListOf<Reminder>().apply {
            addAll(existing?.reminders ?: defaultReminders())
            sortWith(reminderComparator)
        }
    }
    var existingPhotoName by remember { mutableStateOf(existing?.photoName) }
    var removePhoto by remember { mutableStateOf(false) }
    var newPhotoPath by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf(existing?.priority ?: Priority.MEDIUM) }
    val subtasks = remember {
        mutableStateListOf<SubtaskDraft>().apply {
            existing?.subtasks?.forEach { add(SubtaskDraft(it.id, it.text, it.done)) }
        }
    }
    var subtaskInput by remember { mutableStateOf("") }
    var ocrLoading by remember { mutableStateOf(false) }
    var quickText by remember { mutableStateOf("") }
    // null = henüz tür seçilmedi (eşleşme grubundayken "Kişisel" varsayılan yapılmaz).
    var isGroup by remember {
        mutableStateOf<Boolean?>(
            when {
                existing != null -> existing.isGroupHomework
                groupMode && sync.inGroup -> true
                !sync.inGroup -> false
                else -> null
            },
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val titleFocus = remember { FocusRequester() }
    val picker = rememberPhotoPicker { path ->
        if (path != null) {
            newPhotoPath = path
            removePhoto = false
        }
        val pickerError = AppEnvironment.photoPickerError
        if (pickerError != null) {
            AppEnvironment.photoPickerError = null
            scope.launch { snackbarHostState.showSnackbar(pickerError) }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminderIndex by remember { mutableStateOf(-1) }

    DisposableEffect(Unit) {
        onDispose {
            // Metin alanları Compose durumu olarak tutulduğundan ek temizlik gerekmez.
        }
    }
    LaunchedEffect(Unit) {
        if (!editing) {
            try {
                titleFocus.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun isDuplicateReminder(candidate: Reminder, ignoreIndex: Int): Boolean {
        for (i in reminders.indices) {
            if (i == ignoreIndex) continue
            val r = reminders[i]
            if (r.daysBefore == candidate.daysBefore && r.hour == candidate.hour && r.minute == candidate.minute) {
                return true
            }
        }
        return false
    }

    fun applyQuickInput(raw: String) {
        val parsed = parseQuickAdd(raw, today())
        if (parsed == null) {
            showMessage("Önce kısa bir ödev metni yaz ya da söyle.")
            return
        }
        titleValue = parsed.title
        titleError = null
        if (parsed.subject != "Genel") subjectValue = parsed.subject
        // Metinde açık tarih yoksa ders programındaki sonraki ders günü kullanılır.
        val quickDue = resolveQuickAddDueDate(parsed, baseToday, schedule.all)
        dueDate = quickDue
        dueDateAuto = !parsed.hasExplicitDate && quickDue != parsed.dueDate
        if (parsed.hour != null) {
            val reminder = Reminder(0, parsed.hour, parsed.minute ?: 0)
            if (!isDuplicateReminder(reminder, -1)) {
                reminders.add(reminder)
                reminders.sortWith(reminderComparator)
            }
        }
        showMessage("Hızlı ekleme ayrıştırıldı: ${parsed.title} • ${formatLongDate(dueDate)}")
    }

    val speech = rememberSpeechInputLauncher { recognized ->
        if (!recognized.isNullOrBlank()) {
            quickText = recognized
            applyQuickInput(recognized)
        }
    }

    fun save() {
        if (saving) return
        val title = titleValue.trim()
        if (title.isEmpty()) {
            titleError = "Ödev başlığı boş olamaz"
            return
        }
        titleError = null
        focusManager.clearFocus()
        saving = true
        val subject = subjectValue.trim().ifEmpty { "Genel" }
        val note = noteValue.trim()
        val builtQuestions = questions.mapNotNull { draft ->
            val q = draft.question.trim()
            val a = draft.answer.trim()
            if (q.isEmpty()) null else QuestionItem(draft.id, q, a)
        }
        val builtSubtasks = subtasks.mapNotNull { draft ->
            val text = draft.text.trim()
            if (text.isEmpty()) null else Subtask(draft.id, text, draft.done)
        }
        val builtBookAnswers = bookAnswers.toList()
        val now = Clock.System.now()
        try {
            if (editing && existing != null) {
                existing.title = title
                existing.subject = subject
                existing.dueDate = dueDate
                existing.note = note
                existing.questions = builtQuestions
                existing.bookAnswers = builtBookAnswers
                existing.reminders = reminders.toList()
                existing.priority = priority
                existing.subtasks = builtSubtasks
                existing.updatedAt = now
                val saved = store.updateHomework(
                    existing,
                    newPhotoSourcePath = newPhotoPath,
                    removePhoto = removePhoto,
                )
                if (!saved) {
                    saving = false
                    showMessage(store.lastPhotoError ?: "Fotoğraf kaydedilemedi. Lütfen tekrar dene.")
                    return
                }
            } else {
                if (isGroup == null && sync.inGroup) {
                    saving = false
                    showMessage("Ödev türünü seç: Kişisel ya da Eşleşme.")
                    return
                }
                val makeGroup = isGroup == true && sync.inGroup && sync.currentGroupCode != null
                val hw = Homework(
                    id = newId(),
                    title = title,
                    subject = subject,
                    dueDate = dueDate,
                    note = note,
                    questions = builtQuestions,
                    bookAnswers = builtBookAnswers,
                    reminders = reminders.toList(),
                    groupCode = if (makeGroup) sync.currentGroupCode else null,
                    addedBy = if (makeGroup) sync.displayNameValue.trim() else "",
                    priority = priority,
                    subtasks = builtSubtasks,
                    createdAt = now,
                    updatedAt = now,
                )
                val saved = store.addHomework(hw, photoSourcePath = newPhotoPath)
                if (!saved) {
                    saving = false
                    showMessage(store.lastPhotoError ?: "Fotoğraf kaydedilemedi. Lütfen tekrar dene.")
                    return
                }
            }
            saving = false
            onSaved()
        } catch (e: Exception) {
            println("ÖTS: Ödev kaydedilemedi: $e")
            saving = false
            showMessage("Ödev kaydedilirken bir hata oluştu.")
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate.atStartOfDay(TimeZone.UTC).toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        dueDate = Instant.ofEpochMilli(millis).atZone(TimeZone.UTC).toLocalDate()
                        dueDateAuto = false
                    }
                    showDatePicker = false
                }) { Text("Tamam") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("İptal") }
            },
        ) {
            DatePicker(state = dateState, showModeToggle = false)
        }
    }

    if (showReminderDialog) {
        ReminderDialog(
            initial = if (editingReminderIndex >= 0 && editingReminderIndex < reminders.size) {
                reminders[editingReminderIndex]
            } else null,
            onDismiss = { showReminderDialog = false },
            onConfirm = { result ->
                val ignore = if (editingReminderIndex >= 0) editingReminderIndex else -1
                showReminderDialog = false
                if (isDuplicateReminder(result, ignore)) {
                    showMessage("Bu hatırlatıcı zaten listede var.")
                } else {
                    if (editingReminderIndex >= 0 && editingReminderIndex < reminders.size) {
                        reminders[editingReminderIndex] = result
                    } else {
                        reminders.add(result)
                    }
                    reminders.sortWith(reminderComparator)
                }
                editingReminderIndex = -1
            },
        )
    }

    if (showBookAnswerPicker) {
        BookAnswerPickerDialog(
            attached = bookAnswers.toList(),
            onDismiss = { showBookAnswerPicker = false },
            onConfirm = { selected ->
                bookAnswers.clear()
                bookAnswers.addAll(selected)
                showBookAnswerPicker = false
            },
        )
    }

    Scaffold(
        containerColor = scheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (editing) "Ödevi Düzenle" else "Yeni Ödev") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    Button(
                        onClick = { save() },
                        enabled = !saving,
                        modifier = Modifier.padding(end = 12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(if (saving) "Kaydediliyor..." else "Kaydet")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surface,
                    scrolledContainerColor = scheme.surface,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 48.dp),
            ) {
                // ------------------------------------------------ Ödev türü
                if (editing) {
                    val group = isGroup == true
                    val bg = if (group) scheme.tertiaryContainer.copy(alpha = 0.6f)
                    else scheme.surfaceContainerHighest.copy(alpha = 0.6f)
                    val fg = if (group) scheme.onTertiaryContainer else scheme.onSurfaceVariant
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (group) Icons.Outlined.Group else Icons.Outlined.Person,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = fg,
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (group) "Eşleşme ödevi • Kod: ${existing?.groupCode}"
                            else "Kişisel ödev • Sadece bu cihazda görünür",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.W600,
                                color = fg,
                            ),
                        )
                    }
                } else {
                    val canGroup = sync.inGroup
                    Text(
                        "Ödev türü",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.W700),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        TypeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Person,
                            title = "Kişisel",
                            subtitle = "Sadece bende",
                            selected = isGroup == false,
                            enabled = true,
                            onTap = { isGroup = false },
                        )
                        Spacer(Modifier.size(10.dp))
                        TypeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Group,
                            title = "Eşleşme",
                            subtitle = if (canGroup) "Arkadaşlarımla ortak" else "Önce eşleşme kur",
                            selected = isGroup == true,
                            enabled = canGroup,
                            onTap = {
                                if (!canGroup) {
                                    showMessage("Eşleşme ödevi için önce Eşleşme sekmesinden grup oluştur ya da koda katıl.")
                                } else {
                                    isGroup = true
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            when (isGroup) {
                                true -> Icons.Outlined.Group
                                false -> Icons.Outlined.Lock
                                null -> Icons.Outlined.Info
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            when (isGroup) {
                                true -> "Bu ödev, ${sync.currentGroupCode} kodlu eşleşmedeki arkadaşlarına da eklenecek. " +
                                    "Onlar da ödevi düzenleyebilir veya silebilir."
                                false -> "Bu ödev sadece bu cihazda kalır; arkadaşların göremez."
                                null -> "Ödev türünü seç: Kişisel seçersen ödev sadece bu cihazda kalır; " +
                                    "Eşleşme seçersen gruptaki arkadaşlarınla paylaşılır."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.875.sp,
                                color = scheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                // ------------------------------------------------- Hızlı ekle
                if (!editing) {
                    OtsCard(padding = PaddingValues(12.dp)) {
                        Column {
                            Text(
                                "Hızlı ekle",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W700),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Örn: \"Matematik 25 sayfa yarın 19:00\" yaz; dersi, tarihi ve saati otomatik ayıralım.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = quickText,
                                onValueChange = { quickText = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Fizik 20 sayfa yarın 19:00") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                trailingIcon = if (speech.isAvailable) {
                                    {
                                        IconButton(onClick = { speech.start() }) {
                                            Icon(Icons.Outlined.Mic, contentDescription = "Sesle söyle")
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { applyQuickInput(quickText) },
                                    enabled = quickText.isNotBlank(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Text("Uygula", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                                }
                                if (speech.isAvailable) {
                                    OutlinedButton(
                                        onClick = { speech.start() },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Sesle söyle", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // ---------------------------------------------------- Başlık
                OutlinedTextField(
                    value = titleValue,
                    onValueChange = {
                        titleValue = it
                        if (it.trim().isNotEmpty()) titleError = null
                    },
                    modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
                    label = { Text("Ödev başlığı") },
                    placeholder = { Text("Örn: Matematik çalışma kitabı sayfa 45-48") },
                    leadingIcon = { Icon(Icons.Outlined.Title, contentDescription = null) },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(4.dp),
                )
                Spacer(Modifier.height(16.dp))

                // ------------------------------------------------------ Ders
                OutlinedTextField(
                    value = subjectValue,
                    onValueChange = { onSubjectChanged(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ders") },
                    placeholder = { Text("Örn: Matematik (veya aşağıdan seç)") },
                    leadingIcon = { Icon(Icons.Outlined.MenuBook, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(4.dp),
                )
                Spacer(Modifier.height(8.dp))
                val typedSubject = subjectValue.trim()
                val groupSubjects = sync.groupSubjects
                val subjectMatches = remember(typedSubject) {
                    if (typedSubject.isEmpty()) emptyList()
                    else kMaarifSubjects.filter { it.contains(typedSubject, ignoreCase = true) }
                }
                val groupSubjectMatches = remember(typedSubject, groupSubjects) {
                    if (typedSubject.isEmpty()) groupSubjects
                    else groupSubjects.filter { it.contains(typedSubject, ignoreCase = true) }
                }
                if (groupSubjectMatches.isNotEmpty()) {
                    Text(
                        "Eşleşme grubunun dersleri",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (subject in groupSubjectMatches) {
                            FilterChip(
                                selected = typedSubject == subject,
                                onClick = {
                                    onSubjectChanged(if (typedSubject == subject) "" else subject)
                                },
                                label = { Text(subject, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                val collapsedSubjects = remember { kMaarifSubjects.take(kCollapsedSubjectCount) }
                val subjectsToShow = when {
                    typedSubject.isNotEmpty() -> subjectMatches
                    showAllSubjects -> kMaarifSubjects
                    else -> collapsedSubjects
                }
                if (subjectsToShow.isNotEmpty()) {
                    val subjectChips: @Composable () -> Unit = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (subject in subjectsToShow) {
                                FilterChip(
                                    selected = typedSubject == subject,
                                    onClick = {
                                        onSubjectChanged(if (typedSubject == subject) "" else subject)
                                    },
                                    label = { Text(subject, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)) },
                                )
                            }
                        }
                    }
                    if (showAllSubjects || (typedSubject.isNotEmpty() && subjectMatches.size > kCollapsedSubjectCount)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            subjectChips()
                        }
                    } else {
                        subjectChips()
                    }
                }
                val typedInGroupSubjects = typedSubject.isNotEmpty() &&
                    groupSubjects.any { it.equals(typedSubject, ignoreCase = true) }
                if (typedSubject.isNotEmpty() && subjectMatches.isEmpty() && !typedInGroupSubjects) {
                    Text(
                        "Maarif Modeli ders listesinde eşleşme yok; bu ad yazdığın gibi kaydedilir.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (sync.inGroup) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    sync.addGroupSubject(typedSubject)
                                    showMessage("Ders eşleşme grubuna eklendi: $typedSubject")
                                } catch (e: SyncException) {
                                    showMessage(e.message ?: "Ders gruba eklenemedi.")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Eşleşme grubuna ders ekle", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                        }
                    } else {
                        Text(
                            "Bu dersi eşleşme grubunla paylaşmak için Eşleşme sekmesinden bir gruba katıl.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant,
                            ),
                        )
                    }
                } else if (typedSubject.isEmpty()) {
                    TextButton(
                        onClick = { showAllSubjects = !showAllSubjects },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    ) {
                        Text(
                            if (showAllSubjects) "Daha az göster"
                            else "Tüm dersleri göster (${kMaarifSubjects.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        )
                    }
                }
                sync.groupSubjectsError?.let { error ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = scheme.error,
                        ),
                    )
                }
                Spacer(Modifier.height(18.dp))

                // ---------------------------------------------------- Öncelik
                SectionTitle(Icons.Outlined.Flag, "Öncelik")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (p in Priority.entries) {
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)) },
                            leadingIcon = if (priority == p) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))

                // ---------------------------------------------- Teslim tarihi
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, scheme.outline, RoundedCornerShape(4.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Event, contentDescription = null, tint = scheme.onSurfaceVariant)
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Teslim tarihi",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${formatLongDate(dueDate)}  •  ${relativeDueLabel(dueDate)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        )
                    }
                    Icon(Icons.Outlined.EditCalendar, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
                val scheduleSubject = subjectValue.trim()
                val dueSuggestions = remember(schedule.version, scheduleSubject, baseToday) {
                    if (scheduleSubject.isEmpty()) emptyList()
                    else lessonDueSuggestions(schedule.all, scheduleSubject, baseToday)
                }
                val scheduleDaysLabel = remember(schedule.version, scheduleSubject) {
                    if (scheduleSubject.isEmpty()) "" else lessonDaysLabel(schedule.all, scheduleSubject)
                }
                // Teslim tarihinin hemen altında ders programına göre hızlı seçenekler:
                // Bugün (o gün ders varsa), Sonraki ders ve Haftaya.
                if (dueSuggestions.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (suggestion in dueSuggestions) {
                            val dayName = kDayNames.getOrElse(suggestion.date.dayOfWeek.value - 1) { "" }
                            val dateLabel = "$dayName, ${suggestion.date.dayOfMonth} " +
                                kMonthNames[suggestion.date.monthNumber - 1]
                            val selected = dueDate == suggestion.date
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    dueDate = suggestion.date
                                    dueDateAuto = suggestion.kind == LessonDueSuggestionKind.NEXT_LESSON
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                label = {
                                    Text(
                                        "${suggestion.label}: $dateLabel",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    )
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { showScheduleEditor = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                if (schedule.isEmpty) "Ders programı ekle" else "Ders programı",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            )
                        }
                    }
                    if (scheduleDaysLabel.isNotEmpty()) {
                        val onLessonDay = dueSuggestions.any { it.date == dueDate }
                        Text(
                            "$scheduleSubject ders günleri: $scheduleDaysLabel",
                            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = if (onLessonDay) scheme.primary else scheme.onSurfaceVariant,
                                fontWeight = if (onLessonDay) FontWeight.W600 else FontWeight.Normal,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))

                // ------------------------------------------------ Hatırlatıcılar
                SectionTitle(Icons.Outlined.NotificationsActive, "Hatırlatıcılar")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Teslim tarihinden istediğin gün ve saatte bildirim alabilirsin. " +
                        "Hatırlatıcıları düzenlemek için üzerine dokun, silmek için çarpıya bas.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant),
                )
                Spacer(Modifier.height(10.dp))
                if (reminders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(scheme.surfaceContainerHighest.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            "Hatırlatıcı yok. Bu ödev için bildirim gönderilmez.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                        )
                    }
                } else {
                    for (i in reminders.indices) {
                        val reminder = reminders[i]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable {
                                    editingReminderIndex = i
                                    showReminderDialog = true
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = scheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Alarm,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = scheme.primary,
                                )
                                Spacer(Modifier.size(10.dp))
                                Text(
                                    reminder.fullLabel,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W600),
                                )
                                IconButton(onClick = { reminders.removeAt(i) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hatırlatıcıyı sil", tint = scheme.error)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = {
                        editingReminderIndex = -1
                        showReminderDialog = true
                    },
                ) {
                    Icon(Icons.Outlined.AddAlarm, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (reminders.isEmpty()) "Hatırlatıcı Ekle" else "Bir hatırlatıcı daha ekle")
                }
                if (!dueDate.isAfter(today()) && reminders.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "Seçtiğin teslim tarihi bugün veya geçmişte. Zamanı gelmiş geçmiş " +
                                "hatırlatmalar için bildirim gönderilmez.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))

                // ----------------------------------------------------- Notlar
                OutlinedTextField(
                    value = noteValue,
                    onValueChange = { noteValue = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notlar (isteğe bağlı)") },
                    placeholder = { Text("Öğretmenin verdiği detaylar, sayfa numaraları, hatırlatmalar...") },
                    leadingIcon = { Icon(Icons.Outlined.Notes, contentDescription = null) },
                    minLines = 2,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(4.dp),
                )
                Spacer(Modifier.height(22.dp))

                // ------------------------------------------------ Alt görevler
                SectionTitle(Icons.Outlined.Notes, "Alt görevler / Kontrol listesi (isteğe bağlı)")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Ödevi adımlara böl: ilerleme çubuğu kartlarda ve detayda görünür.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant),
                )
                Spacer(Modifier.height(10.dp))
                for (i in subtasks.indices) {
                    val draft = subtasks[i]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = draft.done,
                            onCheckedChange = { draft.done = it },
                        )
                        OutlinedTextField(
                            value = draft.text,
                            onValueChange = { draft.text = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Alt görev ${i + 1}") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                        )
                        IconButton(onClick = { subtasks.removeAt(i) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Alt görevi sil", tint = scheme.error)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = subtaskInput,
                        onValueChange = { subtaskInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Yeni alt görev ekle...") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    IconButton(
                        onClick = {
                            val text = subtaskInput.trim()
                            if (text.isNotEmpty()) {
                                subtasks.add(SubtaskDraft(newId(), text))
                                subtaskInput = ""
                            }
                        },
                        enabled = subtaskInput.isNotBlank(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Alt görev ekle", tint = scheme.primary)
                    }
                }
                Spacer(Modifier.height(22.dp))

                // ---------------------------------------------------- Fotoğraf
                SectionTitle(Icons.Outlined.PhotoCamera, "Fotoğraf (isteğe bağlı)")
                Spacer(Modifier.height(8.dp))
                val photoFile: OtsFile? = when {
                    newPhotoPath != null -> OtsFile(newPhotoPath!!)
                    existingPhotoName != null && !removePhoto -> store.photoFile(existingPhotoName)
                    else -> null
                }
                if (photoFile != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        FileImage(
                            file = photoFile,
                            modifier = Modifier.fillMaxWidth().height(190.dp),
                            contentScale = ContentScale.Crop,
                            errorContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .background(scheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "Fotoğraf bulunamadı",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                                    )
                                }
                            },
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.54f)),
                        ) {
                            IconButton(onClick = {
                                if (newPhotoPath != null) {
                                    newPhotoPath = null
                                } else {
                                    removePhoto = true
                                }
                            }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Fotoğrafı kaldır", tint = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { picker.pickFromGallery() }) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (photoFile == null) "Galeriden fotoğraf seç" else "Fotoğrafı değiştir")
                    }
                    if (picker.canTakePhoto) {
                        OutlinedButton(onClick = { picker.takePhoto() }) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Kamera ile çek")
                        }
                    }
                }
                if (photoFile != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (ocrLoading) return@OutlinedButton
                            val path = photoFile.absolutePath
                            ocrLoading = true
                            scope.launch {
                                val text = try {
                                    recognizeTextFromImage(path)
                                } catch (_: Exception) {
                                    null
                                }
                                ocrLoading = false
                                if (text.isNullOrBlank()) {
                                    showMessage("Fotoğrafta okunacak yazı bulunamadı ya da bu cihazda desteklenmiyor.")
                                } else {
                                    val clean = text.trim()
                                    val lines = clean.lines()
                                    val firstLine = lines.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                                    val rest = if (firstLine.isNotEmpty()) {
                                        val firstIndex = lines.indexOfFirst { it.isNotBlank() }
                                        lines.drop(firstIndex + 1).joinToString("\n").trim()
                                    } else {
                                        ""
                                    }
                                    val titleFilledFromImage = titleValue.isBlank() && firstLine.isNotEmpty()
                                    if (titleFilledFromImage) {
                                        val parsed = parseQuickAdd(firstLine, today())
                                        titleValue = (parsed?.title ?: firstLine).take(80)
                                        titleError = null
                                        if (parsed != null && parsed.subject != "Genel") onSubjectChanged(parsed.subject)
                                    }
                                    // İlk satır başlığa alındıysa notta tekrarlanmaz; kalan satırlar eklenir.
                                    val noteAddition = if (titleFilledFromImage && rest.isNotEmpty()) rest else clean
                                    if (noteAddition.isNotBlank()) {
                                        noteValue = if (noteValue.isBlank()) noteAddition
                                        else noteValue.trimEnd() + "\n\n" + noteAddition
                                    }
                                    showMessage("Fotoğraftaki yazı ödeve aktarıldı.")
                                }
                            }
                        },
                        enabled = !ocrLoading,
                    ) {
                        Icon(Icons.Outlined.Notes, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (ocrLoading) "Fotoğraf okunuyor..." else "Fotoğraftaki yazıyı ödeve aktar")
                    }
                }
                Spacer(Modifier.height(22.dp))

                // ----------------------------------------- Sorular ve Cevaplar
                SectionTitle(Icons.Outlined.Quiz, "Sorular ve Cevaplar (isteğe bağlı)")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Ödeve ait soruları ve cevaplarını buraya ekleyebilirsin. İstersen boş bırakabilirsin.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant),
                )
                Spacer(Modifier.height(10.dp))
                for (i in questions.indices) {
                    val draft = questions[i]
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${i + 1}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.W700,
                                            color = scheme.onPrimaryContainer,
                                        ),
                                    )
                                }
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    "Soru ${i + 1}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W700),
                                )
                                IconButton(onClick = { questions.removeAt(i) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Soruyu sil", tint = scheme.error)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = draft.question,
                                onValueChange = { draft.question = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Soru") },
                                placeholder = { Text("Örn: 12. soru: 3x + 5 = 20 ise x kaçtır?") },
                                minLines = 1,
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Next,
                                ),
                                shape = RoundedCornerShape(4.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = draft.answer,
                                onValueChange = { draft.answer = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Cevap") },
                                placeholder = { Text("Doğru cevabı buraya yaz") },
                                minLines = 1,
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                shape = RoundedCornerShape(4.dp),
                            )
                        }
                    }
                }
                OutlinedButton(onClick = {
                    questions.add(QuestionDraft(newId()))
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (questions.isEmpty()) "Soru Ekle" else "Bir soru daha ekle")
                }
                Spacer(Modifier.height(24.dp))

                // ----------------------------------------- Kitap Cevapları
                SectionTitle(Icons.Outlined.MenuBook, "Kitap Cevapları (10. sınıf, isteğe bağlı)")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Cevaplar sekmesindeki hazır ya da kendi eklediğin cevaplardan seç. Seçilen cevaplar ödevle birlikte kaydedilir, eşleşmede paylaşılır ve ödev yazdırılırken eklenir.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant),
                )
                Spacer(Modifier.height(10.dp))
                for (i in bookAnswers.indices) {
                    val item = bookAnswers[i]
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${item.book} • ${item.unitLabel} • ${item.pageLabel}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.W700,
                                        color = scheme.primary,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    item.question,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.W600),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { bookAnswers.removeAt(i) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Kitap cevabını kaldır",
                                    tint = scheme.error,
                                )
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { showBookAnswerPicker = true }) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (bookAnswers.isEmpty()) "Kitap Cevaplarından Seç"
                        else "Kitap Cevaplarını Değiştir (${bookAnswers.size})",
                    )
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { save() },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (editing) "Değişiklikleri Kaydet" else "Ödevi Kaydet",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.W700),
                    )
                }
            }
        }
    }

    if (showScheduleEditor) {
        ScheduleEditorDialog(onDismiss = { showScheduleEditor = false })
    }
}

@Composable
private fun TypeTile(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val fg = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.45f)
    val accent = if (selected && enabled) scheme.primary else scheme.outlineVariant
    val bg = if (selected && enabled) scheme.primaryContainer.copy(alpha = 0.55f) else scheme.surface
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(if (selected && enabled) 1.6.dp else 1.dp, accent, RoundedCornerShape(14.dp))
            .clickable(onClick = onTap)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (selected && enabled) scheme.primary else scheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.W700, color = fg),
            )
            Text(
                subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, color = scheme.onSurfaceVariant),
            )
        }
        if (selected && enabled) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = scheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderDialog(
    initial: Reminder?,
    onDismiss: () -> Unit,
    onConfirm: (Reminder) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isEditing = initial != null
    var daysText by remember { mutableStateOf("${initial?.daysBefore ?: 1}") }
    var daysError by remember { mutableStateOf<String?>(null) }
    var hour by remember { mutableStateOf(initial?.hour ?: 19) }
    var minute by remember { mutableStateOf(initial?.minute ?: 0) }
    var showTimePicker by remember { mutableStateOf(false) }

    val parsedDays = daysText.trim().toIntOrNull()
    val previewDays = if (parsedDays == null || parsedDays < 0 || parsedDays > 60) 0 else parsedDays
    val preview = Reminder(previewDays, hour, minute)
    val quickDays = listOf(0, 1, 2, 3, 7)

    fun submit() {
        val parsed = daysText.trim().toIntOrNull()
        if (parsed == null || parsed < 0 || parsed > 60) {
            daysError = "0 ile 60 arasında bir sayı gir"
            return
        }
        onConfirm(Reminder(parsed, hour, minute))
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Saat seç") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    hour = timeState.hour
                    minute = timeState.minute
                    showTimePicker = false
                }) { Text("Tamam") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("İptal") }
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Hatırlatıcıyı Düzenle" else "Hatırlatıcı Ekle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "Teslim tarihinden kaç gün önce?",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W600),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (d in quickDays) {
                        FilterChip(
                            selected = previewDays == d && parsedDays == d,
                            onClick = {
                                daysText = "$d"
                                daysError = null
                            },
                            label = {
                                Text(
                                    if (d == 0) "Teslim günü" else if (d == 7) "1 hafta önce" else "$d gün önce",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                )
                            },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Hazır şablonlar",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W600),
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val presets = listOf(
                        ReminderPreset("1 gün önce 19:00", 1, 19, 0),
                        ReminderPreset("Teslim günü 09:00", 0, 9, 0),
                        ReminderPreset("Teslim günü 18:00", 0, 18, 0),
                        ReminderPreset("3 gün önce 18:00", 3, 18, 0),
                        ReminderPreset("1 hafta önce 20:00", 7, 20, 0),
                    )
                    for (preset in presets) {
                        FilterChip(
                            selected = parsedDays == preset.daysBefore && hour == preset.hour && minute == preset.minute,
                            onClick = {
                                daysText = "${preset.daysBefore}"
                                hour = preset.hour
                                minute = preset.minute
                                daysError = null
                            },
                            label = { Text(preset.label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = daysText,
                    onValueChange = {
                        daysText = it
                        daysError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Gün sayısı (0 = teslim günü)") },
                    supportingText = {
                        Text(daysError ?: "0 ile 60 arasında bir sayı yazabilirsin")
                    },
                    isError = daysError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(4.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Saat kaçta?",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W600),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showTimePicker = true }) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        "Saat: ${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}  •  Değiştir",
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = scheme.primary,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        "${preview.fullLabel} bildirimi gönderilecek",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.W600),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { submit() }) { Text(if (isEditing) "Kaydet" else "Ekle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
