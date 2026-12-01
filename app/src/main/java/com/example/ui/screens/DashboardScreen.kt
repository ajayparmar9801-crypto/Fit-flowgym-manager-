package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AlertType
import com.example.data.model.GymAccount
import com.example.data.model.GymMember
import com.example.data.model.GymNotification
import com.example.data.model.MemberStatus
import com.example.data.model.NutritionPlan
import com.example.data.model.PaymentTransaction
import com.example.data.model.TxStatus
import com.example.data.model.UiState
import com.example.data.model.WorkoutRoutine
import com.example.data.model.calculateCrowdPercentage
import com.example.data.model.formatCurrency
import com.example.ui.components.CircularProgressGauge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceTeal

@Composable
fun DashboardScreen(
    gymAccountState: UiState<GymAccount?>,
    membersState: UiState<List<GymMember>>,
    transactionsState: UiState<List<PaymentTransaction>>,
    routinesState: UiState<List<WorkoutRoutine>>,
    nutritionState: UiState<List<NutritionPlan>>,
    notificationsState: UiState<List<GymNotification>>,
    isBusy: Boolean,
    isSyncingSheets: Boolean,
    isSyncingSupabase: Boolean,
    isSupabaseConfigured: Boolean,
    onNavigateToCoach: () -> Unit,
    onNavigateToNutrition: () -> Unit,
    onNavigateToMembers: () -> Unit,
    onNavigateToFinances: () -> Unit,
    onNavigateToWebLaunch: () -> Unit,
    onNavigateToCustomerSheetsAi: () -> Unit,
    onRunBillingReminders: () -> Unit,
    onDispatchExpiryEmails: () -> Unit,
    onSyncGoogleSheets: () -> Unit,
    onOpenGoogleSheet: (String) -> Unit,
    onSyncSupabase: () -> Unit,
    onLoadSampleRoster: () -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    val account = (gymAccountState as? UiState.Success)?.data
    val currency = account?.currencySymbol ?: "$"
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val routines = (routinesState as? UiState.Success)?.data.orEmpty()
    val plans = (nutritionState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    val activeCount = members.count { it.statusEnum == MemberStatus.ACTIVE }
    val checkedInCount = members.count { it.checkedIn }
    val gymCapacity = (account?.gymCapacity ?: 50L).coerceAtLeast(1L)
    val crowdPercent = calculateCrowdPercentage(checkedInCount, gymCapacity)
    val crowdColor = when {
        crowdPercent >= 80 -> CoralAlert
        crowdPercent >= 45 -> AmberPulse
        else -> EmeraldSuccess
    }
    val crowdLabel = when {
        crowdPercent >= 80 -> "Peak Hours"
        crowdPercent >= 45 -> "Active Floor"
        else -> "Open & Quiet"
    }

    val expiringList = members.filter { it.isExpiringWithinDays(7L) }
    val pendingMembers = members.filter { it.paymentStatus != "PAID" }
    val paidRevenueCents = transactions.filter { it.statusEnum == TxStatus.PAID }.sumOf { it.amountCents }
    val pendingCents = transactions.filter { it.statusEnum == TxStatus.PENDING }.sumOf { it.amountCents }
    val monthlyTarget = (account?.monthlyTargetCents ?: 500000L).coerceAtLeast(100L)
    val revenueProgress = (paidRevenueCents.toFloat() / monthlyTarget.toFloat()).coerceIn(0f, 1f)
    val unreadAlerts = notifications.count { !it.read }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Gym Manager Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_gym_studio_hero),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.88f),
                                    Color.Black.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = if (unreadAlerts > 0) "$unreadAlerts Owner Alert(s)" else "Gym Live",
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = account?.gymName ?: "IronPulse Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Collected ${formatCurrency(paidRevenueCents, currency)} / ${formatCurrency(monthlyTarget, currency)} target",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Text(
                            text = "${routines.size} AI Routines • ${plans.size} Meal Plans",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    CircularProgressGauge(
                        progress = revenueProgress,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        size = 76.dp,
                        strokeWidth = 8.dp,
                        centerLabel = "${(revenueProgress * 100).toInt()}%"
                    )
                }
            }
        }

        // Live Gym Crowd Meter
        item {
            StudioCard(accentBorderColor = crowdColor.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressGauge(
                        progress = crowdPercent / 100f,
                        color = crowdColor,
                        size = 72.dp,
                        strokeWidth = 8.dp,
                        centerLabel = "$crowdPercent%"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Groups, contentDescription = null, tint = crowdColor, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Live Crowd Meter", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill(label = crowdLabel, color = crowdColor)
                        }
                        Text(
                            text = "$checkedInCount / $gymCapacity members checked in on floor",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { (crowdPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = crowdColor
                        )
                        FilledTonalButton(
                            onClick = onNavigateToMembers,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dash_qr_checkin_btn")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open QR Attendance Desk")
                        }
                    }
                }
            }
        }

        // Stream Error Banner if any
        val streamError = listOf(gymAccountState, membersState, transactionsState, notificationsState)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        if (streamError != null) {
            item {
                StudioCard(accentBorderColor = CoralAlert) {
                    Text(
                        text = streamError.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralAlert,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Pending Payment & Expiring Alert Banner
        if (pendingMembers.isNotEmpty() || expiringList.isNotEmpty()) {
            item {
                StudioCard(accentBorderColor = AmberPulse.copy(alpha = 0.65f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberPulse)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Retention & Billing Action Needed",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${pendingMembers.size} pending payment(s) (${formatCurrency(pendingCents, currency)}) • ${expiringList.size} membership(s) expiring within 7 days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onRunBillingReminders,
                                enabled = !isBusy && pendingMembers.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dash_billing_reminders_btn")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Remind Dues", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = onDispatchExpiryEmails,
                                enabled = !isBusy && expiringList.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dash_expiry_emails_btn")
                            ) {
                                Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Expiry Emails", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // KPI Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiTile(
                        title = "Active Members",
                        value = "$activeCount / ${members.size}",
                        subtitle = "Tap to manage roster",
                        icon = Icons.Filled.People,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToMembers
                    )
                    KpiTile(
                        title = "Gym Revenue",
                        value = formatCurrency(paidRevenueCents, currency),
                        subtitle = "${transactions.count { it.statusEnum == TxStatus.PAID }} paid tx",
                        icon = Icons.Filled.Payments,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToFinances
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiTile(
                        title = "Pending Alerts",
                        value = formatCurrency(pendingCents, currency),
                        subtitle = "${pendingMembers.size} accounts due",
                        icon = Icons.Filled.WarningAmber,
                        accentColor = AmberPulse,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToFinances
                    )
                    KpiTile(
                        title = "Expiring Soon",
                        value = "${expiringList.size}",
                        subtitle = "7-day retention queue",
                        icon = Icons.Filled.Schedule,
                        accentColor = if (expiringList.isNotEmpty()) CoralAlert else ElectricCyan,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToFinances
                    )
                }
            }
        }

        // Google Sheets & Supabase Data Collection Hub
        item {
            StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.5f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("Data Collection & Sync", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(
                            label = if (isSupabaseConfigured) "Supabase Ready" else "Sheets + Firestore",
                            color = if (isSupabaseConfigured) EmeraldSuccess else ElectricCyan
                        )
                    }
                    Text(
                        text = "Export Members, Attendance, Transactions, Body Progress & Trainers to Google Sheets or mirror into Supabase PostgreSQL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncGoogleSheets,
                            enabled = !isSyncingSheets,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_google_sheets_btn")
                        ) {
                            if (isSyncingSheets) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Syncing...", maxLines = 1)
                            } else {
                                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Google Sheets", maxLines = 1)
                            }
                        }
                        FilledTonalButton(
                            onClick = onSyncSupabase,
                            enabled = !isSyncingSupabase,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_supabase_btn")
                        ) {
                            if (isSyncingSupabase) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Syncing...", maxLines = 1)
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Supabase Sync", maxLines = 1)
                            }
                        }
                    }
                    val sheetUrl = account?.googleSheetUrl.orEmpty()
                    if (sheetUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenGoogleSheet(sheetUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_google_sheet_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Linked Google Sheet")
                        }
                    }
                    FilledTonalButton(
                        onClick = onNavigateToCustomerSheetsAi,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dash_open_sheets_ai")
                    ) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("AI Customer Hub & 2-Way Sheet Import", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // AI & Website Quick Launchers
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onNavigateToCoach,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dash_open_ai_coach"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Workout", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onNavigateToNutrition,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dash_open_nutrition"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Member Portal", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onNavigateToWebLaunch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dash_open_web_launch"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Website Builder & 19-Fix Launch Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Member Progress Tracking Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = PerformanceTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Member Progress Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (members.isNotEmpty()) {
                    OutlinedButton(onClick = onNavigateToMembers) {
                        Text("View All")
                    }
                }
            }
        }

        if (membersState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (members.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.GroupAdd,
                    title = "Your Gym Roster Is Empty",
                    description = "Add your first gym member or load a starter studio roster to track QR check-ins, trainers, expiring memberships, and billing alerts.",
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onNavigateToMembers,
                                modifier = Modifier.testTag("dash_add_first_member")
                            ) {
                                Text("Add Member")
                            }
                            OutlinedButton(
                                onClick = onLoadSampleRoster,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("dash_load_sample_roster")
                            ) {
                                Text("Load Starter Roster")
                            }
                        }
                    }
                )
            }
        } else {
            items(members.take(4), key = { it.id }) { member ->
                StudioCard(onClick = onNavigateToMembers) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${member.planName} • ${member.fitnessGoal}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${member.workoutsCompleted} sessions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (member.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = PerformanceTeal,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Milestone: ${member.progressPercent}% • ${member.weightKg} kg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (member.checkedIn) "Checked In" else "Goal ${member.weeklyGoal}x/wk",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (member.checkedIn) EmeraldSuccess else ElectricCyan
                            )
                        }
                    }
                }
            }
        }

        // Live Owner Transaction & Automation Messages
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Owner Messages & Alert Feed",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (notifications.isNotEmpty()) {
                    OutlinedButton(onClick = onNavigateToFinances) {
                        Text("Finances")
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                StudioCard {
                    Text(
                        text = "Every membership payment, pending billing reminder, and expiring membership email will appear here automatically for instant owner visibility.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(notifications.take(5), key = { it.id }) { notif ->
                val badgeColor = when (notif.typeEnum) {
                    AlertType.OWNER_TX_ALERT -> EmeraldSuccess
                    AlertType.BILLING_REMINDER -> AmberPulse
                    AlertType.EXPIRY_EMAIL -> ElectricCyan
                    AlertType.STATUS_FOLLOWUP -> PerformanceTeal
                }
                StudioCard(
                    onClick = { if (!notif.read) onMarkNotificationRead(notif.id) },
                    accentBorderColor = if (!notif.read) badgeColor.copy(alpha = 0.7f) else null
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = notif.typeEnum.label, color = badgeColor)
                            if (!notif.read) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "NEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = notif.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = notif.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
