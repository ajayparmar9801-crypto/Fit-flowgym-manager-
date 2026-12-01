package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AttendanceRecord
import com.example.data.model.BodyProgressEntry
import com.example.data.model.GymMember
import com.example.data.model.Trainer
import com.example.data.model.computeBmi
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class GymOperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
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

    fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/attendance"
        emitAll(
            db.collection("users").document(userId).collection("attendance")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeBodyProgress(userId: String): Flow<List<BodyProgressEntry>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/progress"
        emitAll(
            db.collection("users").document(userId).collection("progress")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(BodyProgressEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    fun observeTrainers(userId: String): Flow<List<Trainer>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/trainers"
        emitAll(
            db.collection("users").document(userId).collection("trainers")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Trainer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(userId, path)
        )
    }

    suspend fun toggleMemberCheckInOut(
        member: GymMember,
        method: String,
        currentCheckedInCount: Int
    ): Result<Boolean> {
        var docPath = "users/unknown/members/${member.id}"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank()) { "Member ID required." }
            val nextCheckedIn = !member.checkedIn
            val nextCrowd = if (nextCheckedIn) {
                (currentCheckedInCount + 1).coerceAtLeast(0)
            } else {
                (currentCheckedInCount - 1).coerceAtLeast(0)
            }
            val action = if (nextCheckedIn) "CHECK_IN" else "CHECK_OUT"

            val memberRef = db.collection("users").document(uid).collection("members").document(member.id)
            docPath = memberRef.path
            memberRef.update(
                mapOf(
                    "checkedIn" to nextCheckedIn,
                    "qrToken" to member.effectiveQrPayload().take(128),
                    "lastFollowUpSummary" to (if (nextCheckedIn) "Checked in ($method)" else "Checked out ($method)").take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val attRef = db.collection("users").document(uid).collection("attendance").document()
            docPath = attRef.path
            attRef.set(
                mapOf(
                    "userId" to uid,
                    "memberId" to member.id,
                    "memberName" to member.fullName.take(80),
                    "action" to action,
                    "method" to method,
                    "crowdAfter" to nextCrowd.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(nextCheckedIn)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTrainer(trainer: Trainer): Result<String> {
        var docPath = "users/unknown/trainers"
        return try {
            val uid = requireUserId()
            val cleanName = trainer.fullName.trim().take(80)
            val cleanSpecialty = trainer.specialty.trim().ifEmpty { "Personal Training" }.take(80)
            val cleanSchedule = trainer.scheduleSummary.trim().ifEmpty { "Mon-Sat • 7AM - 3PM" }.take(160)
            require(cleanName.length >= 2) { "Trainer name must be at least 2 characters." }

            val col = db.collection("users").document(uid).collection("trainers")
            val isNew = trainer.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(trainer.id)
            docPath = docRef.path

            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to cleanName,
                        "specialty" to cleanSpecialty,
                        "phone" to trainer.phone.trim().take(30),
                        "email" to trainer.email.trim().take(120),
                        "scheduleSummary" to cleanSchedule,
                        "active" to trainer.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "specialty" to cleanSpecialty,
                        "phone" to trainer.phone.trim().take(30),
                        "email" to trainer.email.trim().take(120),
                        "scheduleSummary" to cleanSchedule,
                        "active" to trainer.active,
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

    suspend fun deleteTrainer(trainerId: String): Result<Unit> {
        var docPath = "users/unknown/trainers/$trainerId"
        return try {
            val uid = requireUserId()
            require(trainerId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("trainers").document(trainerId)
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

    suspend fun assignTrainerToMember(memberId: String, trainer: Trainer?): Result<Unit> {
        var docPath = "users/unknown/members/$memberId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("members").document(memberId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "assignedTrainerId" to (trainer?.id ?: "").take(128),
                    "assignedTrainerName" to (trainer?.fullName ?: "").take(80),
                    "lastFollowUpSummary" to if (trainer != null) "Assigned trainer: ${trainer.fullName}".take(200) else "Trainer unassigned",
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

    suspend fun saveBodyProgress(entry: BodyProgressEntry): Result<String> {
        var docPath = "users/unknown/progress"
        return try {
            val uid = requireUserId()
            val safeWeight = entry.weightKg.coerceIn(20.0, 400.0)
            val safeHeight = entry.heightCm.coerceIn(100.0, 250.0)
            val safeBmi = computeBmi(safeWeight, safeHeight)
            val docRef = db.collection("users").document(uid).collection("progress").document()
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "memberId" to entry.memberId.take(128),
                    "memberName" to entry.memberName.trim().ifEmpty { "Personal" }.take(80),
                    "weightKg" to safeWeight,
                    "heightCm" to safeHeight,
                    "bmi" to safeBmi,
                    "waistCm" to entry.waistCm.coerceIn(0.0, 250.0),
                    "chestCm" to entry.chestCm.coerceIn(0.0, 250.0),
                    "hipsCm" to entry.hipsCm.coerceIn(0.0, 250.0),
                    "armCm" to entry.armCm.coerceIn(0.0, 120.0),
                    "waterLiters" to entry.waterLiters.coerceIn(0.0, 15.0),
                    "stepsCount" to entry.stepsCount.coerceIn(0L, 200_000L),
                    "weekLabel" to entry.weekLabel.trim().ifEmpty { "Check-In" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (entry.memberId.isNotBlank()) {
                val memberRef = db.collection("users").document(uid).collection("members").document(entry.memberId)
                memberRef.update(
                    mapOf(
                        "weightKg" to safeWeight,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBodyProgress(progressId: String): Result<Unit> {
        var docPath = "users/unknown/progress/$progressId"
        return try {
            val uid = requireUserId()
            require(progressId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("progress").document(progressId)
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

    suspend fun updateGoogleSheetInfo(sheetId: String, sheetUrl: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "googleSheetId" to sheetId.take(128),
                    "googleSheetUrl" to sheetUrl.take(260),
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

    suspend fun updateSupabaseSyncTimestamp(epochMs: Long): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "supabaseSyncedAtMs" to epochMs.coerceAtLeast(0L),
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

    suspend fun seedSampleTrainersAndProgress(uid: String): Result<Unit> {
        var docPath = "users/$uid/trainers"
        return try {
            val trCol = db.collection("users").document(uid).collection("trainers")
            val tr1 = trCol.document()
            docPath = tr1.path
            tr1.set(
                mapOf(
                    "userId" to uid,
                    "fullName" to "Coach Arjun Patel",
                    "specialty" to "Strength & Hypertrophy",
                    "phone" to "+91 98250 11223",
                    "email" to "arjun@ironpulse.fit",
                    "scheduleSummary" to "Mon-Sat • 6:00 AM - 1:00 PM",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val tr2 = trCol.document()
            docPath = tr2.path
            tr2.set(
                mapOf(
                    "userId" to uid,
                    "fullName" to "Coach Priya Sharma",
                    "specialty" to "HIIT, Mobility & Fat Loss",
                    "phone" to "+91 98250 44556",
                    "email" to "priya@ironpulse.fit",
                    "scheduleSummary" to "Mon-Sat • 4:00 PM - 9:30 PM",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val progCol = db.collection("users").document(uid).collection("progress")
            listOf(
                Triple("Week 1", 76.2, 84.0),
                Triple("Week 2", 75.4, 82.8),
                Triple("Week 3", 74.5, 81.5)
            ).forEachIndexed { idx, (label, wt, waist) ->
                val pRef = progCol.document()
                docPath = pRef.path
                pRef.set(
                    mapOf(
                        "userId" to uid,
                        "memberId" to "",
                        "memberName" to "Personal",
                        "weightKg" to wt,
                        "heightCm" to 175.0,
                        "bmi" to computeBmi(wt, 175.0),
                        "waistCm" to waist,
                        "chestCm" to 100.0,
                        "hipsCm" to 96.0,
                        "armCm" to 35.5 + idx * 0.2,
                        "waterLiters" to 2.5 + idx * 0.25,
                        "stepsCount" to 7200L + idx * 900L,
                        "weekLabel" to label,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
