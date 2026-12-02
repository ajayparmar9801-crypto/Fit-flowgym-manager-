package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val text: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

enum class MemberStatus(val label: String) {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring Soon"),
    OVERDUE("Overdue"),
    PAUSED("Paused");

    companion object {
        fun fromRaw(raw: String): MemberStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending"),
    OVERDUE("Overdue");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val label: String) {
    CARD("Card"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CASH("Cash");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CARD
    }
}

enum class TxStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String): TxStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AlertType(val label: String) {
    OWNER_TX_ALERT("Owner Tx Alert"),
    BILLING_REMINDER("Billing Reminder"),
    EXPIRY_EMAIL("Expiry Email"),
    STATUS_FOLLOWUP("Member Follow-Up");

    companion object {
        fun fromRaw(raw: String): AlertType =
            entries.firstOrNull { it.name == raw } ?: OWNER_TX_ALERT
    }
}

@Keep
@IgnoreExtraProperties
data class GymAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gymName: String = "IronPulse Studio",
    val ownerName: String = "Coach",
    val ownerEmail: String = "",
    val currencySymbol: String = "$",
    val autoBillingReminders: Boolean = true,
    val autoExpiryEmails: Boolean = true,
    val ownerTransactionAlerts: Boolean = true,
    val monthlyTargetCents: Long = 500000L,
    val gymCapacity: Long = 50L,
    val upiId: String = "",
    val googleSheetId: String = "",
    val googleSheetUrl: String = "",
    val supabaseSyncedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val planName: String = "Elite AI Pro",
    val monthlyFeeCents: Long = 9900L,
    val memberStatus: String = MemberStatus.ACTIVE.name,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val fitnessGoal: String = "Muscle Gain",
    val expiryEpochMs: Long = 0L,
    val lastPaymentEpochMs: Long = 0L,
    val workoutsCompleted: Long = 0L,
    val weeklyGoal: Long = 4L,
    val progressPercent: Long = 0L,
    val weightKg: Double = 72.0,
    val notes: String = "",
    val lastFollowUpSummary: String = "",
    val assignedTrainerId: String = "",
    val assignedTrainerName: String = "",
    val qrToken: String = "",
    val checkedIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: MemberStatus get() = MemberStatus.fromRaw(memberStatus)
    val paymentEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    fun effectiveQrPayload(): String =
        qrToken.ifBlank { "ironpulse://checkin/member/${id.ifBlank { fullName.lowercase().replace(" ", "_") }}" }

    fun daysUntilExpiry(nowMs: Long = System.currentTimeMillis()): Long {
        val diff = expiryEpochMs - nowMs
        return diff / (24L * 60L * 60L * 1000L)
    }

    fun isExpiringWithinDays(days: Long = 7L, nowMs: Long = System.currentTimeMillis()): Boolean {
        val remaining = daysUntilExpiry(nowMs)
        return remaining <= days
    }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val action: String = "CHECK_IN",
    val method: String = "QR_SCAN",
    val crowdAfter: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BodyProgressEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val memberName: String = "Personal",
    val weightKg: Double = 72.0,
    val heightCm: Double = 172.0,
    val bmi: Double = 24.3,
    val waistCm: Double = 80.0,
    val chestCm: Double = 98.0,
    val hipsCm: Double = 96.0,
    val armCm: Double = 34.0,
    val waterLiters: Double = 2.5,
    val stepsCount: Long = 6500L,
    val weekLabel: String = "Week 1",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Trainer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val specialty: String = "Strength & Conditioning",
    val phone: String = "",
    val email: String = "",
    val scheduleSummary: String = "Mon-Sat • 6AM - 2PM",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberEmail: String = "",
    val amountCents: Long = 0L,
    val paymentMethod: String = PaymentMethod.CARD.name,
    val txStatus: String = TxStatus.PAID.name,
    val referenceCode: String = "",
    val description: String = "",
    val ownerNotified: Boolean = false,
    val reminderSent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val methodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val statusEnum: TxStatus get() = TxStatus.fromRaw(txStatus)
}

@Keep
@IgnoreExtraProperties
data class WorkoutExercise(
    val name: String = "",
    val sets: Long = 3L,
    val reps: String = "10-12",
    val restSeconds: Long = 60L,
    val cue: String = "",
    val completed: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.take(80),
        "sets" to sets.coerceIn(1L, 12L),
        "reps" to reps.take(30),
        "restSeconds" to restSeconds.coerceIn(10L, 300L),
        "cue" to cue.take(180),
        "completed" to completed
    )
}

@Keep
@IgnoreExtraProperties
data class WorkoutRoutine(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val fitnessGoal: String = "Strength",
    val difficulty: String = "Intermediate",
    val durationMinutes: Long = 45L,
    val targetMuscles: String = "Full Body",
    val estimatedCalories: Long = 380L,
    val memberId: String = "",
    val memberName: String = "",
    val coachTip: String = "",
    val exercises: List<WorkoutExercise> = emptyList(),
    val completedSessions: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealItem(
    val slot: String = "Meal",
    val name: String = "",
    val calories: Long = 450L,
    val proteinGrams: Long = 35L,
    val carbsGrams: Long = 45L,
    val fatsGrams: Long = 14L,
    val notes: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "slot" to slot.take(40),
        "name" to name.take(100),
        "calories" to calories.coerceIn(0L, 3000L),
        "proteinGrams" to proteinGrams.coerceIn(0L, 300L),
        "carbsGrams" to carbsGrams.coerceIn(0L, 400L),
        "fatsGrams" to fatsGrams.coerceIn(0L, 200L),
        "notes" to notes.take(200)
    )
}

@Keep
@IgnoreExtraProperties
data class NutritionPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dietGoal: String = "Lean Muscle",
    val dietPreference: String = "High-Protein",
    val dailyCalories: Long = 2400L,
    val proteinGrams: Long = 180L,
    val carbsGrams: Long = 240L,
    val fatsGrams: Long = 70L,
    val waterLiters: Double = 3.5,
    val hydrationCurrentLiters: Double = 1.5,
    val meals: List<MealItem> = emptyList(),
    val adherencePercent: Long = 80L,
    val memberId: String = "",
    val memberName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alertType: String = AlertType.OWNER_TX_ALERT.name,
    val channel: String = "IN_APP_PUSH",
    val title: String = "",
    val message: String = "",
    val recipientEmail: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amountCents: Long = 0L,
    val read: Boolean = false,
    val dispatched: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AlertType get() = AlertType.fromRaw(alertType)
}

data class CoachChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

fun formatCurrency(cents: Long, symbol: String = "$"): String {
    val dollars = cents / 100.0
    return if (cents % 100L == 0L) {
        "$symbol${cents / 100L}"
    } else {
        "$symbol${String.format(java.util.Locale.US, "%.2f", dollars)}"
    }
}

fun calculateCrowdPercentage(checkedInMembers: Int, maxGymCapacity: Long = 50L): Int {
    val safeCap = maxGymCapacity.coerceAtLeast(1L).toDouble()
    return ((checkedInMembers / safeCap) * 100.0).roundToInt().coerceIn(0, 100)
}

fun computeBmi(weightKg: Double, heightCm: Double): Double {
    val meters = (heightCm / 100.0).coerceAtLeast(0.5)
    val raw = weightKg / (meters * meters)
    return ((raw * 10.0).roundToInt() / 10.0).coerceIn(8.0, 80.0)
}

fun bmiCategory(bmi: Double): String = when {
    bmi < 18.5 -> "Underweight"
    bmi < 25.0 -> "Healthy"
    bmi < 30.0 -> "Overweight"
    else -> "Obese"
}

enum class CustomerRiskLevel(val label: String) {
    HIGH("High Risk"),
    MEDIUM("Watch"),
    LOW("Healthy");

    companion object {
        fun fromRaw(raw: String): CustomerRiskLevel =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

data class CustomerAiInsight(
    val memberName: String,
    val email: String,
    val riskLevel: CustomerRiskLevel,
    val reason: String,
    val recommendedAction: String,
    val outreachMessage: String
)

data class PortfolioAiReport(
    val healthScore: Int,
    val executiveSummary: String,
    val predictedMonthlyRevenue: String,
    val topGrowthOpportunity: String,
    val customerInsights: List<CustomerAiInsight>
)

fun extractGoogleSheetId(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    val regex = Regex("""/spreadsheets/d/([a-zA-Z0-9_-]+)""")
    val match = regex.find(trimmed)
    if (match != null) {
        return match.groupValues[1]
    }
    return trimmed.takeIf { it.matches(Regex("^[a-zA-Z0-9_-]{10,128}$")) } ?: ""
}

data class ScannedMealInsight(
    val dishName: String,
    val estimatedCalories: Long,
    val proteinGrams: Long,
    val carbsGrams: Long,
    val fatsGrams: Long,
    val healthScore: Int,
    val coachTip: String
)


