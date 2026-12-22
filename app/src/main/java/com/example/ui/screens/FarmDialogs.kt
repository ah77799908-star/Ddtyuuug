package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BirthRecord
import com.example.data.BirthStage
import com.example.data.COMMON_BREEDS
import com.example.data.DAY_MS
import com.example.data.HealthStatus
import com.example.data.Rabbit
import com.example.data.RabbitSex
import com.example.data.ReproStatus
import com.example.ui.components.DatePickerField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RabbitFormSheet(
    initial: Rabbit?,
    onDismiss: () -> Unit,
    onSave: (Rabbit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tagCode by remember { mutableStateOf(initial?.tagCode ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var breed by remember { mutableStateOf(initial?.breed ?: COMMON_BREEDS.first()) }
    var cageCode by remember { mutableStateOf(initial?.cageCode ?: "") }
    var sex by remember { mutableStateOf(RabbitSex.fromRaw(initial?.sex ?: RabbitSex.FEMALE.name)) }
    var repro by remember { mutableStateOf(ReproStatus.fromRaw(initial?.reproStatus ?: ReproStatus.READY.name)) }
    var health by remember { mutableStateOf(HealthStatus.fromRaw(initial?.healthStatus ?: HealthStatus.HEALTHY.name)) }
    var weightText by remember { mutableStateOf(if ((initial?.weightKg ?: 0.0) > 0) initial!!.weightKg.toString() else "3.8") }
    var birthDateMs by remember { mutableLongStateOf(initial?.birthDateMs?.takeIf { it > 0 } ?: (System.currentTimeMillis() - 180L * DAY_MS)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "إضافة أرنب / أم جديدة" else "تعديل بيانات الأرنب",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RabbitSex.entries.forEach { s ->
                    FilterChip(selected = sex == s, onClick = { sex = s }, label = { Text(s.labelAr) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = tagCode,
                    onValueChange = { tagCode = it },
                    label = { Text("رقم الأذن / الكود *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cageCode,
                    onValueChange = { cageCode = it },
                    label = { Text("رقم البطارية *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("الاسم أو الوصف *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("السلالة", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                COMMON_BREEDS.forEach { b ->
                    FilterChip(selected = breed == b, onClick = { breed = b }, label = { Text(b) })
                }
            }
            OutlinedTextField(
                value = breed,
                onValueChange = { breed = it },
                label = { Text("تخصيص السلالة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("الوزن (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                DatePickerField(
                    label = "تاريخ الميلاد",
                    selectedDateMs = birthDateMs,
                    onDateSelected = { birthDateMs = it },
                    modifier = Modifier.weight(1.3f)
                )
            }

            Text("الحالة الصحية", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthStatus.entries.forEach { h ->
                    FilterChip(selected = health == h, onClick = { health = h }, label = { Text(h.labelAr) })
                }
            }

            Text("الحالة الإنتاجية", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReproStatus.entries.forEach { r ->
                    FilterChip(selected = repro == r, onClick = { repro = r }, label = { Text(r.labelAr) })
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                Button(
                    onClick = {
                        if (tagCode.isBlank() || name.isBlank() || cageCode.isBlank() || breed.isBlank()) {
                            errorMsg = "يرجى إدخال الكود والاسم والبطارية والسلالة"
                            return@Button
                        }
                        onSave(
                            (initial ?: Rabbit()).copy(
                                tagCode = tagCode.trim(),
                                name = name.trim(),
                                breed = breed.trim(),
                                sex = sex.name,
                                cageCode = cageCode.trim(),
                                birthDateMs = birthDateMs,
                                weightKg = weightText.toDoubleOrNull() ?: 0.0,
                                reproStatus = repro.name,
                                healthStatus = health.name,
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) { Text("حفظ البيانات") }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthFormSheet(
    initial: BirthRecord?,
    rabbits: List<Rabbit>,
    onDismiss: () -> Unit,
    onSave: (BirthRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mothers = remember(rabbits) { rabbits.filter { it.sex == RabbitSex.FEMALE.name } }
    var motherTag by remember { mutableStateOf(initial?.motherTag ?: mothers.firstOrNull()?.tagCode ?: "") }
    var fatherTag by remember { mutableStateOf(initial?.fatherTag ?: "") }
    var cageCode by remember { mutableStateOf(initial?.cageCode ?: mothers.firstOrNull()?.cageCode ?: "") }
    var matingDateMs by remember { mutableLongStateOf(initial?.matingDateMs?.takeIf { it > 0 } ?: System.currentTimeMillis()) }
    var stage by remember { mutableStateOf(BirthStage.fromRaw(initial?.stage ?: BirthStage.MATED.name)) }
    var aliveText by remember { mutableStateOf((initial?.bornAlive ?: 0L).toString()) }
    var deadText by remember { mutableStateOf((initial?.bornDead ?: 0L).toString()) }
    var weanedText by remember { mutableStateOf((initial?.weanedCount ?: 0L).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "تسجيل تلقيح / ولادة جديدة" else "تعديل سجل الولادة",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (mothers.isNotEmpty()) {
                Text("اختيار الأم السريع", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mothers.take(12).forEach { m ->
                        FilterChip(
                            selected = motherTag == m.tagCode,
                            onClick = {
                                motherTag = m.tagCode
                                if (cageCode.isBlank()) cageCode = m.cageCode
                            },
                            label = { Text("${m.name} (#${m.tagCode})") }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = motherTag,
                    onValueChange = { motherTag = it },
                    label = { Text("رقم الأم *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatherTag,
                    onValueChange = { fatherTag = it },
                    label = { Text("رقم الذكر") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cageCode,
                    onValueChange = { cageCode = it },
                    label = { Text("البطارية *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                DatePickerField(
                    label = "تاريخ التلقيح",
                    selectedDateMs = matingDateMs,
                    onDateSelected = { matingDateMs = it },
                    modifier = Modifier.weight(1.3f)
                )
            }

            Text("المرحلة الحالية", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BirthStage.entries.forEach { s ->
                    FilterChip(selected = stage == s, onClick = { stage = s }, label = { Text(s.labelAr) })
                }
            }

            if (stage == BirthStage.BORN || stage == BirthStage.WEANED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = aliveText,
                        onValueChange = { aliveText = it.filter(Char::isDigit) },
                        label = { Text("مواليد حية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deadText,
                        onValueChange = { deadText = it.filter(Char::isDigit) },
                        label = { Text("نافق") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weanedText,
                        onValueChange = { weanedText = it.filter(Char::isDigit) },
                        label = { Text("مفطوم") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                Button(
                    onClick = {
                        if (motherTag.isBlank() || cageCode.isBlank()) {
                            errorMsg = "يرجى إدخال رقم الأم والبطارية"
                            return@Button
                        }
                        onSave(
                            (initial ?: BirthRecord()).copy(
                                motherTag = motherTag.trim(),
                                fatherTag = fatherTag.trim(),
                                cageCode = cageCode.trim(),
                                matingDateMs = matingDateMs,
                                stage = stage.name,
                                bornAlive = aliveText.toLongOrNull() ?: 0L,
                                bornDead = deadText.toLongOrNull() ?: 0L,
                                weanedCount = weanedText.toLongOrNull() ?: 0L,
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) { Text("حفظ وحساب المواعيد") }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
