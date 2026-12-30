package com.example.proje.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.proje.data.BookAnswerStore
import com.example.proje.model.BookAnswer
import com.example.proje.model.filterBookAnswers
import com.example.proje.model.kMaxBookAnswersPerHomework
import com.example.proje.platform.rememberTextExportLauncher
import com.example.proje.platform.rememberTextImportLauncher

/**
 * "Cevaplar" sekmesi: 10. sınıf kitap cevaplarına göz atma, arama, kitaba göre
 * süzme ve kullanıcının kendi cevaplarını ekleyip düzenlemesi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookAnswersPage(modifier: Modifier = Modifier) {
    val store = BookAnswerStore.instance
    val version = store.version
    val scheme = MaterialTheme.colorScheme

    var query by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var editingAnswer by remember { mutableStateOf<BookAnswer?>(null) }
    var deletingAnswer by remember { mutableStateOf<BookAnswer?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberTextImportLauncher { text ->
        if (text != null) {
            val result = store.importCustomJson(text)
            statusMessage = when {
                result.error != null -> result.error
                result.added == 0 && result.skipped == 0 -> "Dosyada cevap bulunamadı."
                result.skipped > 0 ->
                    "${result.added} cevap eklendi, ${result.skipped} kayıt atlandı (geçersiz, tekrar eden ya da sınır aşıldı)."
                else -> "${result.added} cevap içe aktarıldı."
            }
        }
    }
    val exportLauncher = rememberTextExportLauncher { ok, _ ->
        statusMessage = if (ok) "Kendi cevapların JSON dosyasına kaydedildi."
        else "Dışa aktarma iptal edildi."
    }

    val books = remember(version) { store.books() }
    val activeBook = selectedBook?.takeIf { it in books }
    val answers = remember(version, query, activeBook) {
        filterBookAnswers(store.all, query, activeBook)
    }
    val grouped = remember(answers) {
        answers.groupBy { it.book to it.unitLabel }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column {
                    Text(
                        "10. Sınıf Kitap Cevapları",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.W800,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "10. sınıf 2026-2027 MEB (Maarif Modeli) kitaplarının Evvel Cevap (evvelcevap.com) " +
                            "sayfa cevapları ve kendi eklediğin cevaplar. Bir cevabı ödev formundan seçerek " +
                            "ödevle birlikte kaydedebilir, eşleşmede paylaşabilir ve yazdırabilirsin.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            color = scheme.onSurfaceVariant,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Cevaplar Evvel Cevap'taki sayfa cevap kartlarından aktarılmıştır; sayfa numaraları " +
                            "2026-2027 MEB baskısına göredir. Formül ve şekiller sadeleşmiş olabilir; " +
                            "kendi cevabını eklemek için “Cevap Ekle”yi kullan.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        ),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = { importLauncher.pick() }) {
                            Text("JSON İçe Aktar")
                        }
                        OutlinedButton(
                            onClick = {
                                exportLauncher.save(
                                    "ots-kitap-cevaplarim.json",
                                    "application/json",
                                    store.exportCustomJson(),
                                )
                            },
                            enabled = store.custom.isNotEmpty(),
                        ) {
                            Text("Cevaplarımı Dışa Aktar (${store.custom.size})")
                        }
                    }
                }
            }
            statusMessage?.let { message ->
                item(key = "book-answer-status") {
                    OtsCard(padding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                message,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.W600,
                                    color = scheme.onSurface,
                                ),
                            )
                            IconButton(onClick = { statusMessage = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Mesajı kapat")
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    placeholder = {
                        Text(
                            "Ders, ünite, sayfa, soru veya cevap ara...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurfaceVariant.copy(alpha = 0.7f)),
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    trailingIcon = if (query.isNotEmpty()) {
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
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = activeBook == null,
                        onClick = { selectedBook = null },
                        label = {
                            Text(
                                "Tümü (${store.all.size})",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            )
                        },
                    )
                    for (book in books) {
                        FilterChip(
                            selected = activeBook == book,
                            onClick = { selectedBook = if (activeBook == book) null else book },
                            label = {
                                Text(
                                    book,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                )
                            },
                        )
                    }
                }
            }
            item {
                val summary = buildString {
                    append("${answers.size} cevap")
                    if (query.isNotBlank()) append(" • \"${query.trim()}\" araması")
                    if (activeBook != null) append(" • $activeBook")
                }
                Text(
                    summary,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                )
            }
            if (answers.isEmpty()) {
                item {
                    OtsCard(padding = PaddingValues(16.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Outlined.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Aramanla eşleşen cevap bulunamadı.",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Kendi cevabını ekleyebilir ya da aramayı temizleyebilirsin.",
                                style = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurfaceVariant),
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (query.isNotBlank() || activeBook != null) {
                                    OutlinedButton(onClick = {
                                        query = ""
                                        selectedBook = null
                                    }) { Text("Filtreyi temizle") }
                                }
                                Button(onClick = { showCreate = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Cevap Ekle")
                                }
                            }
                        }
                    }
                }
            } else {
                grouped.forEach { (key, list) ->
                    val (book, unit) = key
                    item(key = "header-${book}-${unit}") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 4.dp, height = 18.dp)
                                    .background(scheme.primary, RoundedCornerShape(999.dp)),
                            )
                            Spacer(Modifier.size(8.dp))
                            Column {
                                Text(
                                    book,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.W800,
                                        color = scheme.primary,
                                    ),
                                )
                                Text(
                                    unit,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                    items(list, key = { it.id }) { answer ->
                        BookAnswerListCard(
                            answer = answer,
                            onEdit = { editingAnswer = answer },
                            onDelete = { deletingAnswer = answer },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreate = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Cevap Ekle") },
        )
    }

    if (showCreate) {
        BookAnswerEditDialog(
            initial = null,
            onDismiss = { showCreate = false },
        )
    }
    editingAnswer?.let { answer ->
        BookAnswerEditDialog(
            initial = answer,
            onDismiss = { editingAnswer = null },
        )
    }
    deletingAnswer?.let { answer ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deletingAnswer = null },
            title = { Text("Cevabı sil?") },
            text = { Text("\"${answer.question.take(80)}\" cevabı kalıcı olarak silinecek. Bu işlem geri alınamaz.") },
            confirmButton = {
                Button(
                    onClick = {
                        store.deleteCustom(answer.id)
                        deletingAnswer = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                    ),
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { deletingAnswer = null }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun BookAnswerListCard(
    answer: BookAnswer,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    OtsCard(padding = PaddingValues(14.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    text = answer.pageLabel,
                    background = scheme.primaryContainer.copy(alpha = 0.75f),
                    foreground = scheme.onPrimaryContainer,
                )
                Spacer(Modifier.size(6.dp))
                if (answer.custom) {
                    Pill(
                        text = "Kendi cevabım",
                        background = scheme.tertiaryContainer.copy(alpha = 0.8f),
                        foreground = scheme.onTertiaryContainer,
                    )
                } else {
                    Pill(
                        text = "Evvel Cevap",
                        background = scheme.secondaryContainer.copy(alpha = 0.8f),
                        foreground = scheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (answer.custom) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Cevabı düzenle",
                            modifier = Modifier.size(19.dp),
                            tint = scheme.primary,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Cevabı sil",
                            modifier = Modifier.size(19.dp),
                            tint = scheme.error,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                answer.question,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W700, lineHeight = 21.sp),
            )
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerHighest.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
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
                    answer.answer,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.5.sp),
                )
            }
        }
    }
}

@Composable
private fun BookAnswerEditDialog(
    initial: BookAnswer?,
    onDismiss: () -> Unit,
) {
    val store = BookAnswerStore.instance
    val scheme = MaterialTheme.colorScheme
    var book by remember(initial?.id) { mutableStateOf(initial?.book ?: "") }
    var unit by remember(initial?.id) { mutableStateOf(initial?.unit ?: "") }
    var page by remember(initial?.id) { mutableStateOf(initial?.page ?: "") }
    var question by remember(initial?.id) { mutableStateOf(initial?.question ?: "") }
    var answer by remember(initial?.id) { mutableStateOf(initial?.answer ?: "") }
    var error by remember(initial?.id) { mutableStateOf<String?>(null) }
    val existingBooks = remember { store.books() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .widthIn(max = 640.dp)
                .fillMaxHeight(0.94f),
            shape = RoundedCornerShape(24.dp),
            color = scheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (initial == null) "Yeni Cevap Ekle" else "Cevabı Düzenle",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W800),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = book,
                        onValueChange = { book = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Kitap / ders") },
                        placeholder = { Text("Örn: Matematik") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                    )
                    if (existingBooks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (b in existingBooks) {
                                FilterChip(
                                    selected = book.trim() == b,
                                    onClick = { book = b },
                                    label = { Text(b, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Ünite / konu (isteğe bağlı)") },
                        placeholder = { Text("Örn: 2. Ünite: Fonksiyonlar") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = page,
                        onValueChange = { page = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Sayfa") },
                        placeholder = { Text("Örn: 42 veya 42-45") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Soru") },
                        placeholder = { Text("Sorunun kendisini veya kısa açıklamasını yaz") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cevap") },
                        placeholder = { Text("Çözümü / cevabı buraya yaz") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(12.dp),
                    )
                    Text(
                        "Bu cevap cihazında saklanır. Bir ödeve eklediğinde ödevin içine kopyalanır; " +
                            "böylece eşleşme grubundaki arkadaşların da görebilir ve yazdırabilir.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                    )
                    error?.let { message ->
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.W600,
                                color = scheme.error,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Vazgeç") }
                    Spacer(Modifier.size(8.dp))
                    Button(onClick = {
                        val failure = if (initial == null) {
                            store.addCustom(book, unit, page, question, answer)
                        } else {
                            store.updateCustom(initial.id, book, unit, page, question, answer)
                        }
                        if (failure == null) onDismiss() else error = failure
                    }) {
                        Text(if (initial == null) "Kaydet" else "Değişiklikleri Kaydet")
                    }
                }
            }
        }
    }
}

/**
 * Ödev formunda kitap cevabı seçmek için tam ekran seçici.
 * [attached] ödeve daha önce eklenmiş cevap kopyalarıdır; kullanıcı seçimi
 * kaldırdığında bu cevaplar da ödevden çıkarılır (bankada olmayan eski
 * kopyalar korunur).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookAnswerPickerDialog(
    attached: List<BookAnswer>,
    onDismiss: () -> Unit,
    onConfirm: (List<BookAnswer>) -> Unit,
) {
    val store = BookAnswerStore.instance
    val version = store.version
    val scheme = MaterialTheme.colorScheme
    val bank = remember(version) { store.all }
    val bankIds = remember(bank) { bank.map { it.id }.toSet() }
    val orphanSnapshots = remember(attached, bank) { attached.filter { it.id !in bankIds } }
    val picked = remember {
        mutableStateListOf<String>().apply { addAll(attached.map { it.id }) }
    }
    var query by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    val books = remember(version) { store.books() }
    val activeBook = selectedBook?.takeIf { it in books }
    val answers = remember(version, query, activeBook) {
        filterBookAnswers(bank, query, activeBook)
    }
    val selectedBankCount = picked.count { it in bankIds }
    val totalSelected = selectedBankCount + orphanSnapshots.size
    val limitReached = totalSelected >= kMaxBookAnswersPerHomework

    fun toggle(id: String) {
        if (picked.contains(id)) {
            picked.remove(id)
        } else if (totalSelected < kMaxBookAnswersPerHomework) {
            picked.add(id)
        }
    }

    fun applySelection() {
        val selectedAnswers = bank.filter { it.id in picked }
        val result = (orphanSnapshots + selectedAnswers)
            .distinctBy { it.id }
            .take(kMaxBookAnswersPerHomework)
        onConfirm(result)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .fillMaxHeight(0.96f)
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(24.dp),
            color = scheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Kitap Cevaplarından Seç",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W800),
                        )
                        Text(
                            "Seçtiğin cevaplar ödevle birlikte kaydedilir, eşleşmeye aktarılır ve yazdırmaya eklenir.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    placeholder = { Text("Ders, ünite, sayfa veya soru ara...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surface,
                        unfocusedContainerColor = scheme.surface,
                        focusedBorderColor = scheme.outlineVariant,
                        unfocusedBorderColor = scheme.outlineVariant.copy(alpha = 0.6f),
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = activeBook == null,
                        onClick = { selectedBook = null },
                        label = { Text("Tümü", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)) },
                    )
                    for (book in books) {
                        FilterChip(
                            selected = activeBook == book,
                            onClick = { selectedBook = if (activeBook == book) null else book },
                            label = { Text(book, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Seçilen: $totalSelected / $kMaxBookAnswersPerHomework",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W700,
                            color = if (limitReached) scheme.primary else scheme.onSurfaceVariant,
                        ),
                    )
                    if (limitReached) {
                        Text(
                            "Sınıra ulaşıldı",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.error),
                        )
                    }
                }
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (answers.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.Outlined.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Bu filtreye uygun cevap yok.",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Aramayı değiştir ya da Cevaplar sekmesinden yeni cevap ekle.",
                                style = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurfaceVariant),
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(answers, key = { it.id }) { answer ->
                                val checked = picked.contains(answer.id)
                                val canToggle = checked || !limitReached
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canToggle) { toggle(answer.id) }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { if (canToggle) toggle(answer.id) },
                                        enabled = canToggle,
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${answer.book} • ${answer.unitLabel} • ${answer.pageLabel}",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.W700,
                                                    color = scheme.primary,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            answer.question,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.W600),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            answer.answer,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, color = scheme.onSurfaceVariant),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (answer.id != answers.last().id) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 50.dp),
                                        color = scheme.outlineVariant.copy(alpha = 0.35f),
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Vazgeç") }
                    Spacer(Modifier.size(8.dp))
                    Button(onClick = { applySelection() }) {
                        Text(
                            if (totalSelected == 0) "Seçimi Uygula" else "Ödeve Ekle ($totalSelected)",
                        )
                    }
                }
            }
        }
    }
}
