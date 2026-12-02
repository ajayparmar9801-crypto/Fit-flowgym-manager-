package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AttendanceRecord
import com.example.data.model.CustomerAiInsight
import com.example.data.model.CustomerRiskLevel
import com.example.data.model.GymMember
import com.example.data.model.MealItem
import com.example.data.model.NutritionPlan
import com.example.data.model.PaymentTransaction
import com.example.data.model.PortfolioAiReport
import com.example.data.model.ScannedMealInsight
import com.example.data.model.TxStatus
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutRoutine
import com.example.data.model.formatCurrency
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepository"

class AiCoachRepository {

    private val streamingCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "You are IronPulse AI, an elite strength, conditioning, and sports nutrition coach. " +
                        "Provide crisp, motivating, evidence-based fitness coaching with actionable form cues, " +
                        "progressive overload advice, and recovery guidance. Keep answers structured and concise."
                )
            }
        )
    }

    private val liteEmailModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite")
    }

    private val workoutSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy, motivating workout routine title"),
            "estimatedCalories" to Schema.integer(description = "Estimated total calories burned"),
            "coachTip" to Schema.string(description = "Concise real-time coaching tip for tempo, breathing, or progression"),
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Exercise name"),
                        "sets" to Schema.integer(description = "Number of working sets"),
                        "reps" to Schema.string(description = "Rep range or time e.g. 8-10 or 45s"),
                        "restSeconds" to Schema.integer(description = "Rest duration in seconds"),
                        "cue" to Schema.string(description = "Key form cue")
                    )
                ),
                description = "5 to 7 structured exercises ordered from compound to accessory"
            )
        )
    )

    private val workoutJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = workoutSchema
            }
        )
    }

    private val nutritionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short descriptive nutrition plan title"),
            "dailyCalories" to Schema.integer(description = "Target daily kcal"),
            "proteinGrams" to Schema.integer(description = "Daily protein target in grams"),
            "carbsGrams" to Schema.integer(description = "Daily carbohydrate target in grams"),
            "fatsGrams" to Schema.integer(description = "Daily healthy fats target in grams"),
            "waterLiters" to Schema.double(description = "Daily water intake goal in liters"),
            "meals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slot" to Schema.string(description = "Meal timing e.g. Breakfast, Pre-Workout, Lunch, Dinner"),
                        "name" to Schema.string(description = "Dish or meal title"),
                        "calories" to Schema.integer(description = "Meal calories"),
                        "proteinGrams" to Schema.integer(description = "Meal protein in grams"),
                        "carbsGrams" to Schema.integer(description = "Meal carbs in grams"),
                        "fatsGrams" to Schema.integer(description = "Meal fats in grams"),
                        "notes" to Schema.string(description = "Quick ingredients and timing tip")
                    )
                ),
                description = "4 to 5 balanced meals covering the full day"
            )
        )
    )

    private val nutritionJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = nutritionSchema
            }
        )
    }

    private val portfolioReportSchema = Schema.obj(
        properties = mapOf(
            "healthScore" to Schema.integer(description = "Overall studio customer health score 0 to 100"),
            "executiveSummary" to Schema.string(description = "Concise 2-3 sentence executive summary of retention, billing, and engagement"),
            "predictedMonthlyRevenue" to Schema.string(description = "Short projected monthly revenue string with currency"),
            "topGrowthOpportunity" to Schema.string(description = "Single highest-impact revenue or retention lever"),
            "customerInsights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "memberName" to Schema.string(description = "Customer full name"),
                        "email" to Schema.string(description = "Customer email"),
                        "riskLevel" to Schema.string(description = "HIGH, MEDIUM, or LOW"),
                        "reason" to Schema.string(description = "Why this customer needs attention or upsell"),
                        "recommendedAction" to Schema.string(description = "Specific action for the gym owner"),
                        "outreachMessage" to Schema.string(description = "Ready-to-send short personalized WhatsApp or email message")
                    )
                ),
                description = "Up to 8 prioritized customer retention and upsell recommendations"
            )
        )
    )

    private val portfolioJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = portfolioReportSchema
            }
        )
    }

    private val dataCopilotModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "You are IronPulse AI Executive Analyst & Google Sheets Copilot. " +
                        "You analyze live gym customer data, churn risk, payments, and Google Sheets formulas. " +
                        "Provide crisp, high-signal business recommendations, exact Google Sheets formulas when asked, " +
                        "and ready-to-send customer outreach scripts."
                )
            }
        )
    }

    private val mealScanSchema = Schema.obj(
        properties = mapOf(
            "dishName" to Schema.string(description = "Detected meal or food dish title"),
            "estimatedCalories" to Schema.integer(description = "Estimated calories in kcal"),
            "proteinGrams" to Schema.integer(description = "Estimated protein in grams"),
            "carbsGrams" to Schema.integer(description = "Estimated carbohydrates in grams"),
            "fatsGrams" to Schema.integer(description = "Estimated dietary fats in grams"),
            "healthScore" to Schema.integer(description = "Athletic nutrition score from 1 to 10"),
            "coachTip" to Schema.string(description = "Actionable 1-2 sentence macro optimization tip")
        )
    )

    private val mealScanJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealScanSchema
            }
        )
    }

    fun streamLiveCoachBriefing(
        goal: String,
        difficulty: String,
        equipment: String,
        targetMuscles: String,
        durationMinutes: Int,
        memberName: String?
    ): Flow<String> = flow {
        val targetAudience = if (!memberName.isNullOrBlank()) "for athlete $memberName" else "for today's session"
        val prompt = """
            Give a punchy 3-sentence real-time pre-workout briefing $targetAudience:
            Goal: $goal | Level: $difficulty | Equipment: $equipment | Focus: $targetMuscles | Duration: $durationMinutes min.
            Include warm-up focus, primary intensity cue, and recovery tip.
        """.trimIndent()
        val sb = StringBuilder()
        withTimeout(45_000L) {
            streamingCoachModel.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    emit(sb.toString())
                }
            }
        }
    }

    suspend fun generatePersonalizedWorkout(
        goal: String,
        difficulty: String,
        equipment: String,
        targetMuscles: String,
        durationMinutes: Int,
        focusNotes: String,
        member: GymMember?
    ): Result<WorkoutRoutine> {
        return try {
            val athleteContext = member?.let {
                "Assigned to gym member ${it.fullName} (weight ${it.weightKg}kg, completed ${it.workoutsCompleted} workouts, goal: ${it.fitnessGoal})."
            } ?: "General athlete profile."

            val prompt = """
                Build a personalized workout routine in JSON.
                $athleteContext
                Fitness Goal: $goal
                Difficulty: $difficulty
                Available Equipment: $equipment
                Target Muscle Group: $targetMuscles
                Session Duration: $durationMinutes minutes
                Extra Focus/Constraints: ${focusNotes.ifBlank { "None" }}
            """.trimIndent()

            val response = withTimeout(60_000L) {
                workoutJsonModel.generateContent(prompt)
            }
            val jsonString = response.text ?: throw IllegalStateException("AI Coach returned an empty response.")
            val json = JSONObject(jsonString)

            val exercisesJson = json.getJSONArray("exercises")
            val exercises = (0 until exercisesJson.length()).map { idx ->
                val item = exercisesJson.getJSONObject(idx)
                WorkoutExercise(
                    name = item.getString("name").take(80),
                    sets = item.optLong("sets", 3L).coerceIn(1L, 12L),
                    reps = item.optString("reps", "10-12").take(30),
                    restSeconds = item.optLong("restSeconds", 60L).coerceIn(15L, 300L),
                    cue = item.optString("cue", "").take(180),
                    completed = false
                )
            }

            Result.success(
                WorkoutRoutine(
                    title = json.getString("title").take(100),
                    fitnessGoal = goal.take(60),
                    difficulty = difficulty.take(30),
                    durationMinutes = durationMinutes.toLong().coerceIn(5L, 240L),
                    targetMuscles = targetMuscles.take(100),
                    estimatedCalories = json.optLong("estimatedCalories", 350L).coerceIn(50L, 3000L),
                    memberId = member?.id.orEmpty(),
                    memberName = member?.fullName.orEmpty(),
                    coachTip = json.optString("coachTip", "Control every eccentric rep and track progressive overload.").take(400),
                    exercises = exercises,
                    completedSessions = 0L
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Workout generation timed out", e)
            Result.failure(Exception("AI Coach timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Workout generation failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate workout routine."))
        }
    }

    suspend fun generateNutritionPlan(
        dietGoal: String,
        dietPreference: String,
        bodyWeightKg: Double,
        activityLevel: String,
        member: GymMember?
    ): Result<NutritionPlan> {
        return try {
            val athleteInfo = member?.let {
                "Member ${it.fullName}, current weight ${it.weightKg}kg, goal: ${it.fitnessGoal}."
            } ?: "Athlete weight ${bodyWeightKg}kg."

            val prompt = """
                Design a daily precision nutrition and macro plan in JSON.
                $athleteInfo
                Dietary Goal: $dietGoal
                Dietary Preference: $dietPreference
                Training Activity Level: $activityLevel
            """.trimIndent()

            val response = withTimeout(60_000L) {
                nutritionJsonModel.generateContent(prompt)
            }
            val jsonString = response.text ?: throw IllegalStateException("AI Nutritionist returned an empty response.")
            val json = JSONObject(jsonString)

            val mealsJson = json.getJSONArray("meals")
            val meals = (0 until mealsJson.length()).map { idx ->
                val item = mealsJson.getJSONObject(idx)
                MealItem(
                    slot = item.getString("slot").take(40),
                    name = item.getString("name").take(100),
                    calories = item.optLong("calories", 500L).coerceIn(50L, 3000L),
                    proteinGrams = item.optLong("proteinGrams", 35L).coerceIn(0L, 300L),
                    carbsGrams = item.optLong("carbsGrams", 45L).coerceIn(0L, 400L),
                    fatsGrams = item.optLong("fatsGrams", 15L).coerceIn(0L, 200L),
                    notes = item.optString("notes", "").take(200)
                )
            }

            Result.success(
                NutritionPlan(
                    title = json.getString("title").take(100),
                    dietGoal = dietGoal.take(60),
                    dietPreference = dietPreference.take(60),
                    dailyCalories = json.optLong("dailyCalories", 2400L).coerceIn(800L, 8000L),
                    proteinGrams = json.optLong("proteinGrams", 175L).coerceIn(10L, 600L),
                    carbsGrams = json.optLong("carbsGrams", 230L).coerceIn(0L, 1000L),
                    fatsGrams = json.optLong("fatsGrams", 70L).coerceIn(10L, 400L),
                    waterLiters = json.optDouble("waterLiters", 3.5).coerceIn(0.5, 10.0),
                    hydrationCurrentLiters = 0.5,
                    meals = meals,
                    adherencePercent = 100L,
                    memberId = member?.id.orEmpty(),
                    memberName = member?.fullName.orEmpty()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Nutrition generation timed out", e)
            Result.failure(Exception("AI Nutritionist timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Nutrition generation failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate nutrition plan."))
        }
    }

    fun streamCoachChatReply(
        historyPairs: List<Pair<Boolean, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val chatHistory = historyPairs.takeLast(8).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }
        val chat = streamingCoachModel.startChat(history = chatHistory)
        val sb = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(userMessage).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    emit(sb.toString())
                }
            }
        }
    }

    suspend fun generateRetentionEmailCopy(
        gymName: String,
        member: GymMember
    ): Result<String> {
        return try {
            val daysLeft = member.daysUntilExpiry()
            val statusPhrase = if (daysLeft < 0) {
                "expired ${-daysLeft} day(s) ago"
            } else {
                "expires in $daysLeft day(s)"
            }
            val prompt = """
                Write a warm, concise 3-sentence retention email body from $gymName to member ${member.fullName}.
                Their ${member.planName} membership $statusPhrase. They have completed ${member.workoutsCompleted} workouts toward their ${member.fitnessGoal} goal.
                Encourage them to renew seamlessly and keep their momentum going. No subject line, plain text only, under 450 characters.
            """.trimIndent()
            val response = withTimeout(30_000L) {
                liteEmailModel.generateContent(prompt)
            }
            val body = response.text?.trim().orEmpty()
            if (body.isBlank()) {
                Result.failure(Exception("Empty email draft generated."))
            } else {
                Result.success(body.take(480))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Retention email generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeCustomerPortfolio(
        gymName: String,
        currencySymbol: String,
        members: List<GymMember>,
        transactions: List<PaymentTransaction>,
        attendance: List<AttendanceRecord>
    ): Result<PortfolioAiReport> {
        return try {
            val paidCents = transactions.filter { it.statusEnum == TxStatus.PAID }.sumOf { it.amountCents }
            val pendingCents = transactions.filter { it.statusEnum == TxStatus.PENDING }.sumOf { it.amountCents }
            val customerDigest = members.take(25).joinToString("\n") { m ->
                "- ${m.fullName} | ${m.email} | Plan:${m.planName} | Fee:${formatCurrency(m.monthlyFeeCents, currencySymbol)} | Status:${m.memberStatus} | Billing:${m.paymentStatus} | DaysLeft:${m.daysUntilExpiry()} | Workouts:${m.workoutsCompleted} | Progress:${m.progressPercent}% | Trainer:${m.assignedTrainerName.ifBlank { "None" }}"
            }.ifBlank { "No members yet." }

            val prompt = """
                Analyze this customer portfolio for "$gymName" and output JSON.
                Paid Revenue: ${formatCurrency(paidCents, currencySymbol)} | Pending Dues: ${formatCurrency(pendingCents, currencySymbol)} | Recent Check-ins: ${attendance.size}.
                Customers (${members.size} total):
                $customerDigest
                Prioritize expiring/overdue/inactive customers first as HIGH or MEDIUM risk, plus top loyal members as LOW risk upsell opportunities.
                Ensure every outreachMessage is warm, personalized, and under 240 characters.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                portfolioJsonModel.generateContent(prompt)
            }
            val jsonStr = response.text ?: throw IllegalStateException("AI Analyst returned empty insights.")
            val obj = JSONObject(jsonStr)
            val insightsArr = obj.optJSONArray("customerInsights")
            val insights = if (insightsArr != null) {
                (0 until insightsArr.length()).map { idx ->
                    val item = insightsArr.getJSONObject(idx)
                    CustomerAiInsight(
                        memberName = item.optString("memberName", "Customer").take(80),
                        email = item.optString("email", "").take(120),
                        riskLevel = CustomerRiskLevel.fromRaw(item.optString("riskLevel", "MEDIUM")),
                        reason = item.optString("reason", "").take(220),
                        recommendedAction = item.optString("recommendedAction", "").take(180),
                        outreachMessage = item.optString("outreachMessage", "").take(260)
                    )
                }
            } else {
                emptyList()
            }

            Result.success(
                PortfolioAiReport(
                    healthScore = obj.optInt("healthScore", 78).coerceIn(0, 100),
                    executiveSummary = obj.optString("executiveSummary", "Portfolio audit completed.").take(450),
                    predictedMonthlyRevenue = obj.optString("predictedMonthlyRevenue", formatCurrency(paidCents + pendingCents, currencySymbol)).take(60),
                    topGrowthOpportunity = obj.optString("topGrowthOpportunity", "Convert expiring members before renewal cutoff.").take(220),
                    customerInsights = insights
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Customer portfolio AI analysis timed out", e)
            Result.failure(Exception("AI Analyst timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Customer portfolio AI analysis failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI analysis failed."))
        }
    }

    fun streamCustomerDataCopilot(
        gymName: String,
        currencySymbol: String,
        sheetUrl: String,
        members: List<GymMember>,
        transactions: List<PaymentTransaction>,
        historyPairs: List<Pair<Boolean, String>>,
        userQuestion: String
    ): Flow<String> = flow {
        val paidCents = transactions.filter { it.statusEnum == TxStatus.PAID }.sumOf { it.amountCents }
        val pendingCents = transactions.filter { it.statusEnum == TxStatus.PENDING }.sumOf { it.amountCents }
        val expiringCount = members.count { it.isExpiringWithinDays(7L) }
        val customerSnapshot = members.take(15).joinToString("; ") {
            "${it.fullName}(${it.planName},${it.paymentStatus},days:${it.daysUntilExpiry()},workouts:${it.workoutsCompleted})"
        }
        val contextHeader = """
            [LIVE STUDIO CONTEXT]
            Gym: $gymName | Customers: ${members.size} | Expiring<=7d: $expiringCount | Paid: ${formatCurrency(paidCents, currencySymbol)} | Pending: ${formatCurrency(pendingCents, currencySymbol)}
            Linked Google Sheet: ${sheetUrl.ifBlank { "Not yet created" }} (Tabs: Members, Customer Insights, Attendance, Transactions, Progress, Trainers)
            Sample Roster: $customerSnapshot
        """.trimIndent()

        val chatHistory = historyPairs.takeLast(6).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }
        val chat = dataCopilotModel.startChat(history = chatHistory)
        val sb = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream("$contextHeader\n\nOwner question: $userQuestion").collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    emit(sb.toString())
                }
            }
        }
    }

    suspend fun analyzeMealPhoto(
        bitmap: Bitmap,
        dietGoal: String
    ): Result<ScannedMealInsight> {
        return try {
            val maxDim = 1024
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            val response = withTimeout(60_000L) {
                mealScanJsonModel.generateContent(
                    content {
                        image(scaled)
                        text(
                            "Estimate the calories, protein, carbs, fats, and an athletic health score (1-10) for this meal photo. " +
                                "User nutrition goal: $dietGoal. Return structured JSON."
                        )
                    }
                )
            }
            val jsonStr = response.text ?: throw IllegalStateException("Vision Meal Scanner returned empty output.")
            val obj = JSONObject(jsonStr)
            Result.success(
                ScannedMealInsight(
                    dishName = obj.optString("dishName", "Scanned Meal").take(90),
                    estimatedCalories = obj.optLong("estimatedCalories", 450L).coerceIn(20L, 4000L),
                    proteinGrams = obj.optLong("proteinGrams", 25L).coerceIn(0L, 300L),
                    carbsGrams = obj.optLong("carbsGrams", 45L).coerceIn(0L, 500L),
                    fatsGrams = obj.optLong("fatsGrams", 14L).coerceIn(0L, 250L),
                    healthScore = obj.optInt("healthScore", 7).coerceIn(1, 10),
                    coachTip = obj.optString("coachTip", "Pair with hydration and balanced fiber.").take(240)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Meal photo scan timed out", e)
            Result.failure(Exception("Meal scan timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Meal photo scan failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Could not analyze meal photo."))
        }
    }
}
