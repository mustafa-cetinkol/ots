package com.example.proje.ui

import com.example.proje.util.*

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proje.data.HomeworkStore
import com.example.proje.model.Homework
import com.example.proje.model.HomeworkStatus
import com.example.proje.platform.loadImageBitmap
import com.example.proje.util.relativeDueLabel
import com.example.proje.util.today
import com.example.proje.platform.OtsFile
import kotlinx.datetime.LocalDate

/** Duruma göre renk döndürür (gecikmiş = kırmızı, bugün = turuncu, yaklaşan = ana renk, tamamlanan = yeşil). */
fun statusColor(status: HomeworkStatus, scheme: androidx.compose.material3.ColorScheme): Color = when (status) {
    HomeworkStatus.DONE -> doneColor(scheme)
    HomeworkStatus.OVERDUE -> scheme.error
    HomeworkStatus.TODAY -> todayColor(scheme)
    HomeworkStatus.UPCOMING -> scheme.primary
}

@Composable
fun FileImage(
    file: OtsFile?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    errorContent: @Composable () -> Unit = {},
) {
    // Fotoğraf eşitleme ya da kaydetme sonrası dosya sonradan oluşabilir/değişebilir.
    // Store sürümünü okuyarak yeniden çizimi tetikle; damgayı her seferinde taze
    // hesapla ki aynı yol için önbellekte kalan null/bitmap güncellensin.
    HomeworkStore.instance.version
    val path = file?.absolutePath
    val target = file?.takeIf { it.exists() }
    val stamp = target?.let { "${it.lastModified()}_${it.length()}" } ?: "missing"
    val bitmap = remember(path, stamp) {
        target?.let { loadImageBitmap(it) }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        errorContent()
    }
}

@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(scheme.primaryContainer.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = scheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W700),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = scheme.onSurfaceVariant),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun Pill(text: String, background: Color, foreground: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.W600, color = foreground))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeworkCard(
    homework: Homework,
    onTap: () -> Unit,
    onToggleDone: (() -> Unit)? = null,
    onReschedule: ((LocalDate) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val status = homework.status
    val accent = statusColor(status, scheme)
    val store = HomeworkStore.instance
    store.version
    val photo = store.photoFile(homework.photoName)
    val hasPhoto = homework.photoName != null && photo != null
    val subjectAccent = subjectColor(homework.subject)
    val subj = homework.subject.trim().ifEmpty { "Genel" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable(onClick = onTap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        homework.title,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.W600,
                            textDecoration = if (homework.isDone) TextDecoration.LineThrough else null,
                            color = if (homework.isDone) scheme.onSurfaceVariant else scheme.onSurface,
                        ),
                    )
                    if (hasPhoto) {
                        Spacer(Modifier.width(8.dp))
                        FileImage(
                            file = photo,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop,
                            errorContent = {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(scheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = scheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (homework.subtasks.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { homework.subtaskProgress },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                        color = doneColor(scheme),
                        trackColor = scheme.surfaceContainerHighest,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Pill(
                        text = subj,
                        background = subjectAccent.copy(alpha = 0.16f),
                        foreground = subjectAccent,
                    )
                    Pill(
                        text = relativeDueLabel(homework.dueDate, isDone = homework.isDone),
                        background = accent.copy(alpha = 0.12f),
                        foreground = accent,
                    )
                    if (homework.priority != com.example.proje.model.Priority.MEDIUM && !homework.isDone) {
                        val pColor = priorityColor(homework.priority)
                        Pill(
                            text = homework.priority.label,
                            background = pColor.copy(alpha = 0.12f),
                            foreground = pColor,
                        )
                    }
                    if (homework.subtasks.isNotEmpty()) {
                        Text(
                            "☑ ${homework.doneSubtaskCount}/${homework.subtasks.size}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                        )
                    }
                    if (homework.isGroupHomework) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Group,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = scheme.onTertiaryContainer,
                            )
                            Spacer(Modifier.width(3.dp))
                            Pill(
                                text = if (homework.addedBy.trim().isEmpty()) "Eşleşme" else "Eşleşme • ${homework.addedBy.trim()}",
                                background = scheme.tertiaryContainer,
                                foreground = scheme.onTertiaryContainer,
                            )
                        }
                        if (homework.claimedBy.isNotBlank() && !homework.isDone) {
                            Text(
                                "Sorumlu: ${homework.claimedBy.trim()}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                            )
                        }
                        if (homework.completedBy.isNotEmpty()) {
                            Text(
                                "✔ ${homework.completedBy.size} tamamladı",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.W600,
                                    color = doneColor(scheme),
                                ),
                            )
                        }
                        if (homework.comments.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Comment,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = scheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    "${homework.comments.size} yorum",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                                )
                            }
                        }
                    }
                    if (homework.questions.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                "${homework.questions.size} soru",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                            )
                        }
                    }
                    if (homework.reminders.isNotEmpty() && !homework.isDone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                "${homework.reminders.size} hatırlatıcı",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = scheme.onSurfaceVariant),
                            )
                        }
                    }
                }
                if (onReschedule != null && !homework.isDone) {
                    val base = today()
                    if (!homework.dueDate.isAfter(base)) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (homework.dueDate.isBefore(base)) {
                                RescheduleActionChip("Bugüne al") { onReschedule(base) }
                            }
                            RescheduleActionChip("Yarına ertele") { onReschedule(base.plusDays(1)) }
                        }
                    }
                }
            }
            if (onToggleDone != null) {
                IconButton(
                    onClick = onToggleDone,
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    Icon(
                        imageVector = if (homework.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (homework.isDone) "Tamamlanmadı olarak işaretle" else "Tamamlandı olarak işaretle",
                        tint = if (homework.isDone) doneColor(scheme) else scheme.outline,
                    )
                }
            }
        }
    }
}

@Composable
private fun RescheduleActionChip(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(scheme.primaryContainer.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Event,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = scheme.primary,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.W700,
                color = scheme.onPrimaryContainer,
            ),
        )
    }
}

@Composable
fun SectionTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = scheme.primary)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.W700))
    }
}

/** Kart görünümlü yüzey (elevation 0, ince çerçeve). */
@Composable
fun OtsCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    color: Color? = null,
    cornerRadius: Int = 16,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius.dp),
        colors = CardDefaults.cardColors(containerColor = color ?: scheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Box(Modifier.padding(padding)) { content() }
    }
}
