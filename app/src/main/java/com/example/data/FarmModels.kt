package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val DAY_MS = 86_400_000L
const val PALPATION_DAYS = 12L
const val NEST_BOX_DAYS = 27L
const val GESTATION_DAYS = 31L
const val WEANING_DAYS = 35L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RabbitSex(val labelAr: String) {
    FEMALE("أنثى / أم"),
    MALE("ذكر");

    companion object {
        fun fromRaw(raw: String): RabbitSex = entries.firstOrNull { it.name == raw } ?: FEMALE
    }
}

enum class ReproStatus(val labelAr: String) {
    READY("جاهزة للتلقيح"),
    MATED("ملقّحة"),
    PREGNANT("عشار / حامل"),
    NURSING("مرضعة"),
    RESTING("فترة راحة"),
    QUARANTINE("عزل صحي"),
    SOLD("مباعة");

    companion object {
        fun fromRaw(raw: String): ReproStatus = entries.firstOrNull { it.name == raw } ?: READY
        fun forSex(sex: RabbitSex): List<ReproStatus> =
            if (sex == RabbitSex.MALE) listOf(READY, RESTING, QUARANTINE, SOLD)
            else entries
    }

    fun labelForSex(sex: RabbitSex): String = when {
        sex == RabbitSex.MALE && this == READY -> "جاهز للتلقيح"
        sex == RabbitSex.MALE && this == SOLD -> "مباع"
        else -> labelAr
    }
}

enum class HealthStatus(val labelAr: String) {
    HEALTHY("سليم"),
    MONITOR("تحت الملاحظة"),
    SICK("مريض"),
    TREATING("قيد العلاج");

    companion object {
        fun fromRaw(raw: String): HealthStatus = entries.firstOrNull { it.name == raw } ?: HEALTHY
    }
}

enum class BirthStage(val labelAr: String) {
    MATED("بانتظار الجس"),
    CONFIRMED("عشار مؤكد"),
    BORN("تمت الولادة"),
    WEANED("تم الفطام"),
    FAILED("جس سلبي / لم يتم");

    companion object {
        fun fromRaw(raw: String): BirthStage = entries.firstOrNull { it.name == raw } ?: MATED
    }
}

enum class FeedType(val labelAr: String) {
    LACTATING("علف مرضعات"),
    GROWER("علف تسمين"),
    MAINTENANCE("علف بادي / صيانة"),
    HAY("دريس / برسيم"),
    SUPPLEMENT("إضافات وأملاح");

    companion object {
        fun fromRaw(raw: String): FeedType = entries.firstOrNull { it.name == raw } ?: LACTATING
    }
}

enum class ScheduleType(val labelAr: String) {
    VACCINE("تطعيم"),
    MEDICATION("دواء");

    companion object {
        fun fromRaw(raw: String): ScheduleType = entries.firstOrNull { it.name == raw } ?: VACCINE
    }
}

enum class ScheduleStatus(val labelAr: String) {
    PENDING("قادم / مطلوب"),
    DONE("تم التنفيذ"),
    SKIPPED("تم التأجيل");

    companion object {
        fun fromRaw(raw: String): ScheduleStatus = entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TxType(val labelAr: String) {
    SALE("بيع / إيراد"),
    EXPENSE("مصروف");

    companion object {
        fun fromRaw(raw: String): TxType = entries.firstOrNull { it.name == raw } ?: SALE
    }
}

enum class TxCategory(val labelAr: String, val forSale: Boolean) {
    MEAT("أرانب لحم", true),
    BREEDER("أمهات وذكور سلالة", true),
    KITS("مواليد / فطام", true),
    MANURE("سماد عضوي", true),
    FEED("أعلاف وتبن", false),
    MEDICINE("أدوية وعلاج", false),
    VACCINE("تحصينات وتطعيمات", false),
    UTILITIES("كهرباء ومياه", false),
    LABOR("عمالة", false),
    EQUIPMENT("بطاريات وصيانة", false),
    OTHER("أخرى", false);

    companion object {
        fun fromRaw(raw: String): TxCategory = entries.firstOrNull { it.name == raw } ?: OTHER
        fun forType(type: TxType): List<TxCategory> =
            if (type == TxType.SALE) listOf(MEAT, BREEDER, KITS, MANURE, OTHER)
            else listOf(FEED, MEDICINE, VACCINE, UTILITIES, LABOR, EQUIPMENT, OTHER)
    }
}

enum class PaymentStatus(val labelAr: String) {
    PAID("مدفوع"),
    PARTIAL("جزئي"),
    PENDING("آجل");

    companion object {
        fun fromRaw(raw: String): PaymentStatus = entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class FarmLogType(val labelAr: String) {
    CLIMATE("حرارة ورطوبة"),
    MORTALITY("سجل نفوق"),
    CHECK("ملاحظة عنبر");

    companion object {
        fun fromRaw(raw: String): FarmLogType = entries.firstOrNull { it.name == raw } ?: CLIMATE
    }
}

@Keep
@IgnoreExtraProperties
data class Rabbit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tagCode: String = "",
    val name: String = "",
    val breed: String = "",
    val sex: String = RabbitSex.FEMALE.name,
    val cageCode: String = "",
    val birthDateMs: Long = 0L,
    val weightKg: Double = 0.0,
    val reproStatus: String = ReproStatus.READY.name,
    val healthStatus: String = HealthStatus.HEALTHY.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BirthRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val motherTag: String = "",
    val fatherTag: String = "",
    val cageCode: String = "",
    val matingDateMs: Long = 0L,
    val palpationDateMs: Long = 0L,
    val nestBoxDateMs: Long = 0L,
    val expectedDateMs: Long = 0L,
    val actualBirthDateMs: Long? = null,
    val weaningDateMs: Long? = null,
    val stage: String = BirthStage.MATED.name,
    val bornAlive: Long = 0L,
    val bornDead: Long = 0L,
    val weanedCount: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val feedType: String = FeedType.LACTATING.name,
    val stockKg: Double = 0.0,
    val dailyUsageKg: Double = 0.0,
    val minThresholdKg: Double = 0.0,
    val unitCost: Double = 0.0,
    val supplier: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val daysRemaining: Double?
        get() = if (dailyUsageKg > 0.0) stockKg / dailyUsageKg else null

    val isLowStock: Boolean
        get() = stockKg <= minThresholdKg || (daysRemaining != null && daysRemaining!! <= 5.0)
}

@Keep
@IgnoreExtraProperties
data class HealthSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = ScheduleType.VACCINE.name,
    val title: String = "",
    val targetName: String = "",
    val dosage: String = "",
    val reason: String = "",
    val dueDateMs: Long = 0L,
    val repeatDays: Long = 0L,
    val withdrawalDays: Long = 0L,
    val status: String = ScheduleStatus.PENDING.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = TxType.SALE.name,
    val category: String = TxCategory.MEAT.name,
    val title: String = "",
    val partyName: String = "",
    val phone: String = "",
    val quantity: Long = 0L,
    val weightKg: Double = 0.0,
    val amount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val txDateMs: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val logType: String = FarmLogType.CLIMATE.name,
    val title: String = "",
    val cageCode: String = "",
    val temperatureC: Double = 24.0,
    val humidityPct: Double = 55.0,
    val count: Long = 0L,
    val logDateMs: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmSettings(
    @DocumentId val id: String = "farm",
    val userId: String = "",
    val palpationDays: Long = PALPATION_DAYS,
    val nestBoxDays: Long = NEST_BOX_DAYS,
    val gestationDays: Long = GESTATION_DAYS,
    val weaningDays: Long = WEANING_DAYS,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AlertSeverity { URGENT, WARNING, INFO }

data class FarmAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val severity: AlertSeverity,
    val targetTab: Int
)

val COMMON_BREEDS = listOf(
    "نيوزلندي أبيض",
    "كاليفورنيا",
    "شنشلا",
    "فلمنش جاينت",
    "ريكس",
    "بابيون",
    "بلدي محسن",
    "هجين لحم"
)

val COMMON_VACCINES = listOf(
    "التسمم الدموي الفيروسي (RHDV)",
    "التسمم الدموي البكتيري",
    "تحصين النفاخ والكوكسيديا",
    "علاج وقائي للجرب (إيفوماك)",
    "فيتامينات وأملاح AD3E"
)
