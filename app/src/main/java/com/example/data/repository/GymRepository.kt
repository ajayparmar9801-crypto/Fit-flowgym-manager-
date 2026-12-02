package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AlertType
import com.example.data.model.GymAccount
import com.example.data.model.GymMember
import com.example.data.model.GymNotification
import com.example.data.model.MealItem
import com.example.data.model.MemberStatus
import com.example.data.model.NutritionPlan
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PaymentTransaction
import com.example.data.model.TxStatus
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutRoutine
import com.example.data.model.formatCurrency
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GymRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeGymAccount(userId: String): Flow<GymAccount?> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(GymAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeMembers(userId: String): Flow<List<GymMember>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/members"
        emitAll(
            db.collection("users").document(userId).collection("members")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(GymMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeTransactions(userId: String): Flow<List<PaymentTransaction>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeWorkoutRoutines(userId: String): Flow<List<WorkoutRoutine>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/workoutRoutines"
        emitAll(
            db.collection("users").document(userId).collection("workoutRoutines")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(WorkoutRoutine::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeNutritionPlans(userId: String): Flow<List<NutritionPlan>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/nutritionPlans"
        emitAll(
            db.collection("users").document(userId).collection("nutritionPlans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(NutritionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeNotifications(userId: String): Flow<List<GymNotification>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(GymNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    suspend fun ensureGymAccountInitialized(user: FirebaseUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val ownerName = user.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Gym Owner"
                val ownerEmail = user.email?.takeIf { it.length >= 3 }?.take(120) ?: "owner@ironpulse.fit"
                val payload = mapOf(
                    "userId" to uid,
                    "gymName" to "IronPulse Studio",
                    "ownerName" to ownerName,
                    "ownerEmail" to ownerEmail,
                    "currencySymbol" to "$",
                    "autoBillingReminders" to true,
                    "autoExpiryEmails" to true,
                    "ownerTransactionAlerts" to true,
                    "monthlyTargetCents" to 500000L,
                    "gymCapacity" to 50L,
                    "upiId" to "",
                    "googleSheetId" to "",
                    "googleSheetUrl" to "",
                    "supabaseSyncedAtMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGymAccountSettings(
        gymName: String,
        ownerName: String,
        ownerEmail: String,
        currencySymbol: String,
        monthlyTargetCents: Long,
        gymCapacity: Long,
        upiId: String,
        autoBillingReminders: Boolean,
        autoExpiryEmails: Boolean,
        ownerTransactionAlerts: Boolean
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanGymName = gymName.trim().take(80)
            val cleanOwnerName = ownerName.trim().take(80)
            val cleanEmail = ownerEmail.trim().take(120)
            val cleanCurrency = currencySymbol.trim().ifEmpty { "$" }.take(6)
            require(cleanGymName.isNotEmpty()) { "Gym name is required." }
            require(cleanOwnerName.isNotEmpty()) { "Owner name is required." }
            require(cleanEmail.length >= 3) { "Valid owner email is required." }

            db.collection("users").document(uid).update(
                mapOf(
                    "gymName" to cleanGymName,
                    "ownerName" to cleanOwnerName,
                    "ownerEmail" to cleanEmail,
                    "currencySymbol" to cleanCurrency,
                    "monthlyTargetCents" to monthlyTargetCents.coerceIn(0L, 1_000_000_000L),
                    "gymCapacity" to gymCapacity.coerceIn(1L, 5000L),
                    "upiId" to upiId.trim().take(80),
                    "autoBillingReminders" to autoBillingReminders,
                    "autoExpiryEmails" to autoExpiryEmails,
                    "ownerTransactionAlerts" to ownerTransactionAlerts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMember(member: GymMember): Result<String> {
        var docPath = "users/unknown/members"
        return try {
            val uid = requireUserId()
            val cleanName = member.fullName.trim().take(80)
            val cleanEmail = member.email.trim().take(120)
            require(cleanName.length >= 2) { "Member name must be at least 2 characters." }
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) { "Enter a valid member email." }

            val colRef = db.collection("users").document(uid).collection("members")
            val isNew = member.id.isBlank()
            val docRef = if (isNew) colRef.document() else colRef.document(member.id)
            docPath = docRef.path

            val cleanPhone = member.phone.trim().take(30)
            val cleanPlan = member.planName.trim().ifEmpty { "Elite AI Pro" }.take(60)
            val cleanGoal = member.fitnessGoal.trim().ifEmpty { "Strength" }.take(60)
            val cleanNotes = member.notes.trim().take(400)
            val cleanFollowUp = member.lastFollowUpSummary.trim().take(200)
            val safeFee = member.monthlyFeeCents.coerceIn(0L, 10_000_000L)
            val safeWorkouts = member.workoutsCompleted.coerceIn(0L, 10_000L)
            val safeWeeklyGoal = member.weeklyGoal.coerceIn(1L, 14L)
            val safeProgress = member.progressPercent.coerceIn(0L, 100L)
            val safeWeight = member.weightKg.coerceIn(20.0, 400.0)
            val nowMs = System.currentTimeMillis()
            val defaultExpiry = if (member.expiryEpochMs > 0L) member.expiryEpochMs else nowMs + 30L * 24L * 60L * 60L * 1000L

            val safeQrToken = member.qrToken.ifBlank { "ironpulse://checkin/member/${docRef.id}" }.take(128)
            val safeTrainerId = member.assignedTrainerId.trim().take(128)
            val safeTrainerName = member.assignedTrainerName.trim().take(80)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "planName" to cleanPlan,
                    "monthlyFeeCents" to safeFee,
                    "memberStatus" to MemberStatus.fromRaw(member.memberStatus).name,
                    "paymentStatus" to PaymentStatus.fromRaw(member.paymentStatus).name,
                    "fitnessGoal" to cleanGoal,
                    "expiryEpochMs" to defaultExpiry,
                    "lastPaymentEpochMs" to (if (member.lastPaymentEpochMs > 0L) member.lastPaymentEpochMs else nowMs),
                    "workoutsCompleted" to safeWorkouts,
                    "weeklyGoal" to safeWeeklyGoal,
                    "progressPercent" to safeProgress,
                    "weightKg" to safeWeight,
                    "notes" to cleanNotes,
                    "lastFollowUpSummary" to cleanFollowUp,
                    "assignedTrainerId" to safeTrainerId,
                    "assignedTrainerName" to safeTrainerName,
                    "qrToken" to safeQrToken,
                    "checkedIn" to member.checkedIn,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "email" to cleanEmail,
                        "phone" to cleanPhone,
                        "planName" to cleanPlan,
                        "monthlyFeeCents" to safeFee,
                        "memberStatus" to MemberStatus.fromRaw(member.memberStatus).name,
                        "paymentStatus" to PaymentStatus.fromRaw(member.paymentStatus).name,
                        "fitnessGoal" to cleanGoal,
                        "expiryEpochMs" to defaultExpiry,
                        "lastPaymentEpochMs" to member.lastPaymentEpochMs.coerceAtLeast(0L),
                        "workoutsCompleted" to safeWorkouts,
                        "weeklyGoal" to safeWeeklyGoal,
                        "progressPercent" to safeProgress,
                        "weightKg" to safeWeight,
                        "notes" to cleanNotes,
                        "lastFollowUpSummary" to cleanFollowUp,
                        "assignedTrainerId" to safeTrainerId,
                        "assignedTrainerName" to safeTrainerName,
                        "qrToken" to safeQrToken,
                        "checkedIn" to member.checkedIn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemberStatusAndFollowUp(
        memberId: String,
        newStatus: MemberStatus,
        followUpNote: String
    ): Result<Unit> {
        var docPath = "users/unknown/members/$memberId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("members").document(memberId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "memberStatus" to newStatus.name,
                    "lastFollowUpSummary" to followUpNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logMemberWorkoutProgress(
        member: GymMember,
        newWeightKg: Double? = null
    ): Result<Unit> {
        var docPath = "users/unknown/members/${member.id}"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("members").document(member.id)
            docPath = docRef.path
            val nextWorkouts = (member.workoutsCompleted + 1L).coerceAtMost(10_000L)
            val nextProgress = (member.progressPercent + 6L).coerceIn(0L, 100L)
            val weight = (newWeightKg ?: member.weightKg).coerceIn(20.0, 400.0)
            docRef.update(
                mapOf(
                    "workoutsCompleted" to nextWorkouts,
                    "progressPercent" to nextProgress,
                    "weightKg" to weight,
                    "lastFollowUpSummary" to "Logged workout #$nextWorkouts • Progress $nextProgress%",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(memberId: String): Result<Unit> {
        var docPath = "users/unknown/members/$memberId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("members").document(memberId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun processSecurePayment(
        member: GymMember,
        amountCents: Long,
        method: PaymentMethod,
        pendingTransactionId: String? = null,
        currencySymbol: String = "$"
    ): Result<GymNotification> {
        var docPath = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank()) { "Member ID required." }
            val safeAmount = amountCents.coerceIn(1L, 10_000_000L)
            val nowMs = System.currentTimeMillis()
            val refCode = "IP-${UUID.randomUUID().toString().take(8).uppercase()}"
            val baseExpiry = maxOf(member.expiryEpochMs, nowMs)
            val extendedExpiry = baseExpiry + 30L * 24L * 60L * 60L * 1000L

            val txCol = db.collection("users").document(uid).collection("transactions")
            if (!pendingTransactionId.isNullOrBlank()) {
                val txRef = txCol.document(pendingTransactionId)
                docPath = txRef.path
                txRef.update(
                    mapOf(
                        "txStatus" to TxStatus.PAID.name,
                        "paymentMethod" to method.name,
                        "referenceCode" to refCode,
                        "ownerNotified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val txRef = txCol.document()
                docPath = txRef.path
                txRef.set(
                    mapOf(
                        "userId" to uid,
                        "memberId" to member.id,
                        "memberName" to member.fullName.take(80),
                        "memberEmail" to member.email.take(120),
                        "amountCents" to safeAmount,
                        "paymentMethod" to method.name,
                        "txStatus" to TxStatus.PAID.name,
                        "referenceCode" to refCode,
                        "description" to "${member.planName} renewal".take(160),
                        "ownerNotified" to true,
                        "reminderSent" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update member status & expiry
            val memberRef = db.collection("users").document(uid).collection("members").document(member.id)
            docPath = memberRef.path
            memberRef.update(
                mapOf(
                    "memberStatus" to MemberStatus.ACTIVE.name,
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "lastPaymentEpochMs" to nowMs,
                    "expiryEpochMs" to extendedExpiry,
                    "lastFollowUpSummary" to "Paid ${formatCurrency(safeAmount, currencySymbol)} via ${method.label} ($refCode)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Create Owner Transaction Message so owner gets a message for EVERY transaction
            val alertTitle = "Payment Received: ${formatCurrency(safeAmount, currencySymbol)}"
            val alertBody = "${member.fullName} paid ${formatCurrency(safeAmount, currencySymbol)} via ${method.label} for ${member.planName}. Ref: $refCode"
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            docPath = notifRef.path
            notifRef.set(
                mapOf(
                    "userId" to uid,
                    "alertType" to AlertType.OWNER_TX_ALERT.name,
                    "channel" to "IN_APP_PUSH",
                    "title" to alertTitle.take(120),
                    "message" to alertBody.take(500),
                    "recipientEmail" to member.email.take(120),
                    "memberId" to member.id,
                    "memberName" to member.fullName.take(80),
                    "amountCents" to safeAmount,
                    "read" to false,
                    "dispatched" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                GymNotification(
                    id = notifRef.id,
                    userId = uid,
                    alertType = AlertType.OWNER_TX_ALERT.name,
                    channel = "IN_APP_PUSH",
                    title = alertTitle,
                    message = alertBody,
                    recipientEmail = member.email,
                    memberId = member.id,
                    memberName = member.fullName,
                    amountCents = safeAmount,
                    read = false,
                    dispatched = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPendingInvoice(
        member: GymMember,
        amountCents: Long,
        description: String,
        currencySymbol: String = "$"
    ): Result<Unit> {
        var docPath = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank())
            val safeAmount = amountCents.coerceIn(1L, 10_000_000L)
            val refCode = "INV-${UUID.randomUUID().toString().take(6).uppercase()}"
            val txRef = db.collection("users").document(uid).collection("transactions").document()
            docPath = txRef.path
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "memberId" to member.id,
                    "memberName" to member.fullName.take(80),
                    "memberEmail" to member.email.take(120),
                    "amountCents" to safeAmount,
                    "paymentMethod" to PaymentMethod.CARD.name,
                    "txStatus" to TxStatus.PENDING.name,
                    "referenceCode" to refCode,
                    "description" to description.trim().ifEmpty { "${member.planName} monthly due" }.take(160),
                    "ownerNotified" to true,
                    "reminderSent" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val memberRef = db.collection("users").document(uid).collection("members").document(member.id)
            docPath = memberRef.path
            memberRef.update(
                mapOf(
                    "paymentStatus" to PaymentStatus.PENDING.name,
                    "lastFollowUpSummary" to "Pending invoice ${formatCurrency(safeAmount, currencySymbol)} ($refCode)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            docPath = notifRef.path
            notifRef.set(
                mapOf(
                    "userId" to uid,
                    "alertType" to AlertType.OWNER_TX_ALERT.name,
                    "channel" to "BILLING_NOTICE",
                    "title" to "Pending Invoice Created: ${formatCurrency(safeAmount, currencySymbol)}".take(120),
                    "message" to "Pending payment alert opened for ${member.fullName} (${formatCurrency(safeAmount, currencySymbol)}, $refCode).".take(500),
                    "recipientEmail" to member.email.take(120),
                    "memberId" to member.id,
                    "memberName" to member.fullName.take(80),
                    "amountCents" to safeAmount,
                    "read" to false,
                    "dispatched" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendBillingReminder(
        member: GymMember,
        pendingTx: PaymentTransaction? = null,
        currencySymbol: String = "$"
    ): Result<GymNotification> {
        var docPath = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            val amount = pendingTx?.amountCents ?: member.monthlyFeeCents
            val title = "Billing Reminder Sent to ${member.fullName}".take(120)
            val body = "Automated billing reminder dispatched to ${member.email} for ${formatCurrency(amount, currencySymbol)} (${member.planName}).".take(500)

            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            docPath = notifRef.path
            notifRef.set(
                mapOf(
                    "userId" to uid,
                    "alertType" to AlertType.BILLING_REMINDER.name,
                    "channel" to "BILLING_NOTICE",
                    "title" to title,
                    "message" to body,
                    "recipientEmail" to member.email.take(120),
                    "memberId" to member.id,
                    "memberName" to member.fullName.take(80),
                    "amountCents" to amount.coerceIn(0L, 10_000_000L),
                    "read" to false,
                    "dispatched" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (pendingTx != null && pendingTx.id.isNotBlank() && pendingTx.txStatus != TxStatus.PAID.name) {
                val txRef = db.collection("users").document(uid).collection("transactions").document(pendingTx.id)
                docPath = txRef.path
                txRef.update(
                    mapOf(
                        "reminderSent" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (member.id.isNotBlank()) {
                val memberRef = db.collection("users").document(uid).collection("members").document(member.id)
                docPath = memberRef.path
                memberRef.update(
                    mapOf(
                        "lastFollowUpSummary" to "Billing reminder sent (${formatCurrency(amount, currencySymbol)})",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                GymNotification(
                    id = notifRef.id,
                    userId = uid,
                    alertType = AlertType.BILLING_REMINDER.name,
                    channel = "BILLING_NOTICE",
                    title = title,
                    message = body,
                    recipientEmail = member.email,
                    memberId = member.id,
                    memberName = member.fullName,
                    amountCents = amount,
                    read = false,
                    dispatched = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logExpiryRetentionEmail(
        member: GymMember,
        customBody: String
    ): Result<GymNotification> {
        var docPath = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            val daysLeft = member.daysUntilExpiry()
            val title = if (daysLeft < 0) {
                "Expiry Email Sent: ${member.fullName} (Expired)"
            } else {
                "Expiry Email Sent: ${member.fullName} (${daysLeft}d left)"
            }.take(120)

            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            docPath = notifRef.path
            notifRef.set(
                mapOf(
                    "userId" to uid,
                    "alertType" to AlertType.EXPIRY_EMAIL.name,
                    "channel" to "EMAIL_AUTOMATION",
                    "title" to title,
                    "message" to customBody.trim().take(500),
                    "recipientEmail" to member.email.take(120),
                    "memberId" to member.id,
                    "memberName" to member.fullName.take(80),
                    "amountCents" to member.monthlyFeeCents.coerceIn(0L, 10_000_000L),
                    "read" to false,
                    "dispatched" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (member.id.isNotBlank()) {
                val memberRef = db.collection("users").document(uid).collection("members").document(member.id)
                docPath = memberRef.path
                memberRef.update(
                    mapOf(
                        "memberStatus" to if (daysLeft < 0) MemberStatus.OVERDUE.name else MemberStatus.EXPIRING_SOON.name,
                        "lastFollowUpSummary" to "Automated expiry retention email queued for ${member.email}".take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                GymNotification(
                    id = notifRef.id,
                    userId = uid,
                    alertType = AlertType.EXPIRY_EMAIL.name,
                    channel = "EMAIL_AUTOMATION",
                    title = title,
                    message = customBody.take(500),
                    recipientEmail = member.email,
                    memberId = member.id,
                    memberName = member.fullName,
                    amountCents = member.monthlyFeeCents,
                    read = false,
                    dispatched = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWorkoutRoutine(routine: WorkoutRoutine): Result<String> {
        var docPath = "users/unknown/workoutRoutines"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("workoutRoutines").document()
            docPath = docRef.path
            val safeExercises = routine.exercises.take(20).map { it.toMap() }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to routine.title.trim().ifEmpty { "AI Custom Session" }.take(100),
                    "fitnessGoal" to routine.fitnessGoal.trim().ifEmpty { "Strength" }.take(60),
                    "difficulty" to routine.difficulty.trim().ifEmpty { "Intermediate" }.take(30),
                    "durationMinutes" to routine.durationMinutes.coerceIn(5L, 240L),
                    "targetMuscles" to routine.targetMuscles.trim().ifEmpty { "Full Body" }.take(100),
                    "estimatedCalories" to routine.estimatedCalories.coerceIn(10L, 3000L),
                    "memberId" to routine.memberId.take(128),
                    "memberName" to routine.memberName.take(80),
                    "coachTip" to routine.coachTip.trim().take(400),
                    "exercises" to safeExercises,
                    "completedSessions" to routine.completedSessions.coerceIn(0L, 10_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoutineExercisesAndCompletion(
        routineId: String,
        exercises: List<WorkoutExercise>,
        completedSessions: Long
    ): Result<Unit> {
        var docPath = "users/unknown/workoutRoutines/$routineId"
        return try {
            val uid = requireUserId()
            require(routineId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("workoutRoutines").document(routineId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "exercises" to exercises.take(20).map { it.toMap() },
                    "completedSessions" to completedSessions.coerceIn(0L, 10_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutRoutine(routineId: String): Result<Unit> {
        var docPath = "users/unknown/workoutRoutines/$routineId"
        return try {
            val uid = requireUserId()
            require(routineId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("workoutRoutines").document(routineId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNutritionPlan(plan: NutritionPlan): Result<String> {
        var docPath = "users/unknown/nutritionPlans"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("nutritionPlans").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to plan.title.trim().ifEmpty { "AI Precision Meal Plan" }.take(100),
                    "dietGoal" to plan.dietGoal.trim().ifEmpty { "Lean Muscle" }.take(60),
                    "dietPreference" to plan.dietPreference.trim().ifEmpty { "Balanced" }.take(60),
                    "dailyCalories" to plan.dailyCalories.coerceIn(800L, 8000L),
                    "proteinGrams" to plan.proteinGrams.coerceIn(10L, 600L),
                    "carbsGrams" to plan.carbsGrams.coerceIn(0L, 1000L),
                    "fatsGrams" to plan.fatsGrams.coerceIn(10L, 400L),
                    "waterLiters" to plan.waterLiters.coerceIn(0.5, 10.0),
                    "hydrationCurrentLiters" to plan.hydrationCurrentLiters.coerceIn(0.0, 10.0),
                    "meals" to plan.meals.take(10).map { it.toMap() },
                    "adherencePercent" to plan.adherencePercent.coerceIn(0L, 100L),
                    "memberId" to plan.memberId.take(128),
                    "memberName" to plan.memberName.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNutritionHydrationAndAdherence(
        planId: String,
        hydrationLiters: Double,
        adherencePercent: Long
    ): Result<Unit> {
        var docPath = "users/unknown/nutritionPlans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("nutritionPlans").document(planId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "hydrationCurrentLiters" to hydrationLiters.coerceIn(0.0, 10.0),
                    "adherencePercent" to adherencePercent.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendScannedMealToPlan(
        plan: NutritionPlan,
        meal: MealItem
    ): Result<Unit> {
        var docPath = "users/unknown/nutritionPlans/${plan.id}"
        return try {
            val uid = requireUserId()
            require(plan.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("nutritionPlans").document(plan.id)
            docPath = docRef.path
            val updatedMeals = (plan.meals + meal).takeLast(10).map { it.toMap() }
            docRef.update(
                mapOf(
                    "meals" to updatedMeals,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNutritionPlan(planId: String): Result<Unit> {
        var docPath = "users/unknown/nutritionPlans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("nutritionPlans").document(planId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            require(notificationId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("notifications").document(notificationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDemoGymRoster(): Result<Int> {
        var docPath = "users/unknown/members"
        return try {
            val uid = requireUserId()
            val nowMs = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L
            val col = db.collection("users").document(uid).collection("members")
            val samples = listOf(
                GymMember(
                    userId = uid,
                    fullName = "Maya Lin",
                    email = "maya.lin@example.com",
                    phone = "+1 555-0142",
                    planName = "Elite AI Pro",
                    monthlyFeeCents = 12900L,
                    memberStatus = MemberStatus.ACTIVE.name,
                    paymentStatus = PaymentStatus.PAID.name,
                    fitnessGoal = "Strength & Hypertrophy",
                    expiryEpochMs = nowMs + 22L * dayMs,
                    lastPaymentEpochMs = nowMs - 8L * dayMs,
                    workoutsCompleted = 18L,
                    weeklyGoal = 5L,
                    progressPercent = 82L,
                    weightKg = 63.5,
                    notes = "Squat PR +10kg this cycle. Loves push/pull splits.",
                    lastFollowUpSummary = "Checked in 2 days ago • On track"
                ),
                GymMember(
                    userId = uid,
                    fullName = "Marcus Vance",
                    email = "marcus.vance@example.com",
                    phone = "+1 555-0188",
                    planName = "Transformation Coaching",
                    monthlyFeeCents = 14900L,
                    memberStatus = MemberStatus.EXPIRING_SOON.name,
                    paymentStatus = PaymentStatus.PENDING.name,
                    fitnessGoal = "Fat Loss & Conditioning",
                    expiryEpochMs = nowMs + 3L * dayMs,
                    lastPaymentEpochMs = nowMs - 27L * dayMs,
                    workoutsCompleted = 14L,
                    weeklyGoal = 4L,
                    progressPercent = 68L,
                    weightKg = 88.2,
                    notes = "Membership renews in 3 days. Needs follow-up on renewal.",
                    lastFollowUpSummary = "Renewal window opens • Pending invoice"
                ),
                GymMember(
                    userId = uid,
                    fullName = "Elena Rostova",
                    email = "elena.rostova@example.com",
                    phone = "+1 555-0194",
                    planName = "Strength Unlimited",
                    monthlyFeeCents = 9900L,
                    memberStatus = MemberStatus.OVERDUE.name,
                    paymentStatus = PaymentStatus.OVERDUE.name,
                    fitnessGoal = "Athletic Endurance",
                    expiryEpochMs = nowMs - 2L * dayMs,
                    lastPaymentEpochMs = nowMs - 32L * dayMs,
                    workoutsCompleted = 9L,
                    weeklyGoal = 3L,
                    progressPercent = 45L,
                    weightKg = 59.0,
                    notes = "Card expired last billing cycle. Send automated email & reminder.",
                    lastFollowUpSummary = "Payment overdue by 2 days"
                ),
                GymMember(
                    userId = uid,
                    fullName = "Devon Brooks",
                    email = "devon.brooks@example.com",
                    phone = "+1 555-0117",
                    planName = "Elite AI Pro",
                    monthlyFeeCents = 12900L,
                    memberStatus = MemberStatus.ACTIVE.name,
                    paymentStatus = PaymentStatus.PAID.name,
                    fitnessGoal = "Muscle Gain",
                    expiryEpochMs = nowMs + 16L * dayMs,
                    lastPaymentEpochMs = nowMs - 14L * dayMs,
                    workoutsCompleted = 24L,
                    weeklyGoal = 5L,
                    progressPercent = 91L,
                    weightKg = 79.4,
                    notes = "Consistent 5x/week attendance and high macro adherence.",
                    lastFollowUpSummary = "Weekly check-in completed"
                )
            )

            var createdCount = 0
            for (sample in samples) {
                val memberId = col.document().id
                val memberRef = col.document(memberId)
                docPath = memberRef.path
                val isCheckedIn = createdCount < 2
                memberRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to sample.fullName,
                        "email" to sample.email,
                        "phone" to sample.phone,
                        "planName" to sample.planName,
                        "monthlyFeeCents" to sample.monthlyFeeCents,
                        "memberStatus" to sample.memberStatus,
                        "paymentStatus" to sample.paymentStatus,
                        "fitnessGoal" to sample.fitnessGoal,
                        "expiryEpochMs" to sample.expiryEpochMs,
                        "lastPaymentEpochMs" to sample.lastPaymentEpochMs,
                        "workoutsCompleted" to sample.workoutsCompleted,
                        "weeklyGoal" to sample.weeklyGoal,
                        "progressPercent" to sample.progressPercent,
                        "weightKg" to sample.weightKg,
                        "notes" to sample.notes,
                        "lastFollowUpSummary" to sample.lastFollowUpSummary,
                        "assignedTrainerId" to "",
                        "assignedTrainerName" to if (createdCount % 2 == 0) "Coach Arjun Patel" else "Coach Priya Sharma",
                        "qrToken" to "ironpulse://checkin/member/$memberId",
                        "checkedIn" to isCheckedIn,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createdCount++

                val txRef = db.collection("users").document(uid).collection("transactions").document()
                docPath = txRef.path
                val isPending = sample.paymentStatus != PaymentStatus.PAID.name
                txRef.set(
                    mapOf(
                        "userId" to uid,
                        "memberId" to memberId,
                        "memberName" to sample.fullName,
                        "memberEmail" to sample.email,
                        "amountCents" to sample.monthlyFeeCents,
                        "paymentMethod" to PaymentMethod.CARD.name,
                        "txStatus" to if (isPending) TxStatus.PENDING.name else TxStatus.PAID.name,
                        "referenceCode" to if (isPending) "INV-${memberId.take(6).uppercase()}" else "IP-${memberId.take(6).uppercase()}",
                        "description" to "${sample.planName} cycle",
                        "ownerNotified" to true,
                        "reminderSent" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            GymOperationsRepository(db, auth).seedSampleTrainersAndProgress(uid)
            Result.success(createdCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
