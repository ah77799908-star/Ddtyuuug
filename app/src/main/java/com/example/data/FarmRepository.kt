package com.example.data

import android.content.Context
import com.example.R
import com.example.util.addDaysLocal
import com.example.util.startOfDayMs
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FarmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً")

    private fun userCol(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private inline fun <reified T : Any> observeCollection(
        userId: String,
        collectionName: String
    ): Flow<List<T>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/$collectionName"
        emitAll(
            userCol(uid, collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRabbits(userId: String): Flow<List<Rabbit>> =
        observeCollection(userId, "rabbits")

    fun observeBirths(userId: String): Flow<List<BirthRecord>> =
        observeCollection(userId, "births")

    fun observeFeeds(userId: String): Flow<List<FeedItem>> =
        observeCollection(userId, "feeds")

    fun observeHealthSchedules(userId: String): Flow<List<HealthSchedule>> =
        observeCollection(userId, "medications")

    fun observeTransactions(userId: String): Flow<List<FarmTransaction>> =
        observeCollection(userId, "transactions")

    fun observeFarmLogs(userId: String): Flow<List<FarmLog>> =
        observeCollection(userId, "farmLogs")

    fun observeFarmSettings(userId: String): Flow<FarmSettings> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/settings/farm"
        emitAll(
            userCol(uid, "settings").document("farm")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FarmSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: FarmSettings()
                    } else {
                        FarmSettings(createdAt = null)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(FarmSettings(createdAt = null))
                }
        )
    }

    suspend fun saveFarmSettings(settings: FarmSettings): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val isCreate = settings.createdAt == null
        return executeWrite(
            if (isCreate) OperationType.CREATE else OperationType.UPDATE,
            "users/$uidPreview/settings/farm"
        ) { uid ->
            val fields = mutableMapOf<String, Any?>(
                "palpationDays" to settings.palpationDays.coerceIn(1L, 60L),
                "nestBoxDays" to settings.nestBoxDays.coerceIn(1L, 60L),
                "gestationDays" to settings.gestationDays.coerceIn(10L, 90L),
                "weaningDays" to settings.weaningDays.coerceIn(10L, 120L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = userCol(uid, "settings").document("farm")
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields.clean()).await()
            } else {
                docRef.update(fields.clean()).await()
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.clean(): Map<String, Any> =
        filterValues { it != null } as Map<String, Any>

    private suspend fun executeWrite(
        op: OperationType,
        path: String,
        block: suspend (String) -> Unit
    ): Result<Unit> = try {
        val uid = requireUserId()
        block(uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    // --- Rabbits ---
    suspend fun saveRabbit(rabbit: Rabbit): Result<Unit> {
        val isCreate = rabbit.id.isBlank()
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = if (isCreate) "users/$uidPreview/rabbits" else "users/$uidPreview/rabbits/${rabbit.id}"
        return executeWrite(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) { uid ->
            val tag = rabbit.tagCode.trim().take(40)
            val name = rabbit.name.trim().take(80)
            val breed = rabbit.breed.trim().take(80)
            val cage = rabbit.cageCode.trim().take(40)
            require(tag.isNotEmpty() && name.isNotEmpty() && breed.isNotEmpty() && cage.isNotEmpty()) {
                "يرجى تعبئة الرقم والسلالة والاسم والبطارية"
            }
            val notesClean = rabbit.notes.trim().take(600).ifEmpty { null }
            val fields = mutableMapOf<String, Any?>(
                "tagCode" to tag,
                "name" to name,
                "breed" to breed,
                "sex" to RabbitSex.fromRaw(rabbit.sex).name,
                "cageCode" to cage,
                "birthDateMs" to rabbit.birthDateMs.coerceIn(0L, 4102444800000L),
                "weightKg" to rabbit.weightKg.coerceIn(0.0, 25.0),
                "reproStatus" to ReproStatus.fromRaw(rabbit.reproStatus).name,
                "healthStatus" to HealthStatus.fromRaw(rabbit.healthStatus).name,
                "notes" to notesClean,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                userCol(uid, "rabbits").document().set(fields.clean()).await()
            } else {
                userCol(uid, "rabbits").document(rabbit.id).update(fields.clean()).await()
            }
        }
    }

    suspend fun deleteRabbit(id: String): Result<Unit> =
        executeWrite(OperationType.DELETE, "users/${auth.currentUser?.uid}/rabbits/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "rabbits").document(id).delete().await()
        }

    // --- Births ---
    suspend fun saveBirth(
        record: BirthRecord,
        settings: FarmSettings = FarmSettings()
    ): Result<Unit> {
        val isCreate = record.id.isBlank()
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = if (isCreate) "users/$uidPreview/births" else "users/$uidPreview/births/${record.id}"
        return executeWrite(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) { uid ->
            val motherTag = record.motherTag.trim().take(60)
            val fatherTag = record.fatherTag.trim().take(60)
            val cage = record.cageCode.trim().take(40)
            require(motherTag.isNotEmpty() && cage.isNotEmpty()) {
                "يرجى تحديد رقم الأم والبطارية"
            }
            val mating = record.matingDateMs.coerceIn(0L, 4102444800000L)
            val palpDays = settings.palpationDays.coerceIn(1L, 60L)
            val nestDays = settings.nestBoxDays.coerceIn(1L, 60L)
            val gestDays = settings.gestationDays.coerceIn(10L, 90L)
            val notesClean = record.notes.trim().take(600).ifEmpty { null }
            val fields = mutableMapOf<String, Any?>(
                "motherTag" to motherTag,
                "fatherTag" to fatherTag,
                "cageCode" to cage,
                "matingDateMs" to mating,
                "palpationDateMs" to (mating + palpDays * DAY_MS),
                "nestBoxDateMs" to (mating + nestDays * DAY_MS),
                "expectedDateMs" to (mating + gestDays * DAY_MS),
                "actualBirthDateMs" to record.actualBirthDateMs?.coerceIn(0L, 4102444800000L),
                "weaningDateMs" to record.weaningDateMs?.coerceIn(0L, 4102444800000L),
                "stage" to BirthStage.fromRaw(record.stage).name,
                "bornAlive" to record.bornAlive.coerceIn(0L, 40L),
                "bornDead" to record.bornDead.coerceIn(0L, 40L),
                "weanedCount" to record.weanedCount.coerceIn(0L, 40L),
                "notes" to notesClean,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                userCol(uid, "births").document().set(fields.clean()).await()
            } else {
                userCol(uid, "births").document(record.id).update(fields.clean()).await()
            }
        }
    }

    suspend fun updateBirthStage(
        id: String,
        stage: BirthStage,
        bornAlive: Long? = null,
        bornDead: Long? = null,
        weanedCount: Long? = null,
        actualBirthDateMs: Long? = null,
        weaningDateMs: Long? = null
    ): Result<Unit> = executeWrite(
        OperationType.UPDATE,
        "users/${auth.currentUser?.uid}/births/$id"
    ) { uid ->
        require(id.isNotBlank())
        val map = mutableMapOf<String, Any?>(
            "stage" to stage.name,
            "bornAlive" to bornAlive?.coerceIn(0L, 40L),
            "bornDead" to bornDead?.coerceIn(0L, 40L),
            "weanedCount" to weanedCount?.coerceIn(0L, 40L),
            "actualBirthDateMs" to actualBirthDateMs?.coerceIn(0L, 4102444800000L),
            "weaningDateMs" to weaningDateMs?.coerceIn(0L, 4102444800000L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        userCol(uid, "births").document(id).update(map.clean()).await()
    }

    suspend fun deleteBirth(id: String): Result<Unit> =
        executeWrite(OperationType.DELETE, "users/${auth.currentUser?.uid}/births/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "births").document(id).delete().await()
        }

    // --- Feeds ---
    suspend fun saveFeed(feed: FeedItem): Result<Unit> {
        val isCreate = feed.id.isBlank()
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = if (isCreate) "users/$uidPreview/feeds" else "users/$uidPreview/feeds/${feed.id}"
        return executeWrite(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) { uid ->
            val name = feed.name.trim().take(100)
            require(name.isNotEmpty()) { "يرجى إدخال اسم العلف" }
            val fields = mutableMapOf<String, Any?>(
                "name" to name,
                "feedType" to FeedType.fromRaw(feed.feedType).name,
                "stockKg" to feed.stockKg.coerceIn(0.0, 100000.0),
                "dailyUsageKg" to feed.dailyUsageKg.coerceIn(0.0, 10000.0),
                "minThresholdKg" to feed.minThresholdKg.coerceIn(0.0, 100000.0),
                "unitCost" to feed.unitCost.coerceIn(0.0, 100000.0),
                "supplier" to feed.supplier.trim().take(100).ifEmpty { null },
                "notes" to feed.notes.trim().take(500).ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                userCol(uid, "feeds").document().set(fields.clean()).await()
            } else {
                userCol(uid, "feeds").document(feed.id).update(fields.clean()).await()
            }
        }
    }

    suspend fun adjustFeedStock(id: String, newStockKg: Double): Result<Unit> =
        executeWrite(OperationType.UPDATE, "users/${auth.currentUser?.uid}/feeds/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "feeds").document(id).update(
                mapOf(
                    "stockKg" to newStockKg.coerceIn(0.0, 100000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteFeed(id: String): Result<Unit> =
        executeWrite(OperationType.DELETE, "users/${auth.currentUser?.uid}/feeds/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "feeds").document(id).delete().await()
        }

    // --- Health Schedules (Medications & Vaccines) ---
    suspend fun saveHealthSchedule(item: HealthSchedule): Result<Unit> {
        val isCreate = item.id.isBlank()
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = if (isCreate) "users/$uidPreview/medications" else "users/$uidPreview/medications/${item.id}"
        return executeWrite(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) { uid ->
            val title = item.title.trim().take(120)
            val target = item.targetName.trim().take(100)
            require(title.isNotEmpty() && target.isNotEmpty()) { "يرجى إدخال الاسم والجهة المستهدفة" }
            val fields = mutableMapOf<String, Any?>(
                "entryType" to ScheduleType.fromRaw(item.entryType).name,
                "title" to title,
                "targetName" to target,
                "dosage" to item.dosage.trim().take(100),
                "reason" to item.reason.trim().take(200).ifEmpty { null },
                "dueDateMs" to startOfDayMs(item.dueDateMs.coerceIn(0L, 4102444800000L)),
                "repeatDays" to item.repeatDays.coerceIn(0L, 1095L),
                "withdrawalDays" to item.withdrawalDays.coerceIn(0L, 180L),
                "status" to ScheduleStatus.fromRaw(item.status).name,
                "notes" to item.notes.trim().take(600).ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                userCol(uid, "medications").document().set(fields.clean()).await()
            } else {
                userCol(uid, "medications").document(item.id).update(fields.clean()).await()
            }
        }
    }

    suspend fun completeHealthSchedule(item: HealthSchedule): Result<Unit> =
        executeWrite(OperationType.UPDATE, "users/${auth.currentUser?.uid}/medications/${item.id}") { uid ->
            require(item.id.isNotBlank())
            userCol(uid, "medications").document(item.id).update(
                mapOf(
                    "status" to ScheduleStatus.DONE.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Auto-schedule next dose/booster if repeatDays > 0 using DST-safe local days
            if (item.repeatDays > 0L) {
                val baseDayStart = maxOf(
                    startOfDayMs(item.dueDateMs),
                    startOfDayMs(System.currentTimeMillis())
                )
                val nextDueMs = addDaysLocal(baseDayStart, item.repeatDays.coerceIn(1L, 1095L).toInt())
                val nextPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "entryType" to ScheduleType.fromRaw(item.entryType).name,
                    "title" to item.title.trim().take(120),
                    "targetName" to item.targetName.trim().take(100),
                    "dosage" to item.dosage.trim().take(100),
                    "reason" to item.reason.trim().take(200).ifEmpty { null },
                    "dueDateMs" to nextDueMs.coerceIn(0L, 4102444800000L),
                    "repeatDays" to item.repeatDays.coerceIn(0L, 1095L),
                    "withdrawalDays" to item.withdrawalDays.coerceIn(0L, 180L),
                    "status" to ScheduleStatus.PENDING.name,
                    "notes" to item.notes.trim().take(600).ifEmpty { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userCol(uid, "medications").document().set(nextPayload.clean()).await()
            }
        }

    suspend fun deleteHealthSchedule(id: String): Result<Unit> =
        executeWrite(OperationType.DELETE, "users/${auth.currentUser?.uid}/medications/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "medications").document(id).delete().await()
        }

    // --- Transactions (Sales & Expenses) ---
    suspend fun saveTransaction(tx: FarmTransaction): Result<Unit> {
        val isCreate = tx.id.isBlank()
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = if (isCreate) "users/$uidPreview/transactions" else "users/$uidPreview/transactions/${tx.id}"
        return executeWrite(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) { uid ->
            val title = tx.title.trim().take(120)
            require(title.isNotEmpty()) { "يرجى إدخال وصف العملية" }
            val fields = mutableMapOf<String, Any?>(
                "txType" to TxType.fromRaw(tx.txType).name,
                "category" to TxCategory.fromRaw(tx.category).name,
                "title" to title,
                "partyName" to tx.partyName.trim().take(100).ifEmpty { null },
                "phone" to tx.phone.trim().take(40).ifEmpty { null },
                "quantity" to tx.quantity.coerceIn(0L, 100000L),
                "weightKg" to tx.weightKg.coerceIn(0.0, 100000.0),
                "amount" to tx.amount.coerceIn(0.0, 100000000.0),
                "paymentStatus" to PaymentStatus.fromRaw(tx.paymentStatus).name,
                "txDateMs" to tx.txDateMs.coerceIn(0L, 4102444800000L),
                "notes" to tx.notes.trim().take(600).ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                userCol(uid, "transactions").document().set(fields.clean()).await()
            } else {
                userCol(uid, "transactions").document(tx.id).update(fields.clean()).await()
            }
        }
    }

    suspend fun markTransactionPaid(id: String): Result<Unit> =
        executeWrite(OperationType.UPDATE, "users/${auth.currentUser?.uid}/transactions/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "transactions").document(id).update(
                mapOf(
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteTransaction(id: String): Result<Unit> =
        executeWrite(OperationType.DELETE, "users/${auth.currentUser?.uid}/transactions/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "transactions").document(id).delete().await()
        }

    // --- Farm Logs (Climate & Mortality) ---
    suspend fun saveFarmLog(log: FarmLog): Result<Unit> {
        val isCreate = log.id.isBlank()
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = if (isCreate) "users/$uidPreview/farmLogs" else "users/$uidPreview/farmLogs/${log.id}"
        return executeWrite(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) { uid ->
            val title = log.title.trim().take(120)
            require(title.isNotEmpty()) { "يرجى إدخال عنوان السجل" }
            val fields = mutableMapOf<String, Any?>(
                "logType" to FarmLogType.fromRaw(log.logType).name,
                "title" to title,
                "cageCode" to log.cageCode.trim().take(40).ifEmpty { null },
                "temperatureC" to log.temperatureC.coerceIn(-20.0, 70.0),
                "humidityPct" to log.humidityPct.coerceIn(0.0, 100.0),
                "count" to log.count.coerceIn(0L, 10000L),
                "logDateMs" to log.logDateMs.coerceIn(0L, 4102444800000L),
                "notes" to log.notes.trim().take(600).ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                userCol(uid, "farmLogs").document().set(fields.clean()).await()
            } else {
                userCol(uid, "farmLogs").document(log.id).update(fields.clean()).await()
            }
        }
    }

    suspend fun deleteFarmLog(id: String): Result<Unit> =
        executeWrite(OperationType.DELETE, "users/${auth.currentUser?.uid}/farmLogs/$id") { uid ->
            require(id.isNotBlank())
            userCol(uid, "farmLogs").document(id).delete().await()
        }
}
