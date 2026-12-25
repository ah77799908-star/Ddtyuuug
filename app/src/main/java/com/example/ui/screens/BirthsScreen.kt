package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.data.BirthRecord
import com.example.data.BirthStage
import com.example.data.FarmSettings
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FarmCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.HealthyGreenBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueBg
import com.example.ui.theme.UrgentRed
import com.example.ui.theme.UrgentRedBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.daysFromToday
import com.example.util.formatDateAr
import com.example.util.relativeDaysAr

@Composable
fun BirthsScreen(
    births: List<BirthRecord>,
    settings: FarmSettings = FarmSettings(),
    onAddBirth: () -> Unit,
    onEditBirth: (BirthRecord) -> Unit,
    onUpdateStage: (String, BirthStage, Long?, Long?, Long?, Long?, Long?) -> Unit,
    onDeleteBirth: (String) -> Unit
) {
    var selectedStage by remember { mutableStateOf<BirthStage?>(null) }
    var kindlingDialogFor by remember { mutableStateOf<BirthRecord?>(null) }
    var weaningDialogFor by remember { mutableStateOf<BirthRecord?>(null) }

    val filtered = remember(births, selectedStage) {
        if (selectedStage == null) births else births.filter { it.stage == selectedStage!!.name }
    }

    val totalAlive = births.sumOf { it.bornAlive }
    val totalWeaned = births.sumOf { it.weanedCount }
    val activePregnant = births.count { it.stage == BirthStage.MATED.name || it.stage == BirthStage.CONFIRMED.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "التلقيح والولادات والمواليد",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryChip("تنتظر ولادة", "$activePregnant", InfoBlue, InfoBlueBg, Modifier.weight(1f))
                SummaryChip("مواليد حية", "$totalAlive", HealthyGreen, HealthyGreenBg, Modifier.weight(1f))
                SummaryChip("مفطومة", "$totalWeaned", WarningAmber, WarningAmberBg, Modifier.weight(1f))
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedStage == null,
                        onClick = { selectedStage = null },
                        label = { Text("الكل") }
                    )
                }
                items(BirthStage.entries) { stage ->
                    FilterChip(
                        selected = selectedStage == stage,
                        onClick = { selectedStage = stage },
                        label = { Text(stage.labelAr) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ChildFriendly,
                        title = "لا توجد سجلات ولادة أو تلقيح",
                        subtitle = "سجّل تاريخ التلقيح فقط وسيتولى التطبيق حساب موعد الجس (+${settings.palpationDays} يوم) وبيت الولادة (+${settings.nestBoxDays} يوم) والولادة (+${settings.gestationDays} يوم) والفطام تلقائياً.",
                        actionLabel = "تسجيل تلقيح / ولادة",
                        onAction = onAddBirth
                    )
                }
            } else {
                items(filtered, key = { it.id }) { record ->
                    BirthCard(
                        record = record,
                        onEdit = { onEditBirth(record) },
                        onDelete = { onDeleteBirth(record.id) },
                        onConfirmPregnant = {
                            onUpdateStage(record.id, BirthStage.CONFIRMED, null, null, null, null, null)
                        },
                        onMarkFailed = {
                            onUpdateStage(record.id, BirthStage.FAILED, null, null, null, null, null)
                        },
                        onRecordKindling = { kindlingDialogFor = record },
                        onRecordWeaning = { weaningDialogFor = record },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    kindlingDialogFor?.let { rec ->
        var aliveText by remember { mutableStateOf(if (rec.bornAlive > 0) rec.bornAlive.toString() else "7") }
        var deadText by remember { mutableStateOf(rec.bornDead.toString()) }
        var birthDateMs by remember { mutableLongStateOf(rec.actualBirthDateMs?.takeIf { it > 0 } ?: System.currentTimeMillis()) }
        AlertDialog(
            onDismissRequest = { kindlingDialogFor = null },
            title = { Text("تسجيل ولادة الأم ${rec.motherTag}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DatePickerField(
                        label = "تاريخ الولادة",
                        selectedDateMs = birthDateMs,
                        onDateSelected = { birthDateMs = it }
                    )
                    OutlinedTextField(
                        value = aliveText,
                        onValueChange = { aliveText = it.filter(Char::isDigit) },
                        label = { Text("عدد المواليد الأحياء") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = deadText,
                        onValueChange = { deadText = it.filter(Char::isDigit) },
                        label = { Text("عدد النافق عند الولادة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val alive = (aliveText.toLongOrNull() ?: 0L).coerceIn(0L, 40L)
                    val dead = (deadText.toLongOrNull() ?: 0L).coerceIn(0L, 40L)
                    onUpdateStage(rec.id, BirthStage.BORN, alive, dead, null, birthDateMs, null)
                    kindlingDialogFor = null
                }) { Text("حفظ الولادة") }
            },
            dismissButton = {
                TextButton(onClick = { kindlingDialogFor = null }) { Text("إلغاء") }
            }
        )
    }

    weaningDialogFor?.let { rec ->
        var weanedText by remember { mutableStateOf(rec.bornAlive.toString()) }
        var weaningDateMs by remember { mutableLongStateOf(rec.weaningDateMs?.takeIf { it > 0 } ?: System.currentTimeMillis()) }
        AlertDialog(
            onDismissRequest = { weaningDialogFor = null },
            title = { Text("تسجيل فطام مواليد ${rec.motherTag}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DatePickerField(
                        label = "تاريخ الفطام",
                        selectedDateMs = weaningDateMs,
                        onDateSelected = { weaningDateMs = it }
                    )
                    OutlinedTextField(
                        value = weanedText,
                        onValueChange = { weanedText = it.filter(Char::isDigit) },
                        label = { Text("عدد المفطومين السليم") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val weaned = (weanedText.toLongOrNull() ?: 0L).coerceIn(0L, 40L)
                    onUpdateStage(rec.id, BirthStage.WEANED, null, null, weaned, null, weaningDateMs)
                    weaningDialogFor = null
                }) { Text("تأكيد الفطام") }
            },
            dismissButton = {
                TextButton(onClick = { weaningDialogFor = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SummaryChip(label: String, value: String, fg: Color, bg: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = fg, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.9f))
    }
}

@Composable
private fun BirthCard(
    record: BirthRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConfirmPregnant: () -> Unit,
    onMarkFailed: () -> Unit,
    onRecordKindling: () -> Unit,
    onRecordWeaning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stage = BirthStage.fromRaw(record.stage)
    val (fg, bg) = when (stage) {
        BirthStage.MATED -> WarningAmber to WarningAmberBg
        BirthStage.CONFIRMED -> InfoBlue to InfoBlueBg
        BirthStage.BORN -> HealthyGreen to HealthyGreenBg
        BirthStage.WEANED -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        BirthStage.FAILED -> UrgentRed to UrgentRedBg
    }

    val totalSpan = (record.expectedDateMs - record.matingDateMs).coerceAtLeast(1L).toFloat()
    val elapsed = (System.currentTimeMillis() - record.matingDateMs).coerceIn(0L, totalSpan.toLong()).toFloat()
    val targetProgress = when (stage) {
        BirthStage.BORN, BirthStage.WEANED -> 1f
        BirthStage.FAILED -> 0f
        else -> (elapsed / totalSpan).coerceIn(0.05f, 1f)
    }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 550),
        label = "birth_progress"
    )

    FarmCard(onClick = onEdit, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChildFriendly,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أم #${record.motherTag}" + if (record.fatherTag.isNotBlank()) " × ذكر #${record.fatherTag}" else "",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "بطارية ${record.cageCode} • تلقيح ${formatDateAr(record.matingDateMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(text = stage.labelAr, textColor = fg, backgroundColor = bg)
            }

            if (stage == BirthStage.MATED || stage == BirthStage.CONFIRMED) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = fg,
                        trackColor = bg
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MilestoneLabel("الجس", formatDateAr(record.palpationDateMs), daysFromToday(record.palpationDateMs) <= 0)
                        MilestoneLabel("بيت الولادة", formatDateAr(record.nestBoxDateMs), daysFromToday(record.nestBoxDateMs) <= 0)
                        MilestoneLabel(
                            "الولادة (${relativeDaysAr(record.expectedDateMs)})",
                            formatDateAr(record.expectedDateMs),
                            daysFromToday(record.expectedDateMs) <= 1
                        )
                    }
                }
            } else if (stage == BirthStage.BORN || stage == BirthStage.WEANED) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LitterStat("مواليد حية", "${record.bornAlive}", HealthyGreen)
                        LitterStat("نافق", "${record.bornDead}", UrgentRed)
                        LitterStat("مفطوم", "${record.weanedCount}", MaterialTheme.colorScheme.primary)
                    }
                    val dateDetails = buildString {
                        record.actualBirthDateMs?.takeIf { it > 0 }?.let {
                            append("الولادة: ${formatDateAr(it)}")
                        }
                        record.weaningDateMs?.takeIf { it > 0 }?.let {
                            if (isNotEmpty()) append(" • ")
                            append("الفطام: ${formatDateAr(it)}")
                        }
                    }
                    if (dateDetails.isNotBlank()) {
                        Text(
                            text = dateDetails,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Contextual stage transition actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (stage) {
                    BirthStage.MATED -> {
                        Button(onClick = onConfirmPregnant, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("عشار مؤكد", maxLines = 1)
                        }
                        OutlinedButton(onClick = onMarkFailed) {
                            Text("جس سلبي", maxLines = 1)
                        }
                    }
                    BirthStage.CONFIRMED -> {
                        Button(onClick = onRecordKindling, modifier = Modifier.weight(1f)) {
                            Text("تسجيل الولادة والمواليد")
                        }
                    }
                    BirthStage.BORN -> {
                        Button(onClick = onRecordWeaning, modifier = Modifier.weight(1f)) {
                            Text("تسجيل الفطام")
                        }
                    }
                    else -> Spacer(modifier = Modifier.weight(1f))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MilestoneLabel(title: String, date: String, highlight: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) UrgentRed else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = date,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LitterStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
