package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DAY_MS
import com.example.data.HealthSchedule
import com.example.data.ScheduleStatus
import com.example.data.ScheduleType
import com.example.ui.components.FarmCard
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.HealthyGreenBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.dayNameAr
import com.example.util.dayNumberAr
import com.example.util.formatDateAr
import com.example.util.isSameDay
import com.example.util.startOfDayMs
import com.example.util.weekDaysFrom
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToLong

fun scheduleMatchesDay(item: HealthSchedule, targetDayMs: Long): Boolean {
    if (item.dueDateMs <= 0L) return false
    val dayStart = startOfDayMs(targetDayMs)
    val dueStart = startOfDayMs(item.dueDateMs)
    if (dayStart == dueStart) return true
    // Only project future repeating doses from PENDING items;
    // DONE items already created their next PENDING dose in Firestore.
    if (item.status == ScheduleStatus.PENDING.name && item.repeatDays > 0L && dayStart > dueStart) {
        val diffDays = ((dayStart - dueStart).toDouble() / DAY_MS.toDouble()).roundToLong()
        return diffDays >= 0L && diffDays % item.repeatDays == 0L
    }
    return false
}

@Composable
fun WeeklyMedicationCard(
    schedules: List<HealthSchedule>,
    onAddScheduleForDate: (Long) -> Unit,
    onEditSchedule: (HealthSchedule) -> Unit,
    onCompleteSchedule: (HealthSchedule) -> Unit
) {
    val todayStart = remember { startOfDayMs(System.currentTimeMillis()) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var selectedDayMs by remember { mutableLongStateOf(todayStart) }

    val weekDays = remember(weekOffset) {
        weekDaysFrom(todayStart + weekOffset * 7L * DAY_MS)
    }

    val activeSelectedDay = if (weekDays.any { isSameDay(it, selectedDayMs) }) {
        selectedDayMs
    } else {
        weekDays.first()
    }

    val daySchedules = remember(schedules, activeSelectedDay) {
        schedules.filter { scheduleMatchesDay(it, activeSelectedDay) }
    }

    FarmCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "جدول الأسبوع للأدوية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${dayNumberAr(weekDays.first())} - ${dayNumberAr(weekDays.last())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { weekOffset -= 1 },
                        modifier = Modifier.testTag("week_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "الأسبوع السابق"
                        )
                    }
                    if (weekOffset != 0) {
                        TextButton(
                            onClick = {
                                weekOffset = 0
                                selectedDayMs = todayStart
                            }
                        ) {
                            Text("اليوم", maxLines = 1)
                        }
                    }
                    IconButton(
                        onClick = { weekOffset += 1 },
                        modifier = Modifier.testTag("week_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "الأسبوع التالي"
                        )
                    }
                }
            }

            // 7-day strip (Saturday to Friday)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekDays.forEach { dayMs ->
                    val isSelected = isSameDay(dayMs, activeSelectedDay)
                    val isToday = isSameDay(dayMs, todayStart)
                    val dayItems = schedules.filter { scheduleMatchesDay(it, dayMs) }
                    val hasPending = dayItems.any { it.status == ScheduleStatus.PENDING.name }
                    val hasDoneOnly = dayItems.isNotEmpty() && !hasPending
                    val chipScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "day_chip_scale"
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = if (isToday && !isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .widthIn(min = 54.dp)
                            .heightIn(min = 66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedDayMs = dayMs }
                            .testTag("week_day_${dayNumberAr(dayMs).replace('/', '_')}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dayNameAr(dayMs),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = dayNumberAr(dayMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                when {
                                    hasPending -> {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else WarningAmber)
                                        )
                                    }
                                    hasDoneOnly -> {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else HealthyGreen)
                                        )
                                    }
                                    else -> {
                                        Spacer(modifier = Modifier.size(7.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            AnimatedContent(
                targetState = activeSelectedDay to daySchedules,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 8 })
                        .togetherWith(fadeOut() + slideOutVertically { -it / 8 })
                },
                label = "weekly_day_content"
            ) { (dayMs, itemsForDay) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${dayNameAr(dayMs)} (${formatDateAr(dayMs)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${itemsForDay.size} موعد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (itemsForDay.isEmpty()) {
                        Text(
                            text = "لا توجد أدوية أو تطعيمات مجدولة في هذا اليوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsForDay.forEach { item ->
                                val isVaccine = item.entryType == ScheduleType.VACCINE.name
                                val isExactDay = isSameDay(item.dueDateMs, dayMs)
                                val isDone = isExactDay && item.status == ScheduleStatus.DONE.name

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isDone) HealthyGreenBg.copy(alpha = 0.6f)
                            else if (isVaccine) InfoBlueBg.copy(alpha = 0.6f)
                            else WarningAmberBg.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onEditSchedule(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVaccine) Icons.Rounded.Vaccines else Icons.Rounded.MedicalServices,
                                    contentDescription = null,
                                    tint = if (isDone) HealthyGreen else if (isVaccine) InfoBlue else WarningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        append(item.targetName)
                                        if (item.dosage.isNotBlank()) append(" • ${item.dosage}")
                                        if (!isExactDay && item.repeatDays > 0) append(" (تكرار كل ${item.repeatDays} يوم)")
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isExactDay && !isDone) {
                                    IconButton(
                                        onClick = { onCompleteSchedule(item) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "تم التنفيذ",
                                            tint = HealthyGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else if (isDone) {
                                    Text(
                                        text = "تم",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HealthyGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
                }
            }

            OutlinedButton(
                onClick = { onAddScheduleForDate(activeSelectedDay) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_schedule_for_day_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("إضافة دواء أو تطعيم ليوم ${dayNameAr(activeSelectedDay)}")
            }
        }
    }
}
