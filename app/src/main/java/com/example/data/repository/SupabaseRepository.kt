package com.example.data.repository

import com.example.BuildConfig
import com.example.data.model.AttendanceRecord
import com.example.data.model.BodyProgressEntry
import com.example.data.model.GymMember
import com.example.data.model.PaymentTransaction
import com.example.data.model.Trainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseSyncResult(
    val totalRecordsSynced: Int,
    val syncedAtMs: Long
)

class SupabaseRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun isConfigured(): Boolean {
        val url = BuildConfig.SUPABASE_URL.trim()
        val key = BuildConfig.SUPABASE_ANON_KEY.trim()
        return url.startsWith("https://") &&
            !url.contains("YOUR_SUPABASE", ignoreCase = true) &&
            key.isNotEmpty() &&
            !key.contains("YOUR_SUPABASE", ignoreCase = true)
    }

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets first.")
            )
        }
        try {
            val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/members?select=id&limit=1")
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $anonKey")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> Result.success("Supabase PostgREST connected")
                    resp.code == 404 -> Result.failure(
                        IllegalStateException("Supabase table 'members' not found (404). Open Settings → Copy PostgreSQL Schema and run it in Supabase SQL Editor.")
                    )
                    else -> {
                        val body = resp.body?.string().orEmpty()
                        Result.failure(IllegalStateException("Supabase HTTP ${resp.code}: ${body.take(140)}"))
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncGymData(
        ownerUserId: String,
        members: List<GymMember>,
        attendance: List<AttendanceRecord>,
        transactions: List<PaymentTransaction>,
        progress: List<BodyProgressEntry>,
        trainers: List<Trainer>
    ): Result<SupabaseSyncResult> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Add SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets to enable Supabase sync.")
            )
        }
        try {
            val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            var count = 0

            if (members.isNotEmpty()) {
                val arr = JSONArray().apply {
                    members.forEach { m ->
                        put(
                            JSONObject()
                                .put("id", m.id)
                                .put("user_id", ownerUserId)
                                .put("full_name", m.fullName)
                                .put("email", m.email)
                                .put("phone", m.phone)
                                .put("plan_name", m.planName)
                                .put("monthly_fee_cents", m.monthlyFeeCents)
                                .put("member_status", m.memberStatus)
                                .put("payment_status", m.paymentStatus)
                                .put("fitness_goal", m.fitnessGoal)
                                .put("expiry_epoch_ms", m.expiryEpochMs)
                                .put("assigned_trainer_id", m.assignedTrainerId)
                                .put("assigned_trainer_name", m.assignedTrainerName)
                                .put("checked_in", m.checkedIn)
                                .put("weight_kg", m.weightKg)
                        )
                    }
                }
                upsertTable(baseUrl, anonKey, "members", arr)
                count += members.size
            }

            if (trainers.isNotEmpty()) {
                val arr = JSONArray().apply {
                    trainers.forEach { t ->
                        put(
                            JSONObject()
                                .put("id", t.id)
                                .put("user_id", ownerUserId)
                                .put("full_name", t.fullName)
                                .put("specialty", t.specialty)
                                .put("phone", t.phone)
                                .put("email", t.email)
                                .put("schedule_summary", t.scheduleSummary)
                                .put("active", t.active)
                        )
                    }
                }
                upsertTable(baseUrl, anonKey, "trainers", arr)
                count += trainers.size
            }

            if (attendance.isNotEmpty()) {
                val arr = JSONArray().apply {
                    attendance.forEach { a ->
                        put(
                            JSONObject()
                                .put("id", a.id)
                                .put("user_id", ownerUserId)
                                .put("member_id", a.memberId)
                                .put("member_name", a.memberName)
                                .put("action", a.action)
                                .put("method", a.method)
                                .put("crowd_after", a.crowdAfter)
                        )
                    }
                }
                upsertTable(baseUrl, anonKey, "attendance", arr)
                count += attendance.size
            }

            if (transactions.isNotEmpty()) {
                val arr = JSONArray().apply {
                    transactions.forEach { tx ->
                        put(
                            JSONObject()
                                .put("id", tx.id)
                                .put("user_id", ownerUserId)
                                .put("member_id", tx.memberId)
                                .put("member_name", tx.memberName)
                                .put("amount_cents", tx.amountCents)
                                .put("payment_method", tx.paymentMethod)
                                .put("tx_status", tx.txStatus)
                                .put("reference_code", tx.referenceCode)
                        )
                    }
                }
                upsertTable(baseUrl, anonKey, "transactions", arr)
                count += transactions.size
            }

            if (progress.isNotEmpty()) {
                val arr = JSONArray().apply {
                    progress.forEach { p ->
                        put(
                            JSONObject()
                                .put("id", p.id)
                                .put("user_id", ownerUserId)
                                .put("member_id", p.memberId)
                                .put("member_name", p.memberName)
                                .put("week_label", p.weekLabel)
                                .put("weight_kg", p.weightKg)
                                .put("height_cm", p.heightCm)
                                .put("bmi", p.bmi)
                                .put("waist_cm", p.waistCm)
                                .put("water_liters", p.waterLiters)
                                .put("steps_count", p.stepsCount)
                        )
                    }
                }
                upsertTable(baseUrl, anonKey, "progress", arr)
                count += progress.size
            }

            Result.success(SupabaseSyncResult(count, System.currentTimeMillis()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun upsertTable(baseUrl: String, anonKey: String, table: String, payload: JSONArray) {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$table?on_conflict=id")
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $anonKey")
            .header("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(req).execute().use { resp ->
            if (resp.code == 404) {
                throw IllegalStateException("Supabase table '$table' not found (404). Copy & run the PostgreSQL schema from Gym Settings first.")
            }
            if (!resp.isSuccessful) {
                val raw = resp.body?.string().orEmpty()
                throw IllegalStateException("Supabase table '$table' upsert failed (${resp.code}): ${raw.take(180)}")
            }
        }
    }

    fun getSchemaSql(): String = """
        create table if not exists members (
          id text primary key,
          user_id text not null,
          full_name text not null,
          email text,
          phone text,
          plan_name text,
          monthly_fee_cents bigint default 0,
          member_status text,
          payment_status text,
          fitness_goal text,
          expiry_epoch_ms bigint default 0,
          assigned_trainer_id text,
          assigned_trainer_name text,
          checked_in boolean default false,
          weight_kg double precision default 72.0
        );
        create table if not exists trainers (
          id text primary key,
          user_id text not null,
          full_name text not null,
          specialty text,
          phone text,
          email text,
          schedule_summary text,
          active boolean default true
        );
        create table if not exists attendance (
          id text primary key,
          user_id text not null,
          member_id text not null,
          member_name text not null,
          action text not null,
          method text not null,
          crowd_after bigint default 0
        );
        create table if not exists transactions (
          id text primary key,
          user_id text not null,
          member_id text not null,
          member_name text not null,
          amount_cents bigint default 0,
          payment_method text,
          tx_status text,
          reference_code text
        );
        create table if not exists progress (
          id text primary key,
          user_id text not null,
          member_id text,
          member_name text not null,
          week_label text,
          weight_kg double precision,
          height_cm double precision,
          bmi double precision,
          waist_cm double precision,
          water_liters double precision,
          steps_count bigint
        );
    """.trimIndent()
}
