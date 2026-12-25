package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.COMMON_VACCINES
import com.example.data.DAY_MS
import com.example.data.FarmLog
import com.example.data.FarmLogType
import com.example.data.FarmSettings
import com.example.data.FarmTransaction
import com.example.data.FeedItem
import com.example.data.FeedType
import com.example.data.GESTATION_DAYS
import com.example.data.HealthSchedule
import com.example.data.NEST_BOX_DAYS
import com.example.data.PALPATION_DAYS
import com.example.data.PaymentStatus
import com.example.data.ScheduleStatus
import com.example.data.ScheduleType
import com.example.data.TxCategory
import com.example.data.TxType
import com.example.data.WEANING_DAYS
import com.example.ui.components.DatePickerField
import com.example.ui.components.FarmCard
import com.example.util.addDaysLocal
import com.example.util.startOfDayMs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedFormSheet(
    initial: FeedItem?,
    onDismiss: () -> Unit,
    onSave: (FeedItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var feedType by remember { mutableStateOf(FeedType.fromRaw(initial?.feedType ?: FeedType.LACTATING.name)) }
    var stockText by remember { mutableStateOf(initial?.stockKg?.toString() ?: "100") }
    var dailyText by remember { mutableStateOf(initial?.dailyUsageKg?.toString() ?: "10") }
    var minText by remember { mutableStateOf(initial?.minThresholdKg?.toString() ?: "30") }
    var costText by remember { mutableStateOf(initial?.unitCost?.toString() ?: "20") }
    var supplier by remember { mutableStateOf(initial?.supplier ?: "") }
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
                text = if (initial == null) "إضافة علف للمخزون" else "تعديل بيانات العلف",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم العلف (مثال: مرضعات 18%) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeedType.entries.forEach { t ->
                    FilterChip(selected = feedType == t, onClick = { feedType = t }, label = { Text(t.labelAr) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it },
                    label = { Text("الكمية الحالية (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dailyText,
                    onValueChange = { dailyText = it },
                    label = { Text("الاستهلاك اليومي (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it },
                    label = { Text("حد التنبيه (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("سعر الكيلو (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = supplier,
                onValueChange = { supplier = it },
                label = { Text("المورّد / المصنع (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            errorMsg = "يرجى إدخال اسم العلف"
                            return@Button
                        }
                        onSave(
                            (initial ?: FeedItem()).copy(
                                name = name.trim(),
                                feedType = feedType.name,
                                stockKg = (stockText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                dailyUsageKg = (dailyText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                minThresholdKg = (minText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                unitCost = (costText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                supplier = supplier.trim(),
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) { Text("حفظ العلف") }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFormSheet(
    initial: HealthSchedule?,
    defaultDateMs: Long? = null,
    onDismiss: () -> Unit,
    onSave: (HealthSchedule) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var entryType by remember { mutableStateOf(ScheduleType.fromRaw(initial?.entryType ?: ScheduleType.VACCINE.name)) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var targetName by remember { mutableStateOf(initial?.targetName ?: "جميع الأمهات والذكور") }
    var dosage by remember { mutableStateOf(initial?.dosage ?: "0.5 سم تحت الجلد") }
    var dueDateMs by remember {
        mutableLongStateOf(
            initial?.dueDateMs?.takeIf { it > 0 }?.let { startOfDayMs(it) }
                ?: defaultDateMs?.takeIf { it > 0 }?.let { startOfDayMs(it) }
                ?: addDaysLocal(System.currentTimeMillis(), 3)
        )
    }
    var repeatText by remember { mutableStateOf((initial?.repeatDays ?: 180L).toString()) }
    var withdrawalText by remember { mutableStateOf((initial?.withdrawalDays ?: 14L).toString()) }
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
                text = if (initial == null) "إضافة تطعيم أو دواء" else "تعديل موعد الرعاية",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleType.entries.forEach { t ->
                    FilterChip(selected = entryType == t, onClick = { entryType = t }, label = { Text(t.labelAr) })
                }
            }

            if (entryType == ScheduleType.VACCINE) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    COMMON_VACCINES.forEach { v ->
                        FilterChip(selected = title == v, onClick = { title = v }, label = { Text(v) })
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("اسم التطعيم أو الدواء *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = targetName,
                onValueChange = { targetName = it },
                label = { Text("المستهدف (أم / بطارية / القطيع) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = dosage,
                onValueChange = { dosage = it },
                label = { Text("الجرعة وطريقة الإعطاء") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DatePickerField(
                label = "تاريخ الاستحقاق",
                selectedDateMs = dueDateMs,
                onDateSelected = { dueDateMs = it }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = repeatText,
                    onValueChange = { repeatText = it.filter(Char::isDigit) },
                    label = { Text("التكرار كل (يوم) • 0 مرة واحدة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = withdrawalText,
                    onValueChange = { withdrawalText = it.filter(Char::isDigit) },
                    label = { Text("فترة سحب اللحم (يوم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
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
                        if (title.isBlank() || targetName.isBlank()) {
                            errorMsg = "يرجى إدخال الاسم والجهة المستهدفة"
                            return@Button
                        }
                        onSave(
                            (initial ?: HealthSchedule()).copy(
                                entryType = entryType.name,
                                title = title.trim(),
                                targetName = targetName.trim(),
                                dosage = dosage.trim(),
                                dueDateMs = dueDateMs,
                                repeatDays = repeatText.toLongOrNull() ?: 0L,
                                withdrawalDays = withdrawalText.toLongOrNull() ?: 0L,
                                status = initial?.status ?: ScheduleStatus.PENDING.name,
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) { Text("حفظ الموعد") }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
    initial: FarmTransaction?,
    defaultType: TxType = TxType.SALE,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var txType by remember { mutableStateOf(TxType.fromRaw(initial?.txType ?: defaultType.name)) }
    val validCategories = TxCategory.forType(txType)
    var category by remember(txType) {
        mutableStateOf(
            initial?.category?.let { TxCategory.fromRaw(it) }?.takeIf { it in validCategories }
                ?: validCategories.first()
        )
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var partyName by remember { mutableStateOf(initial?.partyName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var qtyText by remember { mutableStateOf((initial?.quantity ?: 0L).toString()) }
    var weightText by remember { mutableStateOf((initial?.weightKg ?: 0.0).toString()) }
    var amountText by remember { mutableStateOf(if ((initial?.amount ?: 0.0) > 0) initial!!.amount.toString() else "") }
    var payStatus by remember { mutableStateOf(PaymentStatus.fromRaw(initial?.paymentStatus ?: PaymentStatus.PAID.name)) }
    var txDateMs by remember { mutableLongStateOf(initial?.txDateMs?.takeIf { it > 0 } ?: System.currentTimeMillis()) }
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
                text = if (initial == null) "تسجيل بيع أو مصروف" else "تعديل العملية المالية",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TxType.entries.forEach { t ->
                    FilterChip(selected = txType == t, onClick = { txType = t }, label = { Text(t.labelAr) })
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                validCategories.forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.labelAr) })
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (txType == TxType.SALE) "وصف البيع (مثال: بيع دفعة تسمين) *" else "وصف المصروف (مثال: شراء 4 شكاير علف) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("الإجمالي (ج.م) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("العدد (رأس)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("الوزن كجم") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = partyName,
                    onValueChange = { partyName = it },
                    label = { Text(if (txType == TxType.SALE) "اسم المشتري" else "المورّد") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentStatus.entries.forEach { p ->
                    FilterChip(selected = payStatus == p, onClick = { payStatus = p }, label = { Text(p.labelAr) })
                }
            }

            DatePickerField(label = "التاريخ", selectedDateMs = txDateMs, onDateSelected = { txDateMs = it })

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (title.isBlank() || amt == null || amt < 0.0) {
                            errorMsg = "يرجى إدخال الوصف والمبلغ الصحيح"
                            return@Button
                        }
                        onSave(
                            (initial ?: FarmTransaction()).copy(
                                txType = txType.name,
                                category = category.name,
                                title = title.trim(),
                                partyName = partyName.trim(),
                                phone = phone.trim(),
                                quantity = qtyText.toLongOrNull() ?: 0L,
                                weightKg = weightText.toDoubleOrNull() ?: 0.0,
                                amount = amt,
                                paymentStatus = payStatus.name,
                                txDateMs = txDateMs
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) { Text("حفظ العملية") }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmLogFormSheet(
    initial: FarmLog? = null,
    defaultType: FarmLogType = FarmLogType.CLIMATE,
    onDismiss: () -> Unit,
    onSave: (FarmLog) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var logType by remember { mutableStateOf(initial?.let { FarmLogType.fromRaw(it.logType) } ?: defaultType) }
    var title by remember {
        mutableStateOf(
            initial?.title ?: if (defaultType == FarmLogType.CLIMATE) "قياس حرارة العنبر" else ""
        )
    }
    var cageCode by remember { mutableStateOf(initial?.cageCode ?: "العنبر الرئيسي") }
    var tempText by remember { mutableStateOf((initial?.temperatureC ?: 24.0).toString()) }
    var humText by remember { mutableStateOf((initial?.humidityPct ?: 55.0).toInt().toString()) }
    var countText by remember { mutableStateOf((initial?.count?.takeIf { it > 0 } ?: 1L).toString()) }
    var logDateMs by remember { mutableLongStateOf(initial?.logDateMs?.takeIf { it > 0 } ?: System.currentTimeMillis()) }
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
                text = if (initial == null) "إضافة سجل يومي (حرارة / نفوق)" else "تعديل السجل اليومي",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FarmLogType.entries.forEach { t ->
                    FilterChip(
                        selected = logType == t,
                        onClick = {
                            logType = t
                            if (t == FarmLogType.CLIMATE && title.isBlank()) title = "قياس حرارة العنبر"
                            if (t == FarmLogType.MORTALITY && title == "قياس حرارة العنبر") title = ""
                        },
                        label = { Text(t.labelAr) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (logType == FarmLogType.MORTALITY) "سبب النفوق / الوصف *" else "عنوان السجل *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cageCode,
                onValueChange = { cageCode = it },
                label = { Text("العنبر أو البطارية") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DatePickerField(
                label = "تاريخ السجل",
                selectedDateMs = logDateMs,
                onDateSelected = { logDateMs = it }
            )

            if (logType == FarmLogType.CLIMATE) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it },
                        label = { Text("درجة الحرارة (°م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = humText,
                        onValueChange = { humText = it },
                        label = { Text("الرطوبة (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (logType == FarmLogType.MORTALITY) {
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter(Char::isDigit) },
                    label = { Text("العدد النافق") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                        if (title.isBlank()) {
                            errorMsg = "يرجى إدخال عنوان السجل أو سبب النفوق"
                            return@Button
                        }
                        onSave(
                            (initial ?: FarmLog()).copy(
                                logType = logType.name,
                                title = title.trim(),
                                cageCode = cageCode.trim(),
                                temperatureC = (tempText.toDoubleOrNull() ?: 24.0).coerceIn(-20.0, 70.0),
                                humidityPct = (humText.toDoubleOrNull() ?: 55.0).coerceIn(0.0, 100.0),
                                count = if (logType == FarmLogType.MORTALITY) (countText.toLongOrNull() ?: 1L) else 0L,
                                logDateMs = logDateMs,
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) { Text("حفظ السجل") }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    displayName: String,
    email: String,
    alertsCount: Int,
    onSendNotification: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "الحساب والتنبيهات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            FarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(displayName.ifBlank { "صاحب المزرعة" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (email.isNotBlank()) {
                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "جميع سجلاتك محفوظة ومرتبطة بهذا الحساب سحابياً",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = onSendNotification,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("إرسال إشعار بملخص التنبيهات ($alertsCount)")
            }

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("تسجيل الخروج")
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmSettingsSheet(
    initial: FarmSettings,
    onDismiss: () -> Unit,
    onSave: (FarmSettings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var palpationText by remember { mutableStateOf(initial.palpationDays.toString()) }
    var nestBoxText by remember { mutableStateOf(initial.nestBoxDays.toString()) }
    var gestationText by remember { mutableStateOf(initial.gestationDays.toString()) }
    var weaningText by remember { mutableStateOf(initial.weaningDays.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إعدادات أيام الدورة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = {
                        palpationText = PALPATION_DAYS.toString()
                        nestBoxText = NEST_BOX_DAYS.toString()
                        gestationText = GESTATION_DAYS.toString()
                        weaningText = WEANING_DAYS.toString()
                        errorMsg = null
                    }
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("الافتراضي")
                }
            }

            Text(
                text = "تُستخدم هذه الأيام لحساب مواعيد الجس والتحضير للولادة والولادة المتوقعة والفطام تلقائياً في السجلات الجديدة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = palpationText,
                onValueChange = { palpationText = it.filter(Char::isDigit) },
                label = { Text("أيام الجس بعد التلقيح (1 - 60)") },
                supportingText = { Text("الافتراضي: $PALPATION_DAYS يوم") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_palpation_input")
            )

            OutlinedTextField(
                value = nestBoxText,
                onValueChange = { nestBoxText = it.filter(Char::isDigit) },
                label = { Text("أيام التحضير وبيت الولادة (1 - 60)") },
                supportingText = { Text("الافتراضي: $NEST_BOX_DAYS يوم") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_nestbox_input")
            )

            OutlinedTextField(
                value = gestationText,
                onValueChange = { gestationText = it.filter(Char::isDigit) },
                label = { Text("أيام الحمل / الولادة المتوقعة (10 - 90)") },
                supportingText = { Text("الافتراضي: $GESTATION_DAYS يوم") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_gestation_input")
            )

            OutlinedTextField(
                value = weaningText,
                onValueChange = { weaningText = it.filter(Char::isDigit) },
                label = { Text("أيام الفطام بعد الولادة (10 - 120)") },
                supportingText = { Text("الافتراضي: $WEANING_DAYS يوم") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_weaning_input")
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                Button(
                    onClick = {
                        val palp = palpationText.toLongOrNull()
                        val nest = nestBoxText.toLongOrNull()
                        val gest = gestationText.toLongOrNull()
                        val wean = weaningText.toLongOrNull()
                        when {
                            palp == null || palp !in 1..60 ->
                                errorMsg = "أيام الجس يجب أن تكون بين 1 و 60 يوم"
                            nest == null || nest !in 1..60 ->
                                errorMsg = "أيام التحضير للولادة يجب أن تكون بين 1 و 60 يوم"
                            gest == null || gest !in 10..90 ->
                                errorMsg = "أيام الولادة المتوقعة يجب أن تكون بين 10 و 90 يوم"
                            wean == null || wean !in 10..120 ->
                                errorMsg = "أيام الفطام يجب أن تكون بين 10 و 120 يوم"
                            nest > gest ->
                                errorMsg = "أيام التحضير للولادة يجب ألا تتجاوز أيام الولادة المتوقعة"
                            palp >= nest ->
                                errorMsg = "أيام الجس يجب أن تكون أقل من أيام التحضير للولادة"
                            else -> onSave(
                                initial.copy(
                                    id = "farm",
                                    palpationDays = palp,
                                    nestBoxDays = nest,
                                    gestationDays = gest,
                                    weaningDays = wean
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("settings_save_button")
                ) { Text("حفظ الإعدادات") }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
