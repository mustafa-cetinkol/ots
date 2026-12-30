package com.example.proje.ui

import com.example.proje.util.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.proje.data.HomeworkStore
import com.example.proje.model.BookAnswer
import com.example.proje.model.Homework
import com.example.proje.model.Priority
import com.example.proje.model.QuestionItem
import com.example.proje.platform.rememberTextExportLauncher
import com.example.proje.platform.shareText
import com.example.proje.service.SyncService
import com.example.proje.util.buildHomeworkIcs
import com.example.proje.util.buildHomeworkShareText
import com.example.proje.util.formatLongDate
import com.example.proje.util.relativeDueLabel
import kotlinx.coroutines.launch
import com.example.proje.util.today

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeworkDetailPage(
    homeworkId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val store = HomeworkStore.instance
    store.version
    val sync = SyncService.instance
    sync.version
    val scheme = MaterialTheme.colorScheme
    val homework = store.findById(homeworkId)

    if (homework == null) {
        Scaffold(
            containerColor = scheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Ödev") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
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
                contentAlignment = Alignment.Center,
            ) {
                Text("Bu ödev artık mevcut değil.")
            }
        }
        return
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showFullImage by remember { mutableStateOf(false) }
    var commentInput by remember { mutableStateOf("") }
    var celebrationTrigger by remember { mutableStateOf(0) }
    var celebrationMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun notify(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val icsExport = rememberTextExportLauncher { ok, _ ->
        notify(if (ok) "Takvim dosyası (.ics) kaydedildi." else "Takvim dosyası kaydedilmedi.")
    }
    val htmlExport = rememberTextExportLauncher { ok, _ ->
        notify(
            if (ok) "Yazdırılabilir sayfa kaydedildi. Tarayıcıda açıp yazdırabilir ya da PDF olarak kaydedebilirsin."
            else "Kaydetme iptal edildi.",
        )
    }

    val status = homework.status
    val accent = statusColor(status, scheme)
    val photo = store.photoFile(homework.photoName)
    val hasPhoto = homework.photoName != null && photo != null

    fun exportPrintableHtml() {
        val photoDataUri = if (hasPhoto && photo != null) {
            try {
                "data:image/jpeg;base64," + base64Encode(photo.readBytes())
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        htmlExport.save(
            "ots-${homework.id}.html",
            "text/html",
            buildHomeworkPrintableHtml(homework, photoDataUri, today()),
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Ödevi sil?") },
            text = {
                Text(
                    if (homework.isGroupHomework) {
                        "\"${homework.title}\" bir eşleşme ödevi. Silersen arkadaşlarının cihazından da kaldırılır. Bu işlem geri alınamaz."
                    } else {
                        "\"${homework.title}\" ödevi ve içindeki tüm sorular kalıcı olarak silinecek. Bu işlem geri alınamaz."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        store.deleteHomework(homework.id)
                        onBack()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                    ),
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showFullImage && photo != null) {
        Dialog(
            onDismissRequest = { showFullImage = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(max = 552.dp)
                    .background(Color.Black),
            ) {
                FileImage(
                    file = photo,
                    modifier = Modifier.fillMaxWidth().height(520.dp),
                    contentScale = ContentScale.Fit,
                )
                IconButton(
                    onClick = { showFullImage = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
                }
            }
        }
    }

    Scaffold(
        containerColor = scheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Ödev Detayı") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val ok = shareText(buildHomeworkShareText(homework), "ÖTS Ödev")
                        if (!ok) notify("Paylaşım açılamadı.")
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Paylaş")
                    }
                    IconButton(onClick = { exportPrintableHtml() }) {
                        Icon(Icons.Outlined.Print, contentDescription = "Yazdır / PDF olarak kaydet")
                    }
                    IconButton(onClick = {
                        icsExport.save("ots-${homework.id}.ics", "text/calendar", buildHomeworkIcs(homework))
                    }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "Takvime ekle (.ics)")
                    }
                    IconButton(onClick = { onEdit(homework.id) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Düzenle")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Sil")
                    }
                    Spacer(Modifier.size(4.dp))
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
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 48.dp),
            ) {
                Text(
                    homework.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.W800,
                        lineHeight = 29.sp,
                        textDecoration = if (homework.isDone) TextDecoration.LineThrough else null,
                        color = if (homework.isDone) scheme.onSurfaceVariant else scheme.onSurface,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        label = relativeDueLabel(homework.dueDate, isDone = homework.isDone),
                        color = accent,
                    )
                    InfoPill(
                        icon = Icons.Outlined.MenuBook,
                        label = if (homework.subject.isEmpty()) "Genel" else homework.subject,
                        dotColor = subjectColor(homework.subject),
                    )
                    if (homework.priority != Priority.MEDIUM) {
                        StatusPill(
                            label = "Öncelik: ${homework.priority.label}",
                            color = priorityColor(homework.priority),
                        )
                    }
                    if (homework.isGroupHomework) {
                        InfoPill(
                            icon = Icons.Outlined.Group,
                            label = if (homework.addedBy.trim().isEmpty()) "Eşleşme ödevi"
                            else "Eşleşme • ${homework.addedBy.trim()} ekledi",
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                OtsCard(padding = PaddingValues(0.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Event, contentDescription = null, tint = accent)
                        Spacer(Modifier.size(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                formatLongDate(homework.dueDate),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                            )
                            Text(
                                if (homework.isDone) "Bu ödev tamamlandı olarak işaretlendi" else "Teslim tarihi",
                                style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                            )
                        }
                    }
                }
                if (!homework.isDone && !homework.dueDate.isAfter(today())) {
                    val base = today()
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (homework.dueDate.isBefore(base)) {
                            FilledTonalButton(
                                onClick = { store.rescheduleHomework(homework.id, base) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Bugüne al", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W700))
                            }
                        }
                        FilledTonalButton(
                            onClick = { store.rescheduleHomework(homework.id, base.plusDays(1)) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Yarına ertele", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W700))
                        }
                    }
                }
                if (homework.subtasks.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Alt görevler", style = sectionStyle())
                        Spacer(Modifier.size(8.dp))
                        Box(
                            modifier = Modifier
                                .background(doneColor(scheme).copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 1.dp),
                        ) {
                            Text(
                                "${homework.doneSubtaskCount}/${homework.subtasks.size}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.W700,
                                    color = doneColor(scheme),
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { homework.subtaskProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                        color = doneColor(scheme),
                        trackColor = scheme.surfaceContainerHighest,
                    )
                    Spacer(Modifier.height(8.dp))
                    OtsCard(padding = PaddingValues(0.dp)) {
                        Column {
                            homework.subtasks.forEachIndexed { i, subtask ->
                                if (i > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 52.dp),
                                        thickness = 1.dp,
                                        color = scheme.outlineVariant.copy(alpha = 0.6f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = subtask.done,
                                        onCheckedChange = { store.toggleSubtask(homework.id, subtask.id) },
                                    )
                                    Text(
                                        subtask.text,
                                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.sp,
                                            textDecoration = if (subtask.done) TextDecoration.LineThrough else null,
                                            color = if (subtask.done) scheme.onSurfaceVariant else scheme.onSurface,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Hatırlatıcılar", style = sectionStyle())
                Spacer(Modifier.height(8.dp))
                if (homework.reminders.isEmpty()) {
                    OtsCard(padding = PaddingValues(14.dp)) {
                        Text(
                            "Bu ödev için hatırlatıcı eklenmemiş. Düzenle butonuyla ekleyebilirsin.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                        )
                    }
                } else {
                    OtsCard(padding = PaddingValues(0.dp)) {
                        Column {
                            homework.reminders.forEachIndexed { i, reminder ->
                                if (i > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 52.dp),
                                        thickness = 1.dp,
                                        color = scheme.outlineVariant.copy(alpha = 0.6f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Outlined.NotificationsActive,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                    )
                                    Spacer(Modifier.size(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            reminder.fullLabel,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                                        )
                                        Text(
                                            if (homework.isDone) "Ödev tamamlandığı için bildirim gönderilmez"
                                            else "Teslim tarihine göre hatırlatılır",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (homework.isGroupHomework) {
                    val me = sync.displayNameValue.trim().ifEmpty { "Öğrenci" }
                    val claimedByMe = homework.claimedBy.trim() == me && me.isNotEmpty()
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(20.dp), tint = scheme.primary)
                        Spacer(Modifier.size(6.dp))
                        Text("Eşleşme İşbirliği", style = sectionStyle())
                    }
                    Spacer(Modifier.height(8.dp))
                    OtsCard(padding = PaddingValues(14.dp)) {
                        Column {
                            Text(
                                "Sorumlu: ${homework.claimedBy.trim().ifEmpty { "Henüz üstlenilmedi" }}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W600),
                            )
                            if (homework.completedBy.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Tamamlayanlar: ${homework.completedBy.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = doneColor(scheme)),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            FilledTonalButton(
                                onClick = { store.setClaimedBy(homework.id, !claimedByMe) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(if (claimedByMe) "Üstlenmeyi bırak" else "Bu ödevi üstlen")
                            }
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Comment, contentDescription = null, modifier = Modifier.size(18.dp), tint = scheme.primary)
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    "Yorumlar (${homework.comments.size})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W700),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            if (homework.comments.isEmpty()) {
                                Text(
                                    "Henüz yorum yok. İlk notu sen yaz.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = scheme.onSurfaceVariant),
                                )
                            } else {
                                for (comment in homework.comments.sortedBy { it.createdAt }) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                        Text(
                                            comment.author.ifBlank { "Öğrenci" },
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.W700, color = scheme.primary),
                                        )
                                        Text(
                                            comment.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = commentInput,
                                    onValueChange = { commentInput = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Yorum yaz...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                IconButton(
                                    onClick = {
                                        if (commentInput.isNotBlank()) {
                                            store.addComment(homework.id, commentInput)
                                            commentInput = ""
                                        }
                                    },
                                    enabled = commentInput.isNotBlank(),
                                ) {
                                    Icon(Icons.Outlined.Send, contentDescription = "Yorumu gönder", tint = scheme.primary)
                                }
                            }
                        }
                    }
                }

                if (hasPhoto) {
                    Spacer(Modifier.height(16.dp))
                    Text("Fotoğraf", style = sectionStyle())
                    Spacer(Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().clickable { showFullImage = true },
                        ) {
                            FileImage(
                                file = photo,
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                contentScale = ContentScale.Crop,
                                errorContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .background(scheme.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "Fotoğraf dosyası bulunamadı",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                if (homework.note.trim().isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text("Notlar", style = sectionStyle())
                    Spacer(Modifier.height(8.dp))
                    OtsCard(padding = PaddingValues(14.dp)) {
                        Text(
                            homework.note,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.75.sp),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(20.dp), tint = scheme.primary)
                    Spacer(Modifier.size(6.dp))
                    Text("Sorular ve Cevaplar", style = sectionStyle())
                    if (homework.questions.isNotEmpty()) {
                        Spacer(Modifier.size(8.dp))
                        Box(
                            modifier = Modifier
                                .background(scheme.primary.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 1.dp),
                        ) {
                            Text(
                                "${homework.questions.size}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.W700,
                                    color = scheme.primary,
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (homework.questions.isEmpty()) {
                    OtsCard(padding = PaddingValues(14.dp)) {
                        Text(
                            "Bu ödeve henüz soru-cevap eklenmemiş. Düzenle butonuyla ekleyebilirsin.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                        )
                    }
                } else {
                    homework.questions.forEachIndexed { i, item ->
                        Box(Modifier.padding(bottom = 10.dp)) {
                            QuestionCard(index = i, item = item)
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp), tint = scheme.primary)
                    Spacer(Modifier.size(6.dp))
                    Text("Kitap Cevapları", style = sectionStyle())
                    if (homework.bookAnswers.isNotEmpty()) {
                        Spacer(Modifier.size(8.dp))
                        Box(
                            modifier = Modifier
                                .background(scheme.primary.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 1.dp),
                        ) {
                            Text(
                                "${homework.bookAnswers.size}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.W700,
                                    color = scheme.primary,
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (homework.bookAnswers.isEmpty()) {
                    OtsCard(padding = PaddingValues(14.dp)) {
                        Text(
                            "Bu ödeve henüz kitap cevabı eklenmemiş. Düzenle ekranından 10. sınıf kitap cevaplarından seçebilirsin.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant),
                        )
                    }
                } else {
                    homework.bookAnswers.forEach { item ->
                        Box(Modifier.padding(bottom = 10.dp)) {
                            BookAnswerCard(item = item)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { exportPrintableHtml() },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        "Yazdır / PDF olarak kaydet",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W700),
                    )
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = {
                        val wasDone = homework.isDone
                        store.toggleDone(homework.id)
                        if (!wasDone) {
                            celebrationMessage = completionCelebrationMessage(store)
                            celebrationTrigger += 1
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 14.dp),
                ) {
                    Icon(
                        if (homework.isDone) Icons.Rounded.Undo else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (homework.isDone) "Tamamlanmadı olarak işaretle" else "Tamamlandı olarak işaretle",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W700),
                    )
                }
            }
            CelebrationOverlay(
                trigger = celebrationTrigger,
                message = celebrationMessage,
                onFinished = { celebrationTrigger = 0 },
            )
        }
    }
}

@Composable
private fun sectionStyle() = MaterialTheme.typography.bodyLarge.copy(
    fontSize = 16.sp,
    fontWeight = FontWeight.W700,
)

@Composable
private fun StatusPill(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.W700, color = color),
        )
    }
}

@Composable
private fun InfoPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    dotColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(scheme.secondaryContainer)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dotColor != null) {
            Box(Modifier.size(9.dp).background(dotColor, CircleShape))
            Spacer(Modifier.size(5.dp))
        }
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = scheme.onSecondaryContainer)
        Spacer(Modifier.size(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.W600,
                color = scheme.onSecondaryContainer,
            ),
        )
    }
}

@Composable
private fun QuestionCard(index: Int, item: QuestionItem) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.W700,
                            color = scheme.onPrimaryContainer,
                        ),
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (item.question.isEmpty()) "Soru ${index + 1}" else item.question,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W600),
                    )
                    Text(
                        "Cevabı görmek için dokun",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                    )
                }
            }
            if (expanded) {
                Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                scheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                RoundedCornerShape(12.dp),
                            )
                            .padding(12.dp),
                    ) {
                        Text(
                            "CEVAP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.W800,
                                letterSpacing = 0.6.sp,
                                color = scheme.primary,
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (item.answer.isEmpty()) "Cevap girilmedi." else item.answer,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookAnswerCard(item: BookAnswer) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = scheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${item.book} • ${item.unitLabel} • ${item.pageLabel}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W700,
                            color = scheme.primary,
                        ),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.question,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W600),
                    )
                    Text(
                        "Cevabı görmek için dokun",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                    )
                }
            }
            if (expanded) {
                Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                scheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                RoundedCornerShape(12.dp),
                            )
                            .padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "CEVAP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.W800,
                                    letterSpacing = 0.6.sp,
                                    color = scheme.primary,
                                ),
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                if (item.custom) "Kendi cevabım" else "Evvel Cevap",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant,
                                ),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            item.answer,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
                        )
                    }
                }
            }
        }
    }
}
