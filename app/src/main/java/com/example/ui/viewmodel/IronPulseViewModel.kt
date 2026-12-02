package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NotificationHelper
import com.example.data.model.AiTaskState
import com.example.data.model.AttendanceRecord
import com.example.data.model.BodyProgressEntry
import com.example.data.model.CoachChatMessage
import com.example.data.model.GymAccount
import com.example.data.model.GymMember
import com.example.data.model.GymNotification
import com.example.data.model.MealItem
import com.example.data.model.MemberStatus
import com.example.data.model.NutritionPlan
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentTransaction
import com.example.data.model.PortfolioAiReport
import com.example.data.model.ScannedMealInsight
import com.example.data.model.Trainer
import com.example.data.model.TxStatus
import com.example.data.model.UiState
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutRoutine
import com.example.data.model.extractGoogleSheetId
import com.example.data.model.formatCurrency
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.GoogleSheetsRepository
import com.example.data.repository.GymOperationsRepository
import com.example.data.repository.GymRepository
import com.example.data.repository.SupabaseRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiEvent {
    data class Banner(val message: String, val isAlert: Boolean = false) : UiEvent
    data class OpenEmail(val recipient: String, val subject: String, val body: String) : UiEvent
    data class OpenUrl(val url: String) : UiEvent
}

class IronPulseViewModel(
    private val gymRepository: GymRepository,
    private val gymOperationsRepository: GymOperationsRepository,
    private val aiCoachRepository: AiCoachRepository,
    private val googleSheetsRepository: GoogleSheetsRepository = GoogleSheetsRepository(),
    private val supabaseRepository: SupabaseRepository = SupabaseRepository(),
    private val currentUserId: String
) : ViewModel() {

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val gymAccountState: StateFlow<UiState<GymAccount?>> =
        gymRepository.observeGymAccount(currentUserId).toUiStateFlow("Failed to load gym account")

    val membersState: StateFlow<UiState<List<GymMember>>> =
        gymRepository.observeMembers(currentUserId).toUiStateFlow("Failed to load members")

    val transactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        gymRepository.observeTransactions(currentUserId).toUiStateFlow("Failed to load transactions")

    val workoutRoutinesState: StateFlow<UiState<List<WorkoutRoutine>>> =
        gymRepository.observeWorkoutRoutines(currentUserId).toUiStateFlow("Failed to load routines")

    val nutritionPlansState: StateFlow<UiState<List<NutritionPlan>>> =
        gymRepository.observeNutritionPlans(currentUserId).toUiStateFlow("Failed to load nutrition plans")

    val notificationsState: StateFlow<UiState<List<GymNotification>>> =
        gymRepository.observeNotifications(currentUserId).toUiStateFlow("Failed to load alerts")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        gymOperationsRepository.observeAttendance(currentUserId).toUiStateFlow("Failed to load attendance")

    val progressState: StateFlow<UiState<List<BodyProgressEntry>>> =
        gymOperationsRepository.observeBodyProgress(currentUserId).toUiStateFlow("Failed to load body progress")

    val trainersState: StateFlow<UiState<List<Trainer>>> =
        gymOperationsRepository.observeTrainers(currentUserId).toUiStateFlow("Failed to load trainers")

    private val _workoutGenState = MutableStateFlow<AiTaskState<WorkoutRoutine>>(AiTaskState.Idle)
    val workoutGenState: StateFlow<AiTaskState<WorkoutRoutine>> = _workoutGenState.asStateFlow()

    private val _liveBriefingState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val liveBriefingState: StateFlow<AiTaskState<String>> = _liveBriefingState.asStateFlow()

    private val _nutritionGenState = MutableStateFlow<AiTaskState<NutritionPlan>>(AiTaskState.Idle)
    val nutritionGenState: StateFlow<AiTaskState<NutritionPlan>> = _nutritionGenState.asStateFlow()

    private val _mealScanState = MutableStateFlow<AiTaskState<ScannedMealInsight>>(AiTaskState.Idle)
    val mealScanState: StateFlow<AiTaskState<ScannedMealInsight>> = _mealScanState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<CoachChatMessage>>(
        listOf(
            CoachChatMessage(
                id = "welcome",
                isUser = false,
                text = "Ready when you are. Ask me to adjust volume, swap exercises for injuries, or dial in pre-workout macros."
            )
        )
    )
    val chatMessages: StateFlow<List<CoachChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _isBusyAction = MutableStateFlow(false)
    val isBusyAction: StateFlow<Boolean> = _isBusyAction.asStateFlow()

    private val _isSyncingSheets = MutableStateFlow(false)
    val isSyncingSheets: StateFlow<Boolean> = _isSyncingSheets.asStateFlow()

    private val _isSyncingSupabase = MutableStateFlow(false)
    val isSyncingSupabase: StateFlow<Boolean> = _isSyncingSupabase.asStateFlow()

    private val _portfolioAiState = MutableStateFlow<AiTaskState<PortfolioAiReport>>(AiTaskState.Idle)
    val portfolioAiState: StateFlow<AiTaskState<PortfolioAiReport>> = _portfolioAiState.asStateFlow()

    private val _sheetsCopilotMessages = MutableStateFlow<List<CoachChatMessage>>(
        listOf(
            CoachChatMessage(
                id = "copilot-welcome",
                isUser = false,
                text = "Ask me anything about your customer roster, churn risks, revenue trends, or Google Sheets formulas (e.g. \"Who is at high churn risk?\" or \"Give me a QUERY formula for pending dues\")."
            )
        )
    )
    val sheetsCopilotMessages: StateFlow<List<CoachChatMessage>> = _sheetsCopilotMessages.asStateFlow()

    private val _isSheetsCopilotStreaming = MutableStateFlow(false)
    val isSheetsCopilotStreaming: StateFlow<Boolean> = _isSheetsCopilotStreaming.asStateFlow()

    val isSupabaseConfigured: Boolean
        get() = supabaseRepository.isConfigured()

    val supabaseSchemaSql: String
        get() = supabaseRepository.getSchemaSql()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                gymRepository.ensureGymAccountInitialized(user)
            }
        }
    }

    fun generateAiWorkoutAndBriefing(
        goal: String,
        difficulty: String,
        equipment: String,
        targetMuscles: String,
        durationMinutes: Int,
        focusNotes: String,
        member: GymMember?
    ) {
        viewModelScope.launch {
            _workoutGenState.value = AiTaskState.Loading
            _liveBriefingState.value = AiTaskState.Loading

            // Launch real-time streaming coach briefing in parallel
            val streamJob = launch {
                try {
                    aiCoachRepository.streamLiveCoachBriefing(
                        goal = goal,
                        difficulty = difficulty,
                        equipment = equipment,
                        targetMuscles = targetMuscles,
                        durationMinutes = durationMinutes,
                        memberName = member?.fullName
                    ).collect { partial ->
                        _liveBriefingState.value = AiTaskState.Streaming(partial)
                    }
                    val finalBrief = (_liveBriefingState.value as? AiTaskState.Streaming)?.text.orEmpty()
                    if (finalBrief.isNotBlank()) {
                        _liveBriefingState.value = AiTaskState.Success(finalBrief)
                    } else {
                        _liveBriefingState.value = AiTaskState.Idle
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _liveBriefingState.value = AiTaskState.Error(e.localizedMessage ?: "Briefing unavailable")
                }
            }

            val result = aiCoachRepository.generatePersonalizedWorkout(
                goal = goal,
                difficulty = difficulty,
                equipment = equipment,
                targetMuscles = targetMuscles,
                durationMinutes = durationMinutes,
                focusNotes = focusNotes,
                member = member
            )
            result.onSuccess { routine ->
                _workoutGenState.value = AiTaskState.Success(routine)
            }.onFailure { err ->
                streamJob.cancel()
                _workoutGenState.value = AiTaskState.Error(err.message ?: "Failed to generate workout.")
            }
        }
    }

    fun saveGeneratedRoutine(routine: WorkoutRoutine) {
        viewModelScope.launch {
            _isBusyAction.value = true
            gymRepository.saveWorkoutRoutine(routine)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Saved \"${routine.title}\" to Workout Library"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Could not save workout routine", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun toggleRoutineExercise(routine: WorkoutRoutine, index: Int) {
        if (routine.id.isBlank() || index !in routine.exercises.indices) return
        val updated = routine.exercises.mapIndexed { idx, ex ->
            if (idx == index) ex.copy(completed = !ex.completed) else ex
        }
        viewModelScope.launch {
            gymRepository.updateRoutineExercisesAndCompletion(
                routineId = routine.id,
                exercises = updated,
                completedSessions = routine.completedSessions
            )
        }
    }

    fun completeWorkoutSession(routine: WorkoutRoutine, assignedMember: GymMember?) {
        if (routine.id.isBlank()) return
        viewModelScope.launch {
            _isBusyAction.value = true
            val resetExercises = routine.exercises.map { it.copy(completed = false) }
            gymRepository.updateRoutineExercisesAndCompletion(
                routineId = routine.id,
                exercises = resetExercises,
                completedSessions = routine.completedSessions + 1L
            ).onSuccess {
                if (assignedMember != null) {
                    gymRepository.logMemberWorkoutProgress(assignedMember)
                }
                _events.tryEmit(UiEvent.Banner("Session logged! Total completions: ${routine.completedSessions + 1}"))
            }.onFailure {
                _events.tryEmit(UiEvent.Banner(it.message ?: "Failed to log workout session", isAlert = true))
            }
            _isBusyAction.value = false
        }
    }

    fun deleteWorkoutRoutine(routineId: String) {
        viewModelScope.launch {
            gymRepository.deleteWorkoutRoutine(routineId)
        }
    }

    fun sendCoachChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _isChatStreaming.value) return
        val historyPairs = _chatMessages.value.map { it.isUser to it.text }
        val userMsg = CoachChatMessage(UUID.randomUUID().toString(), true, clean)
        val replyId = UUID.randomUUID().toString()
        _chatMessages.value = _chatMessages.value + userMsg + CoachChatMessage(replyId, false, "...")
        _isChatStreaming.value = true

        viewModelScope.launch {
            try {
                aiCoachRepository.streamCoachChatReply(historyPairs, clean).collect { partial ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = partial) else msg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == replyId) {
                        msg.copy(text = "Coach connection error: ${e.localizedMessage ?: "Please try again."}")
                    } else msg
                }
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun generateAndSaveNutritionPlan(
        dietGoal: String,
        dietPreference: String,
        bodyWeightKg: Double,
        activityLevel: String,
        member: GymMember?,
        autoSave: Boolean = true
    ) {
        viewModelScope.launch {
            _nutritionGenState.value = AiTaskState.Loading
            aiCoachRepository.generateNutritionPlan(
                dietGoal = dietGoal,
                dietPreference = dietPreference,
                bodyWeightKg = bodyWeightKg,
                activityLevel = activityLevel,
                member = member
            ).onSuccess { plan ->
                _nutritionGenState.value = AiTaskState.Success(plan)
                if (autoSave) {
                    gymRepository.saveNutritionPlan(plan)
                        .onSuccess {
                            _events.tryEmit(UiEvent.Banner("AI Nutrition Plan \"${plan.title}\" saved"))
                        }
                }
            }.onFailure { err ->
                _nutritionGenState.value = AiTaskState.Error(err.message ?: "Failed to build meal plan")
            }
        }
    }

    fun updateHydration(plan: NutritionPlan, deltaLiters: Double) {
        if (plan.id.isBlank()) return
        val next = (plan.hydrationCurrentLiters + deltaLiters).coerceIn(0.0, 10.0)
        viewModelScope.launch {
            gymRepository.updateNutritionHydrationAndAdherence(plan.id, next, plan.adherencePercent)
        }
    }

    fun updateNutritionAdherence(plan: NutritionPlan, adherencePercent: Long) {
        if (plan.id.isBlank()) return
        viewModelScope.launch {
            gymRepository.updateNutritionHydrationAndAdherence(
                plan.id,
                plan.hydrationCurrentLiters,
                adherencePercent.coerceIn(0L, 100L)
            )
        }
    }

    fun deleteNutritionPlan(planId: String) {
        viewModelScope.launch {
            gymRepository.deleteNutritionPlan(planId)
        }
    }

    fun scanMealPhoto(bitmap: Bitmap, dietGoal: String) {
        viewModelScope.launch {
            _mealScanState.value = AiTaskState.Loading
            aiCoachRepository.analyzeMealPhoto(bitmap, dietGoal)
                .onSuccess { insight ->
                    _mealScanState.value = AiTaskState.Success(insight)
                }
                .onFailure { err ->
                    _mealScanState.value = AiTaskState.Error(err.message ?: "Failed to analyze meal photo")
                }
        }
    }

    fun addScannedMealToActivePlan(plan: NutritionPlan, insight: ScannedMealInsight) {
        if (plan.id.isBlank()) {
            _events.tryEmit(UiEvent.Banner("Generate and save a nutrition plan first.", isAlert = true))
            return
        }
        viewModelScope.launch {
            _isBusyAction.value = true
            val meal = MealItem(
                slot = "Scanned Meal",
                name = insight.dishName.take(100),
                calories = insight.estimatedCalories.coerceIn(50L, 3000L),
                proteinGrams = insight.proteinGrams.coerceIn(0L, 300L),
                carbsGrams = insight.carbsGrams.coerceIn(0L, 400L),
                fatsGrams = insight.fatsGrams.coerceIn(0L, 200L),
                notes = "Score ${insight.healthScore}/10 • ${insight.coachTip}".take(200)
            )
            gymRepository.appendScannedMealToPlan(plan, meal)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Added \"${insight.dishName}\" to ${plan.title}"))
                }
                .onFailure { err ->
                    _events.tryEmit(UiEvent.Banner(err.message ?: "Could not append meal to plan", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun saveMember(member: GymMember) {
        viewModelScope.launch {
            _isBusyAction.value = true
            gymRepository.saveMember(member)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Member \"${member.fullName}\" saved"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Failed to save member", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun updateMemberStatus(member: GymMember, status: MemberStatus, followUpNote: String) {
        viewModelScope.launch {
            gymRepository.updateMemberStatusAndFollowUp(member.id, status, followUpNote)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("${member.fullName} updated to ${status.label}"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Status update failed", isAlert = true))
                }
        }
    }

    fun logMemberProgress(member: GymMember) {
        viewModelScope.launch {
            gymRepository.logMemberWorkoutProgress(member)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Logged workout progress for ${member.fullName}"))
                }
        }
    }

    fun deleteMember(member: GymMember) {
        viewModelScope.launch {
            gymRepository.deleteMember(member.id)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Removed ${member.fullName}"))
                }
        }
    }

    fun processPayment(
        context: Context,
        member: GymMember,
        amountCents: Long,
        method: PaymentMethod,
        pendingTransactionId: String? = null
    ) {
        val account = (gymAccountState.value as? UiState.Success)?.data
        val currency = account?.currencySymbol ?: "$"
        val alertsEnabled = account?.ownerTransactionAlerts ?: true

        viewModelScope.launch {
            _isBusyAction.value = true
            gymRepository.processSecurePayment(
                member = member,
                amountCents = amountCents,
                method = method,
                pendingTransactionId = pendingTransactionId,
                currencySymbol = currency
            ).onSuccess { ownerAlert ->
                if (alertsEnabled) {
                    NotificationHelper.showOwnerAlert(
                        context = context,
                        title = ownerAlert.title,
                        message = ownerAlert.message
                    )
                }
                _events.tryEmit(
                    UiEvent.Banner(
                        message = "Owner Alert: ${ownerAlert.title} • ${member.fullName} (${method.label})",
                        isAlert = true
                    )
                )
            }.onFailure { err ->
                _events.tryEmit(UiEvent.Banner(err.message ?: "Payment processing failed", isAlert = true))
            }
            _isBusyAction.value = false
        }
    }

    fun createPendingInvoice(member: GymMember, amountCents: Long, description: String) {
        val account = (gymAccountState.value as? UiState.Success)?.data
        val currency = account?.currencySymbol ?: "$"
        viewModelScope.launch {
            _isBusyAction.value = true
            gymRepository.createPendingInvoice(member, amountCents, description, currency)
                .onSuccess {
                    _events.tryEmit(
                        UiEvent.Banner("Pending payment alert created for ${member.fullName} (${formatCurrency(amountCents, currency)})")
                    )
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Failed to create invoice", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun sendBillingReminder(context: Context, member: GymMember, pendingTx: PaymentTransaction? = null) {
        val account = (gymAccountState.value as? UiState.Success)?.data
        val currency = account?.currencySymbol ?: "$"
        viewModelScope.launch {
            gymRepository.sendBillingReminder(member, pendingTx, currency)
                .onSuccess { notif ->
                    NotificationHelper.showOwnerAlert(context, notif.title, notif.message)
                    _events.tryEmit(UiEvent.Banner("Billing reminder sent to ${member.fullName}"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Reminder failed", isAlert = true))
                }
        }
    }

    fun runAutomatedBillingReminders(context: Context, members: List<GymMember>, transactions: List<PaymentTransaction>) {
        val pendingMembers = members.filter { it.paymentStatus != "PAID" }
        if (pendingMembers.isEmpty()) {
            _events.tryEmit(UiEvent.Banner("All member accounts are currently paid up!"))
            return
        }
        val account = (gymAccountState.value as? UiState.Success)?.data
        val currency = account?.currencySymbol ?: "$"
        viewModelScope.launch {
            _isBusyAction.value = true
            var count = 0
            for (member in pendingMembers) {
                val pendingTx = transactions.firstOrNull {
                    it.memberId == member.id && it.txStatus == TxStatus.PENDING.name
                }
                if (gymRepository.sendBillingReminder(member, pendingTx, currency).isSuccess) {
                    count++
                }
            }
            NotificationHelper.showOwnerAlert(
                context,
                "Automated Billing Reminders Dispatched",
                "Sent $count automated payment reminder(s) to members with pending dues."
            )
            _events.tryEmit(UiEvent.Banner("Dispatched $count automated billing reminder(s)"))
            _isBusyAction.value = false
        }
    }

    fun dispatchAutomatedExpiryEmails(
        context: Context,
        expiringMembers: List<GymMember>,
        openSingleEmailComposer: Boolean = false
    ) {
        if (expiringMembers.isEmpty()) {
            _events.tryEmit(UiEvent.Banner("No memberships expiring within 7 days."))
            return
        }
        val gymName = (gymAccountState.value as? UiState.Success)?.data?.gymName ?: "IronPulse Studio"

        viewModelScope.launch {
            _isBusyAction.value = true
            var dispatched = 0
            var lastDraft: Triple<String, String, String>? = null
            for (member in expiringMembers) {
                val draftResult = aiCoachRepository.generateRetentionEmailCopy(gymName, member)
                val body = draftResult.getOrElse {
                    val daysLeft = member.daysUntilExpiry()
                    val statusText = if (daysLeft < 0) "expired ${-daysLeft} day(s) ago" else "expires in $daysLeft day(s)"
                    "Hi ${member.fullName}, your ${member.planName} membership at $gymName $statusText. You've completed ${member.workoutsCompleted} workouts so far—renew today to keep your training streak alive!"
                }
                if (gymRepository.logExpiryRetentionEmail(member, body).isSuccess) {
                    dispatched++
                    lastDraft = Triple(
                        member.email,
                        "Renew your $gymName ${member.planName} membership",
                        body
                    )
                }
            }
            NotificationHelper.showOwnerAlert(
                context,
                "Automated Expiry Emails Sent ($dispatched)",
                "Retention emails logged & queued for $dispatched expiring membership(s)."
            )
            _events.tryEmit(UiEvent.Banner("Sent $dispatched automated expiry retention email(s)"))
            if (openSingleEmailComposer && lastDraft != null) {
                _events.tryEmit(UiEvent.OpenEmail(lastDraft.first, lastDraft.second, lastDraft.third))
            }
            _isBusyAction.value = false
        }
    }

    fun updateGymSettings(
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
    ) {
        viewModelScope.launch {
            _isBusyAction.value = true
            gymRepository.updateGymAccountSettings(
                gymName = gymName,
                ownerName = ownerName,
                ownerEmail = ownerEmail,
                currencySymbol = currencySymbol,
                monthlyTargetCents = monthlyTargetCents,
                gymCapacity = gymCapacity,
                upiId = upiId,
                autoBillingReminders = autoBillingReminders,
                autoExpiryEmails = autoExpiryEmails,
                ownerTransactionAlerts = ownerTransactionAlerts
            ).onSuccess {
                _events.tryEmit(UiEvent.Banner("Gym account & automation settings saved"))
            }.onFailure {
                _events.tryEmit(UiEvent.Banner(it.message ?: "Failed to update settings", isAlert = true))
            }
            _isBusyAction.value = false
        }
    }

    fun toggleMemberCheckInOut(member: GymMember, method: String = "QR_SCAN") {
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val currentCheckedIn = members.count { it.checkedIn }
        viewModelScope.launch {
            gymOperationsRepository.toggleMemberCheckInOut(member, method, currentCheckedIn)
                .onSuccess { nowIn ->
                    val actionWord = if (nowIn) "checked in" else "checked out"
                    _events.tryEmit(UiEvent.Banner("${member.fullName} $actionWord • Crowd updated"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Check-in update failed", isAlert = true))
                }
        }
    }

    fun checkInByQrToken(rawToken: String) {
        val clean = rawToken.trim()
        if (clean.isEmpty()) return
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val matched = members.firstOrNull {
            it.effectiveQrPayload().equals(clean, ignoreCase = true) ||
                it.id.equals(clean, ignoreCase = true) ||
                it.fullName.equals(clean, ignoreCase = true)
        }
        if (matched == null) {
            _events.tryEmit(UiEvent.Banner("No member matched QR pass \"$clean\"", isAlert = true))
            return
        }
        toggleMemberCheckInOut(matched, method = "QR_SCAN")
    }

    fun saveTrainer(trainer: Trainer) {
        viewModelScope.launch {
            _isBusyAction.value = true
            gymOperationsRepository.saveTrainer(trainer)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Trainer \"${trainer.fullName}\" saved"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Failed to save trainer", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun deleteTrainer(trainer: Trainer) {
        viewModelScope.launch {
            gymOperationsRepository.deleteTrainer(trainer.id)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Removed trainer ${trainer.fullName}"))
                }
        }
    }

    fun assignTrainerToMember(member: GymMember, trainer: Trainer?) {
        viewModelScope.launch {
            gymOperationsRepository.assignTrainerToMember(member.id, trainer)
                .onSuccess {
                    val msg = if (trainer != null) {
                        "Assigned ${trainer.fullName} to ${member.fullName}"
                    } else {
                        "Cleared trainer assignment for ${member.fullName}"
                    }
                    _events.tryEmit(UiEvent.Banner(msg))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Assignment failed", isAlert = true))
                }
        }
    }

    fun logBodyProgress(entry: BodyProgressEntry) {
        viewModelScope.launch {
            _isBusyAction.value = true
            gymOperationsRepository.saveBodyProgress(entry)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Logged ${entry.weekLabel} • BMI ${entry.bmi}"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Failed to log body metrics", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun deleteBodyProgress(progressId: String) {
        viewModelScope.launch {
            gymOperationsRepository.deleteBodyProgress(progressId)
        }
    }

    fun syncToGoogleSheets(accessToken: String) {
        val account = (gymAccountState.value as? UiState.Success)?.data
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
        val transactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val progress = (progressState.value as? UiState.Success)?.data.orEmpty()
        val trainers = (trainersState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _isSyncingSheets.value = true
            googleSheetsRepository.createOrSyncGymSpreadsheet(
                accessToken = accessToken,
                gymName = account?.gymName ?: "IronPulse Studio",
                currencySymbol = account?.currencySymbol ?: "$",
                existingSheetId = account?.googleSheetId.orEmpty(),
                members = members,
                attendance = attendance,
                transactions = transactions,
                progress = progress,
                trainers = trainers
            ).onSuccess { result ->
                gymOperationsRepository.updateGoogleSheetInfo(result.sheetId, result.sheetUrl)
                _events.tryEmit(
                    UiEvent.Banner("Synced ${result.totalRowsSynced} records across 6 Google Sheet tabs")
                )
            }.onFailure { err ->
                _events.tryEmit(
                    UiEvent.Banner(err.message ?: "Google Sheets sync failed", isAlert = true)
                )
            }
            _isSyncingSheets.value = false
        }
    }

    fun connectExistingGoogleSheet(rawUrlOrId: String) {
        val sheetId = extractGoogleSheetId(rawUrlOrId)
        if (sheetId.isBlank()) {
            _events.tryEmit(UiEvent.Banner("Paste a valid Google Sheets URL or Spreadsheet ID.", isAlert = true))
            return
        }
        val normalizedUrl = "https://docs.google.com/spreadsheets/d/$sheetId"
        viewModelScope.launch {
            _isBusyAction.value = true
            gymOperationsRepository.updateGoogleSheetInfo(sheetId, normalizedUrl)
                .onSuccess {
                    _events.tryEmit(UiEvent.Banner("Connected Google Sheet ($sheetId)"))
                }
                .onFailure { err ->
                    _events.tryEmit(UiEvent.Banner(err.message ?: "Could not save Google Sheet link", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }

    fun importCustomersFromGoogleSheet(accessToken: String, rawUrlOrId: String = "") {
        val account = (gymAccountState.value as? UiState.Success)?.data
        val targetId = extractGoogleSheetId(rawUrlOrId).ifBlank { account?.googleSheetId.orEmpty() }
        if (targetId.isBlank()) {
            _events.tryEmit(UiEvent.Banner("Connect or create a Google Sheet first before pulling customers.", isAlert = true))
            return
        }
        val existingMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isSyncingSheets.value = true
            googleSheetsRepository.importCustomersFromGoogleSheet(
                accessToken = accessToken,
                spreadsheetId = targetId
            ).onSuccess { importRes ->
                gymOperationsRepository.updateGoogleSheetInfo(importRes.sheetId, importRes.sheetUrl)
                val (added, updated) = upsertImportedCustomers(importRes.parsedMembers, existingMembers)
                _events.tryEmit(
                    UiEvent.Banner(
                        "Pulled from '${importRes.tabUsed}': $added added, $updated updated (${importRes.skippedRows} skipped)"
                    )
                )
            }.onFailure { err ->
                _events.tryEmit(UiEvent.Banner(err.message ?: "Google Sheets import failed", isAlert = true))
            }
            _isSyncingSheets.value = false
        }
    }

    fun importCustomersFromCsv(rawCsv: String) {
        val parsed = GoogleSheetsRepository.parseCustomerCsvText(rawCsv)
        if (parsed.isEmpty()) {
            _events.tryEmit(UiEvent.Banner("No valid customer rows found. Include at least Name and Email.", isAlert = true))
            return
        }
        val existingMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusyAction.value = true
            val (added, updated) = upsertImportedCustomers(parsed, existingMembers)
            _events.tryEmit(UiEvent.Banner("Customer import complete: $added added, $updated updated"))
            _isBusyAction.value = false
        }
    }

    private suspend fun upsertImportedCustomers(
        imported: List<GymMember>,
        existingMembers: List<GymMember>
    ): Pair<Int, Int> {
        var added = 0
        var updated = 0
        imported.forEach { candidate ->
            val match = existingMembers.firstOrNull {
                it.email.equals(candidate.email, ignoreCase = true) ||
                    (candidate.phone.length >= 7 && it.phone.filter { c -> c.isDigit() } == candidate.phone.filter { c -> c.isDigit() })
            }
            val merged = if (match != null) {
                match.copy(
                    fullName = candidate.fullName,
                    phone = candidate.phone.ifBlank { match.phone },
                    planName = candidate.planName.ifBlank { match.planName },
                    monthlyFeeCents = if (candidate.monthlyFeeCents > 0L) candidate.monthlyFeeCents else match.monthlyFeeCents,
                    fitnessGoal = candidate.fitnessGoal.ifBlank { match.fitnessGoal },
                    memberStatus = candidate.memberStatus,
                    paymentStatus = candidate.paymentStatus
                )
            } else {
                candidate
            }
            if (gymRepository.saveMember(merged).isSuccess) {
                if (match != null) updated++ else added++
            }
        }
        return added to updated
    }

    fun analyzeCustomerPortfolioWithAi() {
        val account = (gymAccountState.value as? UiState.Success)?.data
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val transactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
        if (members.isEmpty()) {
            _events.tryEmit(UiEvent.Banner("Add or import at least one customer before running AI audit.", isAlert = true))
            return
        }
        viewModelScope.launch {
            _portfolioAiState.value = AiTaskState.Loading
            aiCoachRepository.analyzeCustomerPortfolio(
                gymName = account?.gymName ?: "IronPulse Studio",
                currencySymbol = account?.currencySymbol ?: "$",
                members = members,
                transactions = transactions,
                attendance = attendance
            ).onSuccess { report ->
                _portfolioAiState.value = AiTaskState.Success(report)
            }.onFailure { err ->
                _portfolioAiState.value = AiTaskState.Error(err.message ?: "AI audit failed")
            }
        }
    }

    fun sendCustomerCopilotMessage(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _isSheetsCopilotStreaming.value) return
        val account = (gymAccountState.value as? UiState.Success)?.data
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val transactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()

        val history = _sheetsCopilotMessages.value.map { it.isUser to it.text }
        val userMsg = CoachChatMessage(UUID.randomUUID().toString(), true, clean)
        val replyId = UUID.randomUUID().toString()
        _sheetsCopilotMessages.value = _sheetsCopilotMessages.value + userMsg + CoachChatMessage(replyId, false, "...")
        _isSheetsCopilotStreaming.value = true

        viewModelScope.launch {
            try {
                aiCoachRepository.streamCustomerDataCopilot(
                    gymName = account?.gymName ?: "IronPulse Studio",
                    currencySymbol = account?.currencySymbol ?: "$",
                    sheetUrl = account?.googleSheetUrl.orEmpty(),
                    members = members,
                    transactions = transactions,
                    historyPairs = history,
                    userQuestion = clean
                ).collect { partial ->
                    _sheetsCopilotMessages.value = _sheetsCopilotMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = partial) else msg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sheetsCopilotMessages.value = _sheetsCopilotMessages.value.map { msg ->
                    if (msg.id == replyId) {
                        msg.copy(text = "AI Copilot error: ${e.localizedMessage ?: "Please try again."}")
                    } else msg
                }
            } finally {
                _isSheetsCopilotStreaming.value = false
            }
        }
    }

    fun syncToSupabase() {
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
        val transactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val progress = (progressState.value as? UiState.Success)?.data.orEmpty()
        val trainers = (trainersState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _isSyncingSupabase.value = true
            supabaseRepository.syncGymData(
                ownerUserId = currentUserId,
                members = members,
                attendance = attendance,
                transactions = transactions,
                progress = progress,
                trainers = trainers
            ).onSuccess { res ->
                gymOperationsRepository.updateSupabaseSyncTimestamp(res.syncedAtMs)
                _events.tryEmit(
                    UiEvent.Banner("Synced ${res.totalRecordsSynced} records to Supabase PostgreSQL")
                )
            }.onFailure { err ->
                _events.tryEmit(
                    UiEvent.Banner(err.message ?: "Supabase sync failed", isAlert = true)
                )
            }
            _isSyncingSupabase.value = false
        }
    }

    fun testSupabaseConnection() {
        viewModelScope.launch {
            _isSyncingSupabase.value = true
            supabaseRepository.testConnection()
                .onSuccess { msg -> _events.tryEmit(UiEvent.Banner(msg)) }
                .onFailure { err -> _events.tryEmit(UiEvent.Banner(err.message ?: "Supabase check failed", isAlert = true)) }
            _isSyncingSupabase.value = false
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            gymRepository.markNotificationRead(notificationId)
        }
    }

    fun loadSampleGymRoster() {
        viewModelScope.launch {
            _isBusyAction.value = true
            gymRepository.seedDemoGymRoster()
                .onSuccess { count ->
                    _events.tryEmit(UiEvent.Banner("Added $count starter members, trainers & progress history"))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Banner(it.message ?: "Could not load sample roster", isAlert = true))
                }
            _isBusyAction.value = false
        }
    }
}
