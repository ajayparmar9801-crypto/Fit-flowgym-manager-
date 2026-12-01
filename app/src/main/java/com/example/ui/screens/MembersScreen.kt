package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AttendanceRecord
import com.example.data.model.GymAccount
import com.example.data.model.GymMember
import com.example.data.model.MemberStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.Trainer
import com.example.data.model.UiState
import com.example.data.model.formatCurrency
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.memberStatusColor
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceTeal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MembersScreen(
    gymAccountState: UiState<GymAccount?>,
    membersState: UiState<List<GymMember>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    trainersState: UiState<List<Trainer>>,
    isBusy: Boolean,
    onSaveMember: (GymMember) -> Unit,
    onUpdateStatus: (GymMember, MemberStatus, String) -> Unit,
    onLogProgress: (GymMember) -> Unit,
    onDeleteMember: (GymMember) -> Unit,
    onCollectPayment: (GymMember) -> Unit,
    onSendFollowUpEmail: (GymMember) -> Unit,
    onSendWhatsAppReminder: (GymMember) -> Unit,
    onToggleCheckInOut: (GymMember, String) -> Unit,
    onCheckInByQrToken: (String) -> Unit,
    onSaveTrainer: (Trainer) -> Unit,
    onDeleteTrainer: (Trainer) -> Unit,
    onAssignTrainerToMember: (GymMember, Trainer?) -> Unit,
    onLoadSampleRoster: () -> Unit
) {
    val account = (gymAccountState as? UiState.Success)?.data
    val currency = account?.currencySymbol ?: "$"
    val gymName = account?.gymName ?: "IronPulse Studio"
    val gymCapacity = account?.gymCapacity ?: 50L
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val trainers = (trainersState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<MemberStatus?>(null) }
    var editingMember by remember { mutableStateOf<GymMember?>(null) }
    var showMemberEditor by remember { mutableStateOf(false) }

    val filteredMembers = remember(members, searchQuery, statusFilter) {
        members.filter { m ->
            val matchesSearch = searchQuery.isBlank() ||
                m.fullName.contains(searchQuery, ignoreCase = true) ||
                m.email.contains(searchQuery, ignoreCase = true) ||
                m.planName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = statusFilter == null || m.statusEnum == statusFilter
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingMember = null
                        showMemberEditor = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_member_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_member))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                listOf("Members", "QR Pass", "Trainers").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        modifier = Modifier.testTag("members_subtab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    label = { Text("Search name, email, or plan") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = statusFilter == null,
                                        onClick = { statusFilter = null },
                                        label = { Text("All (${members.size})") }
                                    )
                                    MemberStatus.entries.forEach { st ->
                                        val count = members.count { it.statusEnum == st }
                                        FilterChip(
                                            selected = statusFilter == st,
                                            onClick = { statusFilter = st },
                                            label = { Text("${st.label} ($count)") }
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredMembers.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Filled.GroupAdd,
                                    title = if (members.isEmpty()) "No Gym Members Added" else "No Matching Members",
                                    description = if (members.isEmpty()) {
                                        "Add your gym members to track active plans, QR check-ins, trainers, WhatsApp reminders, and billing follow-ups."
                                    } else {
                                        "Try clearing the search box or switching status filter chips."
                                    },
                                    action = {
                                        if (members.isEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Button(onClick = {
                                                    editingMember = null
                                                    showMemberEditor = true
                                                }) {
                                                    Text("Add First Member")
                                                }
                                                OutlinedButton(onClick = onLoadSampleRoster, enabled = !isBusy) {
                                                    Text("Load Sample Roster")
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        } else {
                            items(filteredMembers, key = { it.id }) { member ->
                                MemberCard(
                                    member = member,
                                    currency = currency,
                                    onEdit = {
                                        editingMember = member
                                        showMemberEditor = true
                                    },
                                    onUpdateStatus = { newStatus ->
                                        onUpdateStatus(
                                            member,
                                            newStatus,
                                            "Status updated to ${newStatus.label} for follow-up"
                                        )
                                    },
                                    onLogProgress = { onLogProgress(member) },
                                    onCollectPayment = { onCollectPayment(member) },
                                    onSendFollowUpEmail = { onSendFollowUpEmail(member) },
                                    onSendWhatsAppReminder = { onSendWhatsAppReminder(member) },
                                    onDelete = { onDeleteMember(member) }
                                )
                            }
                        }
                    }
                }
                1 -> QrAttendanceTab(
                    gymName = gymName,
                    gymCapacity = gymCapacity,
                    members = members,
                    attendance = attendance,
                    onToggleCheckInOut = onToggleCheckInOut,
                    onCheckInByQrToken = onCheckInByQrToken
                )
                2 -> TrainersTab(
                    trainers = trainers,
                    members = members,
                    onSaveTrainer = onSaveTrainer,
                    onDeleteTrainer = onDeleteTrainer,
                    onAssignTrainerToMember = onAssignTrainerToMember
                )
            }
        }
    }

    if (showMemberEditor) {
        MemberEditorSheet(
            initial = editingMember,
            trainers = trainers,
            onDismiss = { showMemberEditor = false },
            onSave = { updated ->
                onSaveMember(updated)
                showMemberEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberCard(
    member: GymMember,
    currency: String,
    onEdit: () -> Unit,
    onUpdateStatus: (MemberStatus) -> Unit,
    onLogProgress: () -> Unit,
    onCollectPayment: () -> Unit,
    onSendFollowUpEmail: () -> Unit,
    onSendWhatsAppReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val daysLeft = member.daysUntilExpiry()
    val expiryLabel = when {
        daysLeft < 0 -> "Expired ${-daysLeft}d ago"
        daysLeft == 0L -> "Expires today"
        else -> "$daysLeft days left"
    }

    StudioCard(
        accentBorderColor = memberStatusColor(member.statusEnum).copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${member.planName} • ${formatCurrency(member.monthlyFeeCents, currency)}/mo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${member.email} • $expiryLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit member")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete member")
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(member.statusEnum.label, memberStatusColor(member.statusEnum))
                StatusPill("Billing: ${member.paymentEnum.label}", paymentStatusColor(member.paymentEnum))
                if (member.checkedIn) {
                    StatusPill("On Floor", EmeraldSuccess)
                }
                if (member.assignedTrainerName.isNotBlank()) {
                    StatusPill("PT: ${member.assignedTrainerName}", PerformanceTeal)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${member.fitnessGoal} • ${member.workoutsCompleted} workouts",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${member.progressPercent}% • ${member.weightKg}kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = PerformanceTeal
                    )
                }
                LinearProgressIndicator(
                    progress = { (member.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = PerformanceTeal
                )
            }

            if (member.lastFollowUpSummary.isNotBlank()) {
                Text(
                    text = "Latest update: ${member.lastFollowUpSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MemberStatus.entries.forEach { st ->
                    FilterChip(
                        selected = member.statusEnum == st,
                        onClick = { onUpdateStatus(st) },
                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onLogProgress,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("+Workout", maxLines = 1)
                }
                Button(
                    onClick = onCollectPayment,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pay", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onSendWhatsAppReminder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("whatsapp_reminder_btn")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = stringResource(R.string.cd_whatsapp_reminder), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Send WhatsApp Reminder", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSendFollowUpEmail
                ) {
                    Icon(Icons.Filled.MarkEmailRead, contentDescription = stringResource(R.string.cd_send_email), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Email", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MemberEditorSheet(
    initial: GymMember?,
    trainers: List<Trainer>,
    onDismiss: () -> Unit,
    onSave: (GymMember) -> Unit
) {
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var planName by remember { mutableStateOf(initial?.planName ?: "Elite AI Pro") }
    var feeDollars by remember { mutableStateOf(((initial?.monthlyFeeCents ?: 9900L) / 100L).toString()) }
    var fitnessGoal by remember { mutableStateOf(initial?.fitnessGoal ?: "Muscle Gain") }
    var weightText by remember { mutableStateOf((initial?.weightKg ?: 72.0).toString()) }
    var expiryDaysText by remember {
        val days = initial?.daysUntilExpiry()?.toString() ?: "30"
        mutableStateOf(days)
    }
    var memberStatus by remember { mutableStateOf(initial?.statusEnum ?: MemberStatus.ACTIVE) }
    var paymentStatus by remember { mutableStateOf(initial?.paymentEnum ?: PaymentStatus.PAID) }
    var selectedTrainerId by remember { mutableStateOf(initial?.assignedTrainerId ?: "") }
    var selectedTrainerName by remember { mutableStateOf(initial?.assignedTrainerName ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Add Gym Member" else "Edit ${initial.fullName}",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Member Email (for expiry notifications)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("WhatsApp Phone Number (e.g., +919876543210)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Membership Tier", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Basic Access" to "49",
                    "Strength Unlimited" to "99",
                    "Elite AI Pro" to "129",
                    "Transformation Coaching" to "179"
                ).forEach { (tier, fee) ->
                    FilterChip(
                        selected = planName == tier,
                        onClick = {
                            planName = tier
                            feeDollars = fee
                        },
                        label = { Text("$tier ($fee)") }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = feeDollars,
                    onValueChange = { feeDollars = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monthly Fee") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = expiryDaysText,
                    onValueChange = { expiryDaysText = it },
                    label = { Text("Days Until Expiry") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fitnessGoal,
                    onValueChange = { fitnessGoal = it },
                    label = { Text("Fitness Goal") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (trainers.isNotEmpty()) {
                Text("Assign Personal Trainer", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTrainerId.isBlank() && selectedTrainerName.isBlank(),
                        onClick = {
                            selectedTrainerId = ""
                            selectedTrainerName = ""
                        },
                        label = { Text("None") }
                    )
                    trainers.forEach { tr ->
                        FilterChip(
                            selected = selectedTrainerId == tr.id || selectedTrainerName == tr.fullName,
                            onClick = {
                                selectedTrainerId = tr.id
                                selectedTrainerName = tr.fullName
                            },
                            label = { Text(tr.fullName) }
                        )
                    }
                }
            }

            Text("Status & Payment State", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemberStatus.entries.forEach { st ->
                    FilterChip(
                        selected = memberStatus == st,
                        onClick = { memberStatus = st },
                        label = { Text(st.label) }
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentStatus.entries.forEach { ps ->
                    FilterChip(
                        selected = paymentStatus == ps,
                        onClick = { paymentStatus = ps },
                        label = { Text("Pay: ${ps.label}") }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Coach & Follow-Up Notes") },
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanEmail = email.trim()
                    if (cleanName.length < 2) {
                        validationError = "Please enter a name (at least 2 characters)."
                        return@Button
                    }
                    if (!cleanEmail.contains("@") || cleanEmail.length < 3) {
                        validationError = "Please enter a valid email address."
                        return@Button
                    }
                    val feeCents = (feeDollars.toLongOrNull() ?: 99L) * 100L
                    val weight = (weightText.toDoubleOrNull() ?: 72.0).coerceIn(20.0, 400.0)
                    val days = expiryDaysText.toLongOrNull() ?: 30L
                    val expiryMs = System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L

                    onSave(
                        (initial ?: GymMember()).copy(
                            fullName = cleanName,
                            email = cleanEmail,
                            phone = phone.trim(),
                            planName = planName,
                            monthlyFeeCents = feeCents,
                            memberStatus = memberStatus.name,
                            paymentStatus = paymentStatus.name,
                            fitnessGoal = fitnessGoal.trim().ifEmpty { "Strength" },
                            expiryEpochMs = expiryMs,
                            weightKg = weight,
                            assignedTrainerId = selectedTrainerId,
                            assignedTrainerName = selectedTrainerName,
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_member_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (initial == null) "Save New Member" else "Update Member")
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
