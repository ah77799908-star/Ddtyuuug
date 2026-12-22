package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertSeverity
import com.example.data.BirthRecord
import com.example.data.BirthStage
import com.example.data.DAY_MS
import com.example.data.FarmAlert
import com.example.data.FarmLog
import com.example.data.FarmLogType
import com.example.data.FarmRepository
import com.example.data.FarmSettings
import com.example.data.FarmTransaction
import com.example.data.FeedItem
import com.example.data.HealthSchedule
import com.example.data.HealthStatus
import com.example.data.PaymentStatus
import com.example.data.Rabbit
import com.example.data.RabbitSex
import com.example.data.ReproStatus
import com.example.data.ScheduleStatus
import com.example.data.ScheduleType
import com.example.data.TxType
import com.example.data.UiState
import com.example.util.daysFromToday
import com.example.util.formatNumber
import com.example.util.relativeDaysAr
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FarmSnapshot(
    val rabbits: List<Rabbit> = emptyList(),
    val births: List<BirthRecord> = emptyList(),
    val feeds: List<FeedItem> = emptyList(),
    val schedules: List<HealthSchedule> = emptyList(),
    val transactions: List<FarmTransaction> = emptyList(),
    val logs: List<FarmLog> = emptyList(),
    val settings: FarmSettings = FarmSettings()
) {
    val activeRabbits: List<Rabbit>
        get() = rabbits.filter { it.reproStatus != ReproStatus.SOLD.name }

    val mothersCount: Int
        get() = activeRabbits.count { it.sex == RabbitSex.FEMALE.name }

    val bucksCount: Int
        get() = activeRabbits.count { it.sex == RabbitSex.MALE.name }

    val pregnantOrNursingCount: Int
        get() = activeRabbits.count {
            it.reproStatus == ReproStatus.PREGNANT.name || it.reproStatus == ReproStatus.NURSING.name
        }

    val sickCount: Int
        get() = activeRabbits.count {
            it.healthStatus == HealthStatus.SICK.name || it.healthStatus == HealthStatus.TREATING.name
        }

    val totalBornAlive: Long
        get() = births.sumOf { it.bornAlive }

    val totalWeaned: Long
        get() = births.sumOf { it.weanedCount }

    val totalFeedStockKg: Double
        get() = feeds.sumOf { it.stockKg }

    val minFeedDaysRemaining: Double?
        get() = feeds.mapNotNull { it.daysRemaining }.minOrNull()

    val lowStockFeedsCount: Int
        get() = feeds.count { it.isLowStock }

    val pendingSchedules: List<HealthSchedule>
        get() = schedules.filter { it.status == ScheduleStatus.PENDING.name }
            .sortedBy { it.dueDateMs }

    val overdueSchedulesCount: Int
        get() = pendingSchedules.count { daysFromToday(it.dueDateMs) < 0 }

    val totalSales: Double
        get() = transactions.filter { it.txType == TxType.SALE.name }.sumOf { it.amount }

    val totalExpenses: Double
        get() = transactions.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amount }

    val netProfit: Double
        get() = totalSales - totalExpenses

    val pendingSalesAmount: Double
        get() = transactions
            .filter { it.txType == TxType.SALE.name && it.paymentStatus != PaymentStatus.PAID.name }
            .sumOf { it.amount }

    val totalMortalityCount: Long
        get() = logs.filter { it.logType == FarmLogType.MORTALITY.name }.sumOf { it.count }

    val latestClimateLog: FarmLog?
        get() = logs.filter { it.logType == FarmLogType.CLIMATE.name }
            .maxByOrNull { it.logDateMs }

    val alerts: List<FarmAlert>
        get() {
            val result = mutableListOf<FarmAlert>()
            val now = System.currentTimeMillis()

            // 1. Overdue & upcoming vaccines / medications (next 7 days)
            pendingSchedules.forEach { item ->
                val diff = daysFromToday(item.dueDateMs)
                if (diff <= 7) {
                    val isVac = item.entryType == ScheduleType.VACCINE.name
                    val severity = when {
                        diff < 0 -> AlertSeverity.URGENT
                        diff <= 1 -> AlertSeverity.WARNING
                        else -> AlertSeverity.INFO
                    }
                    result += FarmAlert(
                        id = "sch_${item.id}",
                        title = "${if (isVac) "تطعيم" else "دواء"}: ${item.title}",
                        subtitle = "${item.targetName} • ${relativeDaysAr(item.dueDateMs)}",
                        severity = severity,
                        targetTab = 3
                    )
                }
            }

            // 2. Upcoming palpations, nest boxes, and expected births
            births.forEach { b ->
                when (BirthStage.fromRaw(b.stage)) {
                    BirthStage.MATED -> {
                        val diff = daysFromToday(b.palpationDateMs)
                        if (diff <= 2) {
                            result += FarmAlert(
                                id = "palp_${b.id}",
                                title = "موعد جس الأم ${b.motherTag}",
                                subtitle = "بطارية ${b.cageCode} • ${relativeDaysAr(b.palpationDateMs)}",
                                severity = if (diff <= 0) AlertSeverity.WARNING else AlertSeverity.INFO,
                                targetTab = 2
                            )
                        }
                    }
                    BirthStage.CONFIRMED -> {
                        val nestDiff = daysFromToday(b.nestBoxDateMs)
                        val birthDiff = daysFromToday(b.expectedDateMs)
                        if (birthDiff <= 4) {
                            result += FarmAlert(
                                id = "birth_${b.id}",
                                title = "ولادة قريبة للأم ${b.motherTag}",
                                subtitle = "بطارية ${b.cageCode} • ${relativeDaysAr(b.expectedDateMs)}",
                                severity = if (birthDiff <= 1) AlertSeverity.URGENT else AlertSeverity.WARNING,
                                targetTab = 2
                            )
                        } else if (nestDiff <= 2) {
                            result += FarmAlert(
                                id = "nest_${b.id}",
                                title = "تجهيز بيت الولادة للأم ${b.motherTag}",
                                subtitle = "بطارية ${b.cageCode} • ${relativeDaysAr(b.nestBoxDateMs)}",
                                severity = AlertSeverity.INFO,
                                targetTab = 2
                            )
                        }
                    }
                    BirthStage.BORN -> {
                        val actual = b.actualBirthDateMs ?: b.expectedDateMs
                        val weanTarget = actual + settings.weaningDays * DAY_MS
                        val weanDiff = daysFromToday(weanTarget)
                        if (weanDiff <= 3 && b.weanedCount == 0L) {
                            result += FarmAlert(
                                id = "wean_${b.id}",
                                title = "موعد فطام مواليد ${b.motherTag}",
                                subtitle = "${b.bornAlive} مولود • ${relativeDaysAr(weanTarget)}",
                                severity = if (weanDiff <= 0) AlertSeverity.WARNING else AlertSeverity.INFO,
                                targetTab = 2
                            )
                        }
                    }
                    else -> Unit
                }
            }

            // 3. Low stock feed
            feeds.filter { it.isLowStock }.forEach { f ->
                val daysText = f.daysRemaining?.let { "يكفي ${formatNumber(it, 0)} يوم" } ?: "أقل من الحد الأدنى"
                result += FarmAlert(
                    id = "feed_${f.id}",
                    title = "نقص مخزون: ${f.name}",
                    subtitle = "المتبقي ${formatNumber(f.stockKg, 1)} كجم • $daysText",
                    severity = if (f.stockKg <= 0.0 || (f.daysRemaining ?: 99.0) <= 2.0) AlertSeverity.URGENT else AlertSeverity.WARNING,
                    targetTab = 3
                )
            }

            // 4. Sick mothers/rabbits
            activeRabbits.filter {
                it.healthStatus == HealthStatus.SICK.name || it.healthStatus == HealthStatus.TREATING.name
            }.take(3).forEach { r ->
                result += FarmAlert(
                    id = "sick_${r.id}",
                    title = "متابعة صحية: ${r.name} (${r.tagCode})",
                    subtitle = "بطارية ${r.cageCode} • ${HealthStatus.fromRaw(r.healthStatus).labelAr}",
                    severity = if (r.healthStatus == HealthStatus.SICK.name) AlertSeverity.URGENT else AlertSeverity.WARNING,
                    targetTab = 1
                )
            }

            // 5. Heat stress alert
            latestClimateLog?.let { log ->
                if (log.temperatureC >= 28.0 && (now - log.logDateMs) <= 2 * DAY_MS) {
                    result += FarmAlert(
                        id = "heat_${log.id}",
                        title = "تحذير إجهاد حراري (${formatNumber(log.temperatureC, 1)}°م)",
                        subtitle = "${log.cageCode.ifBlank { "العنبر" }} • شغّل التهوية والمياه الباردة",
                        severity = if (log.temperatureC >= 31.0) AlertSeverity.URGENT else AlertSeverity.WARNING,
                        targetTab = 3
                    )
                }
            }

            return result.sortedBy { it.severity.ordinal }
        }
}

sealed interface FarmEvent {
    data class Message(val text: String, val isError: Boolean = false) : FarmEvent
}

class FarmViewModel(
    private val repository: FarmRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<FarmEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<UiState<FarmSnapshot>> = combine(
        repository.observeRabbits(currentUserId),
        repository.observeBirths(currentUserId),
        repository.observeFeeds(currentUserId),
        repository.observeHealthSchedules(currentUserId),
        repository.observeTransactions(currentUserId),
        repository.observeFarmLogs(currentUserId),
        repository.observeFarmSettings(currentUserId)
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        FarmSnapshot(
            rabbits = (values[0] as List<Rabbit>).sortedByDescending { it.createdAt?.seconds ?: 0L },
            births = (values[1] as List<BirthRecord>).sortedByDescending { it.matingDateMs },
            feeds = (values[2] as List<FeedItem>).sortedBy { it.daysRemaining ?: Double.MAX_VALUE },
            schedules = (values[3] as List<HealthSchedule>).sortedWith(
                compareBy<HealthSchedule> {
                    if (it.status == ScheduleStatus.PENDING.name) 0 else 1
                }.thenBy { it.dueDateMs }
            ),
            transactions = (values[4] as List<FarmTransaction>).sortedByDescending { it.txDateMs },
            logs = (values[5] as List<FarmLog>).sortedByDescending { it.logDateMs },
            settings = values[6] as FarmSettings
        )
    }
        .map<FarmSnapshot, UiState<FarmSnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing farm data", rootError)
            emit(UiState.Error(rootError.message ?: "تعذر تحميل بيانات المزرعة، تحقق من الاتصال"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private fun runMutation(successMessage: String, action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val result = action()
            result.fold(
                onSuccess = { _events.tryEmit(FarmEvent.Message(successMessage, isError = false)) },
                onFailure = { err ->
                    _events.tryEmit(
                        FarmEvent.Message(
                            err.localizedMessage ?: "حدث خطأ أثناء الحفظ، حاول مرة أخرى",
                            isError = true
                        )
                    )
                }
            )
        }
    }

    fun saveRabbit(rabbit: Rabbit) = runMutation(
        if (rabbit.id.isBlank()) "تمت إضافة الأرنب بنجاح" else "تم تحديث بيانات الأرنب"
    ) { repository.saveRabbit(rabbit) }

    fun deleteRabbit(id: String) = runMutation("تم حذف السجل") { repository.deleteRabbit(id) }

    fun saveBirth(record: BirthRecord, settings: FarmSettings) = runMutation(
        if (record.id.isBlank()) "تم تسجيل التلقيح وحساب مواعيد الولادة تلقائياً" else "تم تحديث سجل الولادة"
    ) { repository.saveBirth(record, settings) }

    fun saveFarmSettings(settings: FarmSettings) = runMutation(
        "تم حفظ إعدادات أيام الجس والولادة والفطام"
    ) { repository.saveFarmSettings(settings) }

    fun updateBirthStage(
        id: String,
        stage: BirthStage,
        bornAlive: Long? = null,
        bornDead: Long? = null,
        weanedCount: Long? = null,
        actualBirthDateMs: Long? = null,
        weaningDateMs: Long? = null
    ) = runMutation("تم تحديث المرحلة إلى: ${stage.labelAr}") {
        repository.updateBirthStage(id, stage, bornAlive, bornDead, weanedCount, actualBirthDateMs, weaningDateMs)
    }

    fun deleteBirth(id: String) = runMutation("تم حذف سجل الولادة") { repository.deleteBirth(id) }

    fun saveFeed(feed: FeedItem) = runMutation(
        if (feed.id.isBlank()) "تمت إضافة العلف إلى المخزون" else "تم تحديث بيانات العلف"
    ) { repository.saveFeed(feed) }

    fun adjustFeedStock(id: String, newStockKg: Double) = runMutation("تم تحديث الكمية") {
        repository.adjustFeedStock(id, newStockKg)
    }

    fun deleteFeed(id: String) = runMutation("تم حذف العلف") { repository.deleteFeed(id) }

    fun saveHealthSchedule(item: HealthSchedule) = runMutation(
        if (item.id.isBlank()) "تمت إضافة الموعد إلى جدول الرعاية" else "تم تحديث الموعد"
    ) { repository.saveHealthSchedule(item) }

    fun completeHealthSchedule(item: HealthSchedule) = runMutation(
        if (item.repeatDays > 0) "تم التنفيذ وجدولة الجرعة القادمة تلقائياً" else "تم تسجيل التنفيذ"
    ) { repository.completeHealthSchedule(item) }

    fun deleteHealthSchedule(id: String) = runMutation("تم حذف الموعد") {
        repository.deleteHealthSchedule(id)
    }

    fun saveTransaction(tx: FarmTransaction) = runMutation(
        if (tx.txType == TxType.SALE.name) "تم تسجيل عملية البيع" else "تم تسجيل المصروف"
    ) { repository.saveTransaction(tx) }

    fun markTransactionPaid(id: String) = runMutation("تم تأكيد التحصيل") {
        repository.markTransactionPaid(id)
    }

    fun deleteTransaction(id: String) = runMutation("تم حذف العملية") {
        repository.deleteTransaction(id)
    }

    fun saveFarmLog(log: FarmLog) = runMutation("تم حفظ السجل اليومي") {
        repository.saveFarmLog(log)
    }

    fun deleteFarmLog(id: String) = runMutation("تم حذف السجل") {
        repository.deleteFarmLog(id)
    }

    private companion object {
        const val TAG = "FarmViewModel"
    }
}
