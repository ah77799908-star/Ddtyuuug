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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FarmLog
import com.example.data.FarmLogType
import com.example.data.FeedItem
import com.example.data.FeedType
import com.example.data.HealthSchedule
import com.example.data.ScheduleStatus
import com.example.data.ScheduleType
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
import com.example.util.formatCurrency
import com.example.util.formatDateAr
import com.example.util.formatNumber
import com.example.util.relativeDaysAr

@Composable
fun HealthFeedScreen(
    selectedSection: Int,
    onSectionChange: (Int) -> Unit,
    schedules: List<HealthSchedule>,
    feeds: List<FeedItem>,
    logs: List<FarmLog>,
    onAddSchedule: () -> Unit,
    onAddScheduleForDate: (Long) -> Unit,
    onEditSchedule: (HealthSchedule) -> Unit,
    onCompleteSchedule: (HealthSchedule) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onAddFeed: () -> Unit,
    onEditFeed: (FeedItem) -> Unit,
    onAdjustFeedStock: (String, Double) -> Unit,
    onDeleteFeed: (String) -> Unit,
    onAddLog: () -> Unit,
    onEditLog: (FarmLog) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    val sections = listOf("الأدوية والتطعيم", "الأعلاف", "الحرارة والنفوق")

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
                text = "العناية والأعلاف والسجل اليومي",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sections.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedSection == index,
                        onClick = { onSectionChange(index) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = sections.size),
                        label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = {
                val forward = targetState > initialState
                (fadeIn(tween(200)) + slideInHorizontally(tween(240)) {
                    if (forward) -it / 10 else it / 10
                }).togetherWith(
                    fadeOut(tween(150)) + slideOutHorizontally(tween(180)) {
                        if (forward) it / 12 else -it / 12
                    }
                )
            },
            label = "care_section_transition",
            modifier = Modifier.fillMaxSize()
        ) { section ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (section) {
                    0 -> {
                        item(key = "weekly_medication_card") {
                            WeeklyMedicationCard(
                                schedules = schedules,
                                onAddScheduleForDate = onAddScheduleForDate,
                                onEditSchedule = onEditSchedule,
                                onCompleteSchedule = onCompleteSchedule
                            )
                        }
                        if (schedules.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Vaccines,
                                    title = "لا توجد تطعيمات أو أدوية مجدولة",
                                    subtitle = "أضف جدول التسمم الدموي الفيروسي والبكتيري والعلاجات مع فترة السحب وتنبيه التكرار التلقائي.",
                                    actionLabel = "إضافة تطعيم أو دواء",
                                    onAction = onAddSchedule
                                )
                            }
                        } else {
                            item(key = "all_schedules_header") {
                                Text(
                                    text = "كل المواعيد المسجّلة (${schedules.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(schedules, key = { it.id }) { item ->
                                ScheduleCard(
                                    item = item,
                                    onEdit = { onEditSchedule(item) },
                                    onComplete = { onCompleteSchedule(item) },
                                    onDelete = { onDeleteSchedule(item.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                    1 -> {
                        if (feeds.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Grass,
                                    title = "مخزون الأعلاف فارغ",
                                    subtitle = "سجّل أنواع العلف والاستهلاك اليومي ليحسب التطبيق عدد الأيام المتبقية وينبهك قبل النفاد.",
                                    actionLabel = "إضافة علف للمخزون",
                                    onAction = onAddFeed
                                )
                            }
                        } else {
                            items(feeds, key = { it.id }) { feed ->
                                FeedCard(
                                    feed = feed,
                                    onEdit = { onEditFeed(feed) },
                                    onAdjustStock = { delta ->
                                        onAdjustFeedStock(feed.id, (feed.stockKg + delta).coerceAtLeast(0.0))
                                    },
                                    onDelete = { onDeleteFeed(feed.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                    else -> {
                        if (logs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Thermostat,
                                    title = "لا توجد قراءات يومية مسجّلة",
                                    subtitle = "راقب درجة حرارة العنبر والرطوبة (مع تحذير الإجهاد الحراري فوق 28°م) وسجّل حالات النفوق لمعرفة الأسباب.",
                                    actionLabel = "إضافة قراءة أو سجل",
                                    onAction = onAddLog
                                )
                            }
                        } else {
                            items(logs, key = { it.id }) { log ->
                                FarmLogCard(
                                    log = log,
                                    onEdit = { onEditLog(log) },
                                    onDelete = { onDeleteLog(log.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleCard(
    item: HealthSchedule,
    onEdit: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVaccine = item.entryType == ScheduleType.VACCINE.name
    val isDone = item.status == ScheduleStatus.DONE.name
    val diff = daysFromToday(item.dueDateMs)

    val (badgeText, badgeFg, badgeBg) = when {
        isDone -> Triple("تم التنفيذ", HealthyGreen, HealthyGreenBg)
        diff < 0 -> Triple(relativeDaysAr(item.dueDateMs), UrgentRed, UrgentRedBg)
        diff <= 2 -> Triple(relativeDaysAr(item.dueDateMs), WarningAmber, WarningAmberBg)
        else -> Triple(relativeDaysAr(item.dueDateMs), InfoBlue, InfoBlueBg)
    }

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
                        .background(if (isVaccine) MaterialTheme.colorScheme.primaryContainer else WarningAmberBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVaccine) Icons.Rounded.Vaccines else Icons.Rounded.MedicalServices,
                        contentDescription = null,
                        tint = if (isVaccine) MaterialTheme.colorScheme.primary else WarningAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ScheduleType.fromRaw(item.entryType).labelAr} • ${item.targetName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(text = badgeText, textColor = badgeFg, backgroundColor = badgeBg)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الموعد: ${formatDateAr(item.dueDateMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.dosage.isNotBlank()) {
                    Text(
                        text = "• الجرعة: ${item.dosage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.repeatDays > 0) {
                    StatusBadge(
                        text = "يتكرر كل ${item.repeatDays} يوم",
                        textColor = InfoBlue,
                        backgroundColor = InfoBlueBg
                    )
                }
                if (item.withdrawalDays > 0) {
                    StatusBadge(
                        text = "سحب لحم: ${item.withdrawalDays} يوم",
                        textColor = UrgentRed,
                        backgroundColor = UrgentRedBg,
                        icon = Icons.Rounded.WarningAmber
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isDone) {
                    Button(
                        onClick = onComplete,
                        colors = ButtonDefaults.buttonColors(containerColor = HealthyGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("تم التنفيذ")
                    }
                } else {
                    Spacer(Modifier.weight(1f))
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
private fun FeedCard(
    feed: FeedItem,
    onEdit: () -> Unit,
    onAdjustStock: (Double) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLow = feed.isLowStock
    val days = feed.daysRemaining
    val maxRef = maxOf(feed.minThresholdKg * 3.0, feed.stockKg, 50.0)
    val targetRatio = (feed.stockKg / maxRef).toFloat().coerceIn(0f, 1f)
    val ratio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 500),
        label = "feed_stock_ratio"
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
                        .background(if (isLow) UrgentRedBg else MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Grass,
                        contentDescription = null,
                        tint = if (isLow) UrgentRed else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feed.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = FeedType.fromRaw(feed.feedType).labelAr +
                            if (feed.supplier.isNotBlank()) " • ${feed.supplier}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    text = if (isLow) "مخزون منخفض" else "متوفر",
                    textColor = if (isLow) UrgentRed else HealthyGreen,
                    backgroundColor = if (isLow) UrgentRedBg else HealthyGreenBg
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "الكمية الحالية: ${formatNumber(feed.stockKg, 1)} كجم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = days?.let { "يكفي ${formatNumber(it, 0)} يوم" } ?: "الاستهلاك غير محدد",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLow) UrgentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (isLow) UrgentRed else HealthyGreen,
                    trackColor = if (isLow) UrgentRedBg else HealthyGreenBg
                )
                Text(
                    text = "استهلاك يومي: ${formatNumber(feed.dailyUsageKg, 1)} كجم • تكلفة الكيلو: ${formatCurrency(feed.unitCost)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onAdjustStock(-5.0) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "سحب 5 كجم", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("5 كجم")
                }
                Button(
                    onClick = { onAdjustStock(25.0) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة 25 كجم", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("25 كجم")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun FarmLogCard(
    log: FarmLog,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = FarmLogType.fromRaw(log.logType)
    val isHeat = type == FarmLogType.CLIMATE && log.temperatureC >= 28.0
    val (fg, bg) = when {
        type == FarmLogType.MORTALITY -> UrgentRed to UrgentRedBg
        isHeat -> WarningAmber to WarningAmberBg
        else -> InfoBlue to InfoBlueBg
    }

    FarmCard(onClick = onEdit, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (type == FarmLogType.CLIMATE) Icons.Rounded.Thermostat else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = log.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val detail = when (type) {
                    FarmLogType.CLIMATE -> "حرارة ${formatNumber(log.temperatureC, 1)}°م • رطوبة ${formatNumber(log.humidityPct, 0)}%" +
                        if (isHeat) " (تحذير حر!)" else ""
                    FarmLogType.MORTALITY -> "العدد: ${log.count} • ${log.cageCode.ifBlank { "العنبر" }}"
                    FarmLogType.CHECK -> log.cageCode.ifBlank { "فحص عام" }
                }
                Text(text = detail, style = MaterialTheme.typography.bodySmall, color = fg, fontWeight = FontWeight.SemiBold)
                Text(
                    text = formatDateAr(log.logDateMs) + if (log.notes.isNotBlank()) " • ${log.notes}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
