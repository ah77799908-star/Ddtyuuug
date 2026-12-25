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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HealthStatus
import com.example.data.Rabbit
import com.example.data.RabbitSex
import com.example.data.ReproStatus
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
import com.example.util.ageMonthsAr
import com.example.util.formatNumber

private enum class HerdFilter(val label: String) {
    ALL("الكل"),
    MOTHERS("أمهات"),
    BUCKS("ذكور"),
    PREGNANT("عشار / مرضعة"),
    ATTENTION("تحتاج رعاية صحية")
}

@Composable
fun HerdScreen(
    rabbits: List<Rabbit>,
    onAddRabbit: () -> Unit,
    onEditRabbit: (Rabbit) -> Unit,
    onDeleteRabbit: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HerdFilter.ALL) }

    val filtered = remember(rabbits, search, filter) {
        rabbits.filter { r ->
            val matchFilter = when (filter) {
                HerdFilter.ALL -> true
                HerdFilter.MOTHERS -> r.sex == RabbitSex.FEMALE.name
                HerdFilter.BUCKS -> r.sex == RabbitSex.MALE.name
                HerdFilter.PREGNANT -> r.reproStatus == ReproStatus.PREGNANT.name || r.reproStatus == ReproStatus.NURSING.name
                HerdFilter.ATTENTION -> r.healthStatus != HealthStatus.HEALTHY.name
            }
            val q = search.trim()
            val matchSearch = q.isEmpty() ||
                r.tagCode.contains(q, ignoreCase = true) ||
                r.name.contains(q, ignoreCase = true) ||
                r.cageCode.contains(q, ignoreCase = true) ||
                r.breed.contains(q, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "القطيع والأمهات",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "إجمالي السجلات: ${rabbits.size} • معروض: ${filtered.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث بالرقم أو الاسم أو البطارية...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_herd_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HerdFilter.entries) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label, maxLines = 1) }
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
                        icon = Icons.Rounded.Pets,
                        title = if (rabbits.isEmpty()) "لم تضف أي أرنب بعد" else "لا توجد نتائج مطابقة",
                        subtitle = if (rabbits.isEmpty())
                            "سجّل الأمهات والذكور مع رقم البطارية والسلالة والوزن والحالة الصحية"
                        else "جرّب تغيير البحث أو الفلتر لعرض بقية القطيع",
                        actionLabel = "إضافة أرنب / أم",
                        onAction = onAddRabbit
                    )
                }
            } else {
                items(filtered, key = { it.id }) { rabbit ->
                    RabbitCard(
                        rabbit = rabbit,
                        onEdit = { onEditRabbit(rabbit) },
                        onDelete = { onDeleteRabbit(rabbit.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun RabbitCard(
    rabbit: Rabbit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sex = RabbitSex.fromRaw(rabbit.sex)
    val repro = ReproStatus.fromRaw(rabbit.reproStatus)
    val health = HealthStatus.fromRaw(rabbit.healthStatus)

    val (healthText, healthBg) = when (health) {
        HealthStatus.HEALTHY -> HealthyGreen to HealthyGreenBg
        HealthStatus.MONITOR -> WarningAmber to WarningAmberBg
        HealthStatus.SICK -> UrgentRed to UrgentRedBg
        HealthStatus.TREATING -> InfoBlue to InfoBlueBg
    }

    val (reproText, reproBg) = when (repro) {
        ReproStatus.PREGNANT, ReproStatus.NURSING -> InfoBlue to InfoBlueBg
        ReproStatus.READY -> HealthyGreen to HealthyGreenBg
        ReproStatus.QUARANTINE -> UrgentRed to UrgentRedBg
        ReproStatus.SOLD -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
        else -> WarningAmber to WarningAmberBg
    }

    FarmCard(onClick = onEdit, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (sex == RabbitSex.FEMALE) MaterialTheme.colorScheme.primaryContainer
                            else InfoBlueBg
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (sex == RabbitSex.FEMALE) Icons.Rounded.Female else Icons.Rounded.Male,
                        contentDescription = sex.labelAr,
                        tint = if (sex == RabbitSex.FEMALE) MaterialTheme.colorScheme.primary else InfoBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rabbit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#${rabbit.tagCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${rabbit.breed} • بطارية ${rabbit.cageCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "تعديل",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(text = health.labelAr, textColor = healthText, backgroundColor = healthBg)
                StatusBadge(text = repro.labelForSex(sex), textColor = reproText, backgroundColor = reproBg)
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.MonitorWeight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${formatNumber(rabbit.weightKg, 2)} كجم",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "• ${ageMonthsAr(rabbit.birthDateMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (rabbit.notes.isNotBlank()) {
                Text(
                    text = rabbit.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
