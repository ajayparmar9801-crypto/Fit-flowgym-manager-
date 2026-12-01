package com.example.data.repository

import com.example.data.model.AttendanceRecord
import com.example.data.model.BodyProgressEntry
import com.example.data.model.GymMember
import com.example.data.model.MemberStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.PaymentTransaction
import com.example.data.model.Trainer
import com.example.data.model.formatCurrency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SheetSyncResult(
    val sheetId: String,
    val sheetUrl: String,
    val totalRowsSynced: Int
)

data class SheetImportResult(
    val sheetId: String,
    val sheetUrl: String,
    val tabUsed: String,
    val parsedMembers: List<GymMember>,
    val skippedRows: Int
)

class GoogleSheetsRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val sheetTabs = listOf(
        "Members",
        "Customer Insights",
        "Attendance",
        "Transactions",
        "Progress",
        "Trainers"
    )

    suspend fun createOrSyncGymSpreadsheet(
        accessToken: String,
        gymName: String,
        currencySymbol: String,
        existingSheetId: String,
        members: List<GymMember>,
        attendance: List<AttendanceRecord>,
        transactions: List<PaymentTransaction>,
        progress: List<BodyProgressEntry>,
        trainers: List<Trainer>
    ): Result<SheetSyncResult> = withContext(Dispatchers.IO) {
        try {
            require(accessToken.isNotBlank()) { "Google Sheets authorization token missing." }

            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

            val (sheetId, sheetUrl) = if (existingSheetId.isBlank()) {
                createSpreadsheet(accessToken, gymName)
            } else {
                val exists = ensureSheetTabsExistOrCheckMissing(accessToken, existingSheetId)
                if (exists) {
                    existingSheetId to "https://docs.google.com/spreadsheets/d/$existingSheetId"
                } else {
                    createSpreadsheet(accessToken, gymName)
                }
            }

            val membersRows = buildList {
                add(listOf("Member ID", "Full Name", "Email", "Phone", "Plan", "Fee", "Status", "Billing", "Trainer", "Checked In", "Workouts", "Weight (kg)", "Expiry Date"))
                members.forEach { m ->
                    add(
                        listOf(
                            m.id,
                            m.fullName,
                            m.email,
                            m.phone,
                            m.planName,
                            formatCurrency(m.monthlyFeeCents, currencySymbol),
                            m.memberStatus,
                            m.paymentStatus,
                            m.assignedTrainerName.ifBlank { "Unassigned" },
                            if (m.checkedIn) "YES" else "NO",
                            m.workoutsCompleted.toString(),
                            m.weightKg.toString(),
                            if (m.expiryEpochMs > 0L) dateFormat.format(Date(m.expiryEpochMs)) else ""
                        )
                    )
                }
            }

            val attendanceRows = buildList {
                add(listOf("Record ID", "Member ID", "Member Name", "Action", "Method", "Crowd After", "Timestamp"))
                attendance.forEach { a ->
                    val ts = a.createdAt?.toDate()?.let { dateFormat.format(it) } ?: ""
                    add(listOf(a.id, a.memberId, a.memberName, a.action, a.method, a.crowdAfter.toString(), ts))
                }
            }

            val txRows = buildList {
                add(listOf("Tx ID", "Member", "Email", "Amount", "Method", "Status", "Reference", "Description", "Timestamp"))
                transactions.forEach { t ->
                    val ts = t.createdAt?.toDate()?.let { dateFormat.format(it) } ?: ""
                    add(
                        listOf(
                            t.id,
                            t.memberName,
                            t.memberEmail,
                            formatCurrency(t.amountCents, currencySymbol),
                            t.paymentMethod,
                            t.txStatus,
                            t.referenceCode,
                            t.description,
                            ts
                        )
                    )
                }
            }

            val progressRows = buildList {
                add(listOf("Entry ID", "Member", "Week", "Weight (kg)", "Height (cm)", "BMI", "Waist (cm)", "Chest (cm)", "Hips (cm)", "Arm (cm)", "Water (L)", "Steps"))
                progress.forEach { p ->
                    add(
                        listOf(
                            p.id,
                            p.memberName,
                            p.weekLabel,
                            p.weightKg.toString(),
                            p.heightCm.toString(),
                            p.bmi.toString(),
                            p.waistCm.toString(),
                            p.chestCm.toString(),
                            p.hipsCm.toString(),
                            p.armCm.toString(),
                            p.waterLiters.toString(),
                            p.stepsCount.toString()
                        )
                    )
                }
            }

            val trainerRows = buildList {
                add(listOf("Trainer ID", "Full Name", "Specialty", "Phone", "Email", "Schedule", "Active"))
                trainers.forEach { tr ->
                    add(listOf(tr.id, tr.fullName, tr.specialty, tr.phone, tr.email, tr.scheduleSummary, if (tr.active) "YES" else "NO"))
                }
            }

            val insightsRows = buildList {
                add(
                    listOf(
                        "Customer Name",
                        "Email",
                        "Phone",
                        "Plan",
                        "Fee",
                        "Days To Expiry",
                        "Risk Tier",
                        "Workouts",
                        "Trainer",
                        "Next Action"
                    )
                )
                members.forEach { m ->
                    val daysLeft = m.daysUntilExpiry()
                    val riskTier = when {
                        m.paymentStatus == PaymentStatus.OVERDUE.name || daysLeft <= 0L -> "HIGH"
                        m.paymentStatus != PaymentStatus.PAID.name || daysLeft <= 7L || m.workoutsCompleted == 0L -> "MEDIUM"
                        else -> "LOW"
                    }
                    val nextAction = when (riskTier) {
                        "HIGH" -> "Send WhatsApp UPI renewal + personal check-in call"
                        "MEDIUM" -> "Schedule AI workout refresh & 7-day expiry email"
                        else -> "Offer Elite AI Pro upsell or referral pass"
                    }
                    add(
                        listOf(
                            m.fullName,
                            m.email,
                            m.phone,
                            m.planName,
                            formatCurrency(m.monthlyFeeCents, currencySymbol),
                            daysLeft.toString(),
                            riskTier,
                            m.workoutsCompleted.toString(),
                            m.assignedTrainerName.ifBlank { "Unassigned" },
                            nextAction
                        )
                    )
                }
            }

            clearAndBatchWrite(
                accessToken = accessToken,
                spreadsheetId = sheetId,
                tabRows = mapOf(
                    "Members" to membersRows,
                    "Customer Insights" to insightsRows,
                    "Attendance" to attendanceRows,
                    "Transactions" to txRows,
                    "Progress" to progressRows,
                    "Trainers" to trainerRows
                )
            )

            val totalRows = members.size + members.size + attendance.size + transactions.size + progress.size + trainers.size
            Result.success(SheetSyncResult(sheetId, sheetUrl, totalRows))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importCustomersFromGoogleSheet(
        accessToken: String,
        spreadsheetId: String,
        defaultFeeCents: Long = 9900L
    ): Result<SheetImportResult> = withContext(Dispatchers.IO) {
        try {
            require(accessToken.isNotBlank()) { "Google Sheets authorization token missing." }
            require(spreadsheetId.isNotBlank()) { "Connect or paste a Google Sheet ID first." }

            val titles = fetchSheetTabTitles(accessToken, spreadsheetId)
            val chosenTab = titles.firstOrNull { it.equals("Members", ignoreCase = true) }
                ?: titles.firstOrNull { it.equals("Customers", ignoreCase = true) }
                ?: titles.firstOrNull { it.equals("Website Leads", ignoreCase = true) }
                ?: titles.firstOrNull { it.equals("Leads", ignoreCase = true) }
                ?: titles.firstOrNull()
                ?: "Members"

            val encodedRange = URLEncoder.encode("'$chosenTab'!A1:M500", "UTF-8").replace("+", "%20")
            val getReq = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$encodedRange")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val rawRows = mutableListOf<List<String>>()
            client.newCall(getReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 404) {
                    throw IllegalStateException("Google Sheet or tab '$chosenTab' not found (404). Check the Sheet URL/ID or tap 'Push 6 Tabs' to create a fresh sheet.")
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Google Sheets read failed (${resp.code}): $raw")
                }
                val valuesArr = JSONObject(raw).optJSONArray("values") ?: JSONArray()
                for (r in 0 until valuesArr.length()) {
                    val rowArr = valuesArr.optJSONArray(r) ?: JSONArray()
                    val row = (0 until rowArr.length()).map { c -> rowArr.optString(c, "").trim() }
                    rawRows.add(row)
                }
            }

            val (parsed, skipped) = parseTabularCustomerRows(rawRows, defaultFeeCents)
            Result.success(
                SheetImportResult(
                    sheetId = spreadsheetId,
                    sheetUrl = "https://docs.google.com/spreadsheets/d/$spreadsheetId",
                    tabUsed = chosenTab,
                    parsedMembers = parsed,
                    skippedRows = skipped
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchSheetTabTitles(accessToken: String, spreadsheetId: String): List<String> {
        val getReq = Request.Builder()
            .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId?fields=sheets.properties.title")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        val titles = mutableListOf<String>()
        client.newCall(getReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 404) {
                throw IllegalStateException("Google Sheet not found (404). Verify the Spreadsheet URL/ID is shared with your signed-in Google account.")
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("Google Sheets lookup failed (${resp.code}): $raw")
            }
            val sheetsArr = JSONObject(raw).optJSONArray("sheets") ?: JSONArray()
            for (i in 0 until sheetsArr.length()) {
                val title = sheetsArr.getJSONObject(i)
                    .optJSONObject("properties")
                    ?.optString("title")
                    .orEmpty()
                if (title.isNotEmpty()) titles.add(title)
            }
        }
        return titles
    }

    private fun createSpreadsheet(accessToken: String, gymName: String): Pair<String, String> {
        val sheetsJson = JSONArray().apply {
            sheetTabs.forEach { title ->
                put(JSONObject().put("properties", JSONObject().put("title", title)))
            }
        }
        val body = JSONObject()
            .put("properties", JSONObject().put("title", "IronPulse Gym Data - $gymName"))
            .put("sheets", sheetsJson)

        val req = Request.Builder()
            .url("https://sheets.googleapis.com/v4/spreadsheets")
            .header("Authorization", "Bearer $accessToken")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Google Sheets create failed (${resp.code}): $raw")
            }
            val obj = JSONObject(raw)
            val id = obj.getString("spreadsheetId")
            val url = obj.optString("spreadsheetUrl", "https://docs.google.com/spreadsheets/d/$id")
            return id to url
        }
    }

    private fun ensureSheetTabsExistOrCheckMissing(accessToken: String, spreadsheetId: String): Boolean {
        val getReq = Request.Builder()
            .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId?fields=sheets.properties.title")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        val existingTitles = mutableSetOf<String>()
        client.newCall(getReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 404) {
                return false
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("Google Sheets lookup failed (${resp.code}): $raw")
            }
            val sheetsArr = JSONObject(raw).optJSONArray("sheets") ?: JSONArray()
            for (i in 0 until sheetsArr.length()) {
                val title = sheetsArr.getJSONObject(i)
                    .optJSONObject("properties")
                    ?.optString("title")
                    .orEmpty()
                if (title.isNotEmpty()) existingTitles.add(title)
            }
        }

        val missing = sheetTabs.filter { it !in existingTitles }
        if (missing.isNotEmpty()) {
            val requestsArr = JSONArray().apply {
                missing.forEach { title ->
                    put(JSONObject().put("addSheet", JSONObject().put("properties", JSONObject().put("title", title))))
                }
            }
            val batchReq = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId:batchUpdate")
                .header("Authorization", "Bearer $accessToken")
                .post(JSONObject().put("requests", requestsArr).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(batchReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    throw IllegalStateException("Failed adding sheet tabs (${resp.code}): $raw")
                }
            }
        }
        return true
    }

    private fun clearAndBatchWrite(
        accessToken: String,
        spreadsheetId: String,
        tabRows: Map<String, List<List<String>>>
    ) {
        val clearRanges = JSONArray().apply {
            tabRows.keys.forEach { put("'$it'!A1:Z2000") }
        }
        val clearReq = Request.Builder()
            .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchClear")
            .header("Authorization", "Bearer $accessToken")
            .post(JSONObject().put("ranges", clearRanges).toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(clearReq).execute().use { /* proceed with overwrite */ }

        val dataArray = JSONArray().apply {
            tabRows.forEach { (tab, rows) ->
                val valuesArray = JSONArray().apply {
                    rows.forEach { row ->
                        put(JSONArray().apply { row.forEach { cell -> put(cell) } })
                    }
                }
                put(
                    JSONObject()
                        .put("range", "'$tab'!A1")
                        .put("majorDimension", "ROWS")
                        .put("values", valuesArray)
                )
            }
        }

        val updateBody = JSONObject()
            .put("valueInputOption", "USER_ENTERED")
            .put("data", dataArray)

        val updateReq = Request.Builder()
            .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchUpdate")
            .header("Authorization", "Bearer $accessToken")
            .post(updateBody.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(updateReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Google Sheets sync failed (${resp.code}): $raw")
            }
        }
    }

    companion object {
        fun parseCustomerCsvText(rawCsv: String, defaultFeeCents: Long = 9900L): List<GymMember> {
            val rows = rawCsv.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { splitCsvLine(it) }
                .toList()
            return parseTabularCustomerRows(rows, defaultFeeCents).first
        }

        fun parseTabularCustomerRows(
            rows: List<List<String>>,
            defaultFeeCents: Long = 9900L
        ): Pair<List<GymMember>, Int> {
            if (rows.isEmpty()) return emptyList<GymMember>() to 0

            val firstRowLower = rows.first().map { it.trim().lowercase(Locale.US) }
            val hasHeader = firstRowLower.any {
                it.contains("name") || it.contains("email") || it.contains("phone") || it.contains("customer")
            }
            val dataRows = if (hasHeader) rows.drop(1) else rows

            val colIndex: (List<String>, Int) -> Int = { keywords, fallback ->
                if (!hasHeader) fallback
                else firstRowLower.indexOfFirst { h -> keywords.any { k -> h.contains(k) } }.let {
                    if (it >= 0) it else fallback
                }
            }

            val nameIdx = colIndex(listOf("full name", "customer", "member", "name"), 0)
            val emailIdx = colIndex(listOf("email", "mail"), 1)
            val phoneIdx = colIndex(listOf("phone", "mobile", "whatsapp", "tel"), 2)
            val planIdx = colIndex(listOf("plan", "membership", "tier"), 3)
            val feeIdx = colIndex(listOf("fee", "amount", "price"), 4)
            val statusIdx = colIndex(listOf("memberstatus", "status"), 5)
            val billingIdx = colIndex(listOf("billing", "payment"), 6)
            val goalIdx = colIndex(listOf("goal", "fitness"), 7)
            val weightIdx = colIndex(listOf("weight"), 8)

            // Special fallback for compact 6-col pasted rows: Name, Email, Phone, Plan, Fee, Goal
            val compactPositional = !hasHeader && rows.first().size in 4..6

            val parsed = mutableListOf<GymMember>()
            var skipped = 0
            val nowMs = System.currentTimeMillis()
            val defaultExpiry = nowMs + 30L * 24L * 60L * 60L * 1000L

            dataRows.forEach { row ->
                fun cell(idx: Int): String = row.getOrNull(idx)?.trim().orEmpty()
                val rawName = cell(nameIdx)
                val rawEmail = cell(emailIdx)
                if (rawName.length < 2 || !rawEmail.contains("@")) {
                    // Try scanning row for email if header shifted
                    val foundEmail = row.firstOrNull { it.contains("@") && it.contains(".") }?.trim().orEmpty()
                    if (rawName.length < 2 || foundEmail.isBlank()) {
                        skipped++
                        return@forEach
                    }
                    val cleanFee = parseFeeToCents(cell(feeIdx), defaultFeeCents)
                    val goalVal = if (compactPositional) cell(5) else cell(goalIdx)
                    parsed.add(
                        GymMember(
                            fullName = rawName.take(80),
                            email = foundEmail.take(120),
                            phone = cell(phoneIdx).take(30),
                            planName = cell(planIdx).ifBlank { "Elite AI Pro" }.take(60),
                            monthlyFeeCents = cleanFee,
                            memberStatus = MemberStatus.ACTIVE.name,
                            paymentStatus = PaymentStatus.PAID.name,
                            fitnessGoal = goalVal.ifBlank { "Strength & Conditioning" }.take(60),
                            expiryEpochMs = defaultExpiry,
                            lastPaymentEpochMs = nowMs,
                            notes = "Imported via Google Sheets / CSV"
                        )
                    )
                    return@forEach
                }

                val rawFee = cell(feeIdx)
                val parsedFee = parseFeeToCents(rawFee, defaultFeeCents)
                val statusVal = cell(statusIdx).uppercase(Locale.US)
                val memberStatus = when {
                    statusVal.contains("OVERDUE") -> MemberStatus.OVERDUE.name
                    statusVal.contains("EXPIR") -> MemberStatus.EXPIRING_SOON.name
                    statusVal.contains("PAUS") -> MemberStatus.PAUSED.name
                    else -> MemberStatus.ACTIVE.name
                }
                val billingVal = cell(billingIdx).uppercase(Locale.US)
                val paymentStatus = when {
                    billingVal.contains("OVERDUE") -> PaymentStatus.OVERDUE.name
                    billingVal.contains("PEND") || billingVal.contains("DUE") -> PaymentStatus.PENDING.name
                    else -> PaymentStatus.PAID.name
                }
                val goalVal = if (compactPositional) cell(5) else cell(goalIdx)
                val weightVal = cell(weightIdx).toDoubleOrNull()?.coerceIn(20.0, 400.0) ?: 72.0

                parsed.add(
                    GymMember(
                        fullName = rawName.take(80),
                        email = rawEmail.take(120),
                        phone = cell(phoneIdx).take(30),
                        planName = cell(planIdx).ifBlank { "Elite AI Pro" }.take(60),
                        monthlyFeeCents = parsedFee,
                        memberStatus = memberStatus,
                        paymentStatus = paymentStatus,
                        fitnessGoal = goalVal.ifBlank { "Strength & Conditioning" }.take(60),
                        expiryEpochMs = defaultExpiry,
                        lastPaymentEpochMs = nowMs,
                        weightKg = weightVal,
                        notes = "Synced via Google Sheets / CSV"
                    )
                )
            }
            return parsed to skipped
        }

        fun buildCustomerCsvExport(members: List<GymMember>, currencySymbol: String): String {
            val sb = StringBuilder()
            sb.appendLine("Full Name,Email,Phone,Plan,Monthly Fee,Status,Billing,Fitness Goal,Workouts,Weight (kg)")
            members.forEach { m ->
                val fields = listOf(
                    m.fullName,
                    m.email,
                    m.phone,
                    m.planName,
                    formatCurrency(m.monthlyFeeCents, currencySymbol),
                    m.memberStatus,
                    m.paymentStatus,
                    m.fitnessGoal,
                    m.workoutsCompleted.toString(),
                    m.weightKg.toString()
                )
                sb.appendLine(fields.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" })
            }
            return sb.toString().trimEnd()
        }

        private fun parseFeeToCents(raw: String, fallbackCents: Long): Long {
            val numeric = raw.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: return fallbackCents
            return (numeric * 100.0).toLong().coerceIn(0L, 10_000_000L)
        }

        private fun splitCsvLine(line: String): List<String> {
            val result = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            for (ch in line) {
                when {
                    ch == '"' -> inQuotes = !inQuotes
                    ch == ',' && !inQuotes -> {
                        result.add(current.toString().trim())
                        current.clear()
                    }
                    else -> current.append(ch)
                }
            }
            result.add(current.toString().trim())
            return result
        }
    }
}
