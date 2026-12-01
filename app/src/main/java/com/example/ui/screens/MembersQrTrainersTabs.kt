package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.QrCodeHelper
import com.example.data.model.AttendanceRecord
import com.example.data.model.GymMember
import com.example.data.model.Trainer
import com.example.data.model.calculateCrowdPercentage
import com.example.ui.components.CircularProgressGauge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceTeal
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrAttendanceTab(
    gymName: String,
    gymCapacity: Long,
    members: List<GymMember>,
    attendance: List<AttendanceRecord>,
    onToggleCheckInOut: (GymMember, String) -> Unit,
    onCheckInByQrToken: (String) -> Unit
) {
    val checkedInCount = members.count { it.checkedIn }
    val crowdPct = calculateCrowdPercentage(checkedInCount, gymCapacity)
    val crowdColor = when {
        crowdPct >= 80 -> CoralAlert
        crowdPct >= 45 -> AmberPulse
        else -> EmeraldSuccess
    }

    var selectedQrMember by remember(members) { mutableStateOf(members.firstOrNull()) }
    var showGymPass by remember { mutableStateOf(false) }
    var qrLookupInput by remember { mutableStateOf("") }

    val qrPayload = if (showGymPass || selectedQrMember == null) {
        "ironpulse://checkin/gym/${gymName.lowercase().replace(" ", "_")}"
    } else {
        selectedQrMember!!.effectiveQrPayload()
    }
    val qrBitmap = remember(qrPayload) { QrCodeHelper.generateQrBitmap(qrPayload, 420) }
    val timeFmt = remember { SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                        progress = crowdPct / 100f,
                        color = crowdColor,
                        size = 70.dp,
                        strokeWidth = 7.dp,
                        centerLabel = "$crowdPct%"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Gym Crowd Meter", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$checkedInCount / $gymCapacity checked in right now",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // QR Code Generator Card
        item {
            StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.5f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("QR Check-In Pass", style = MaterialTheme.typography.titleLarge)
                        }
                        StatusPill(
                            label = if (showGymPass || selectedQrMember == null) "Gym Desk" else "Member Pass",
                            color = ElectricCyan
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showGymPass || selectedQrMember == null,
                            onClick = { showGymPass = true },
                            label = { Text("Gym Front Desk") }
                        )
                        members.take(6).forEach { m ->
                            FilterChip(
                                selected = !showGymPass && selectedQrMember?.id == m.id,
                                onClick = {
                                    showGymPass = false
                                    selectedQrMember = m
                                },
                                label = { Text(m.fullName.substringBefore(" ")) }
                            )
                        }
                    }

                    if (qrBitmap != null) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.size(200.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = stringResource(R.string.cd_qr_code),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Text(
                        text = qrPayload,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = qrLookupInput,
                            onValueChange = { qrLookupInput = it },
                            label = { Text("Scan / Enter QR Token or Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onCheckInByQrToken(qrLookupInput)
                                qrLookupInput = ""
                            },
                            enabled = qrLookupInput.isNotBlank(),
                            modifier = Modifier.testTag("qr_verify_btn")
                        ) {
                            Text("Toggle")
                        }
                    }
                }
            }
        }

        // Quick Check-In / Check-Out Toggle Roster
        item {
            Text(
                text = "Quick Check-In / Check-Out (${members.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (members.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.QrCode2,
                    title = "No Members for Attendance",
                    description = "Add members first to generate personal QR passes and track live floor check-ins."
                )
            }
        } else {
            items(members, key = { "qr_${it.id}" }) { member ->
                StudioCard(
                    accentBorderColor = if (member.checkedIn) EmeraldSuccess.copy(alpha = 0.6f) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (member.checkedIn) "Currently on floor" else "Checked out • ${member.planName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (member.checkedIn) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onToggleCheckInOut(member, "QR_SCAN") },
                            modifier = Modifier.testTag("toggle_checkin_${member.id}")
                        ) {
                            Icon(
                                imageVector = if (member.checkedIn) Icons.Filled.Logout else Icons.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (member.checkedIn) "Check Out" else "Check In")
                        }
                    }
                }
            }
        }

        // Recent Attendance Log
        item {
            Text(
                text = "Attendance Log (${attendance.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(attendance.take(15), key = { it.id }) { rec ->
            val isCheckIn = rec.action == "CHECK_IN"
            StudioCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rec.memberName, style = MaterialTheme.typography.titleMedium)
                        val ts = rec.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Just now"
                        Text(
                            text = "${rec.method} • $ts • Floor: ${rec.crowdAfter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (isCheckIn) "CHECK IN" else "CHECK OUT",
                        color = if (isCheckIn) EmeraldSuccess else AmberPulse
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrainersTab(
    trainers: List<Trainer>,
    members: List<GymMember>,
    onSaveTrainer: (Trainer) -> Unit,
    onDeleteTrainer: (Trainer) -> Unit,
    onAssignTrainerToMember: (GymMember, Trainer?) -> Unit
) {
    var editingTrainer by remember { mutableStateOf<Trainer?>(null) }
    var showTrainerEditor by remember { mutableStateOf(false) }
    var assigningTrainer by remember { mutableStateOf<Trainer?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Personal Trainers (${trainers.size})", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Manage coach schedules & member assignments",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingTrainer = null
                        showTrainerEditor = true
                    },
                    modifier = Modifier.testTag("add_trainer_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Trainer")
                }
            }
        }

        if (trainers.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.SportsGymnastics,
                    title = "No Personal Trainers Added",
                    description = "Add your coaching staff, shift schedules, and assign personal trainers to active members.",
                    action = {
                        Button(onClick = {
                            editingTrainer = null
                            showTrainerEditor = true
                        }) {
                            Text("Add First Trainer")
                        }
                    }
                )
            }
        } else {
            items(trainers, key = { it.id }) { trainer ->
                val assignedMembers = members.filter {
                    it.assignedTrainerId == trainer.id ||
                        (it.assignedTrainerId.isBlank() && it.assignedTrainerName.equals(trainer.fullName, ignoreCase = true))
                }
                StudioCard(accentBorderColor = if (trainer.active) PerformanceTeal.copy(alpha = 0.5f) else null) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(trainer.fullName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = trainer.specialty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PerformanceTeal
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingTrainer = trainer
                                    showTrainerEditor = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit trainer")
                                }
                                IconButton(onClick = { onDeleteTrainer(trainer) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete trainer")
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = if (trainer.active) "On Roster" else "Off Duty",
                                color = if (trainer.active) EmeraldSuccess else AmberPulse
                            )
                            StatusPill(
                                label = "${assignedMembers.size} client(s)",
                                color = ElectricCyan
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = trainer.scheduleSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (assignedMembers.isNotEmpty()) {
                            Text(
                                text = "Assigned: ${assignedMembers.joinToString { it.fullName }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = { assigningTrainer = trainer },
                            enabled = members.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Assign Member to ${trainer.fullName.substringBefore(" ")}")
                        }
                    }
                }
            }
        }
    }

    if (showTrainerEditor) {
        var name by remember(editingTrainer) { mutableStateOf(editingTrainer?.fullName ?: "") }
        var specialty by remember(editingTrainer) { mutableStateOf(editingTrainer?.specialty ?: "Strength & Hypertrophy") }
        var phone by remember(editingTrainer) { mutableStateOf(editingTrainer?.phone ?: "") }
        var email by remember(editingTrainer) { mutableStateOf(editingTrainer?.email ?: "") }
        var schedule by remember(editingTrainer) { mutableStateOf(editingTrainer?.scheduleSummary ?: "Mon-Sat • 6:00 AM - 2:00 PM") }
        var active by remember(editingTrainer) { mutableStateOf(editingTrainer?.active ?: true) }
        var error by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showTrainerEditor = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingTrainer == null) "Add Personal Trainer" else "Edit Trainer",
                    style = MaterialTheme.typography.headlineMedium
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Trainer Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("Specialty (e.g., Strength, HIIT, Yoga)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Weekly Schedule") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active on Schedule", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            error = "Trainer name must be at least 2 characters."
                            return@Button
                        }
                        onSaveTrainer(
                            (editingTrainer ?: Trainer()).copy(
                                fullName = name.trim(),
                                specialty = specialty.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                scheduleSummary = schedule.trim(),
                                active = active
                            )
                        )
                        showTrainerEditor = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_trainer_btn")
                ) {
                    Text("Save Trainer")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (assigningTrainer != null) {
        val targetTrainer = assigningTrainer!!
        ModalBottomSheet(onDismissRequest = { assigningTrainer = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Assign Members to ${targetTrainer.fullName}", style = MaterialTheme.typography.headlineMedium)
                members.forEach { member ->
                    val isAssigned = member.assignedTrainerId == targetTrainer.id ||
                        member.assignedTrainerName.equals(targetTrainer.fullName, ignoreCase = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = member.assignedTrainerName.ifBlank { "No trainer assigned" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isAssigned) {
                            OutlinedButton(onClick = {
                                onAssignTrainerToMember(member, null)
                            }) {
                                Text("Unassign")
                            }
                        } else {
                            Button(onClick = {
                                onAssignTrainerToMember(member, targetTrainer)
                            }) {
                                Text("Assign")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
