package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.StepCounterManager
import com.example.data.model.BodyProgressEntry
import com.example.data.model.GymMember
import com.example.data.model.bmiCategory
import com.example.data.model.computeBmi
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceTeal
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyProgressPortalTab(
    members: List<GymMember>,
    progressEntries: List<BodyProgressEntry>,
    onLogBodyProgress: (BodyProgressEntry) -> Unit,
    onDeleteProgress: (String) -> Unit
) {
    val context = LocalContext.current
    val hasSensor = remember(context) { StepCounterManager.hasStepSensor(context) }
    var hasActivityPermission by remember {
        mutableStateOf(StepCounterManager.hasActivityRecognitionPermission(context))
    }
    var liveSensorSteps by remember { mutableIntStateOf(0) }
    var manualStepsBonus by remember { mutableIntStateOf(0) }
    var dailyWaterLiters by remember { mutableDoubleStateOf(2.0) }

    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPermission = granted
    }

    LaunchedEffect(hasSensor, hasActivityPermission) {
        if (hasSensor && hasActivityPermission) {
            StepCounterManager.observeSessionSteps(context).collect { steps ->
                liveSensorSteps = steps
            }
        }
    }

    val totalStepsToday = (progressEntries.firstOrNull()?.stepsCount?.toInt() ?: 0) + liveSensorSteps + manualStepsBonus
    val stepGoal = 10000

    var selectedMember by remember { mutableStateOf<GymMember?>(null) }
    var weekLabel by remember { mutableStateOf("Week ${progressEntries.size + 1}") }
    var weightInput by remember { mutableStateOf("74.0") }
    var heightInput by remember { mutableStateOf("175") }
    var waistInput by remember { mutableStateOf("81.0") }
    var chestInput by remember { mutableStateOf("100.0") }
    var hipsInput by remember { mutableStateOf("95.0") }
    var armInput by remember { mutableStateOf("35.5") }

    val parsedWeight = (weightInput.toDoubleOrNull() ?: 74.0).coerceIn(20.0, 400.0)
    val parsedHeight = (heightInput.toDoubleOrNull() ?: 175.0).coerceIn(100.0, 250.0)
    val previewBmi = computeBmi(parsedWeight, parsedHeight)
    val bmiStatus = bmiCategory(previewBmi)
    val bmiColor = when {
        previewBmi < 18.5 -> ElectricCyan
        previewBmi < 25.0 -> EmeraldSuccess
        previewBmi < 30.0 -> AmberPulse
        else -> CoralAlert
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Habit Tracker: Step Counter & Water Intake
        item {
            StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.55f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.DirectionsWalk, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("Daily Step Counter", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(
                            label = if (hasSensor && hasActivityPermission) "Live Sensor" else "Manual + Sensor",
                            color = if (hasSensor && hasActivityPermission) EmeraldSuccess else AmberPulse
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "$totalStepsToday steps",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Goal: $stepGoal",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (totalStepsToday.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = ElectricCyan
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasSensor && !hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            OutlinedButton(
                                onClick = { activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Enable Step Sensor")
                            }
                        }
                        FilledTonalButton(
                            onClick = { manualStepsBonus += 500 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_steps_500_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+500 Steps")
                        }
                        FilledTonalButton(
                            onClick = { manualStepsBonus += 2000 },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+2k Walk")
                        }
                    }

                    // Daily Water Quick-Log
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalDrink, contentDescription = null, tint = PerformanceTeal)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.US, "Water Intake: %.2f / 3.5 L", dailyWaterLiters),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { dailyWaterLiters = (dailyWaterLiters + 0.25).coerceAtMost(10.0) }) {
                                Text("+250ml")
                            }
                            OutlinedButton(onClick = { dailyWaterLiters = (dailyWaterLiters + 0.5).coerceAtMost(10.0) }) {
                                Text("+500ml")
                            }
                        }
                    }
                }
            }
        }

        // Body Progress & BMI Logger
        item {
            StudioCard(accentBorderColor = PerformanceTeal.copy(alpha = 0.55f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MonitorWeight, contentDescription = null, tint = PerformanceTeal)
                            Spacer(Modifier.width(8.dp))
                            Text("Log Body Metrics & BMI", style = MaterialTheme.typography.titleLarge)
                        }
                        StatusPill(label = "BMI $previewBmi • $bmiStatus", color = bmiColor)
                    }

                    if (members.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedMember == null,
                                onClick = { selectedMember = null },
                                label = { Text("Personal") }
                            )
                            members.take(5).forEach { m ->
                                FilterChip(
                                    selected = selectedMember?.id == m.id,
                                    onClick = {
                                        selectedMember = m
                                        weightInput = m.weightKg.toString()
                                    },
                                    label = { Text(m.fullName.substringBefore(" ")) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = weekLabel,
                        onValueChange = { weekLabel = it },
                        label = { Text("Entry Label (e.g., Week 4)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = waistInput,
                            onValueChange = { waistInput = it },
                            label = { Text("Waist (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = chestInput,
                            onValueChange = { chestInput = it },
                            label = { Text("Chest (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hipsInput,
                            onValueChange = { hipsInput = it },
                            label = { Text("Hips (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = armInput,
                            onValueChange = { armInput = it },
                            label = { Text("Arm (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            onLogBodyProgress(
                                BodyProgressEntry(
                                    memberId = selectedMember?.id ?: "",
                                    memberName = selectedMember?.fullName ?: "Personal",
                                    weightKg = parsedWeight,
                                    heightCm = parsedHeight,
                                    bmi = previewBmi,
                                    waistCm = (waistInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 250.0),
                                    chestCm = (chestInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 250.0),
                                    hipsCm = (hipsInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 250.0),
                                    armCm = (armInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 120.0),
                                    waterLiters = dailyWaterLiters,
                                    stepsCount = totalStepsToday.toLong().coerceIn(0L, 200_000L),
                                    weekLabel = weekLabel.trim().ifEmpty { "Check-In" }
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_body_progress_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Progress & Habit Log")
                    }
                }
            }
        }

        // Body Progress Trend Chart
        if (progressEntries.size >= 2) {
            item {
                val ordered = progressEntries.reversed()
                StudioCard {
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
                                Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = PerformanceTeal)
                                Spacer(Modifier.width(8.dp))
                                Text("Weight & Waist Trend", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${ordered.first().weightKg}kg -> ${ordered.last().weightKg}kg",
                                style = MaterialTheme.typography.labelMedium,
                                color = PerformanceTeal
                            )
                        }
                        ProgressTrendCanvas(entries = ordered)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Teal: Weight (kg)", style = MaterialTheme.typography.labelSmall, color = PerformanceTeal)
                            Text("Cyan: Waist (cm)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                    }
                }
            }
        }

        item {
            Text("Progress Logs (${progressEntries.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (progressEntries.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    title = "No Body Progress Logs Yet",
                    description = "Log weekly weight, BMI, waist/chest/hips/arm measurements, water intake, and steps to visualize body transformation charts."
                )
            }
        } else {
            items(progressEntries, key = { it.id }) { entry ->
                StudioCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${entry.weekLabel} • ${entry.memberName}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${entry.weightKg} kg • BMI ${entry.bmi} (${bmiCategory(entry.bmi)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PerformanceTeal
                            )
                            Text(
                                text = "Waist ${entry.waistCm}cm • Chest ${entry.chestCm}cm • ${entry.waterLiters}L • ${entry.stepsCount} steps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteProgress(entry.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete progress log")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressTrendCanvas(entries: List<BodyProgressEntry>) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
    ) {
        val w = size.width
        val h = size.height
        val pad = 16.dp.toPx()
        val plotW = (w - pad * 2).coerceAtLeast(1f)
        val plotH = (h - pad * 2).coerceAtLeast(1f)

        for (i in 0..2) {
            val y = pad + (plotH / 2f) * i
            drawLine(gridColor, Offset(pad, y), Offset(w - pad, y), strokeWidth = 1.dp.toPx())
        }

        fun drawSeries(values: List<Double>, lineColor: Color) {
            val minV = (values.minOrNull() ?: 0.0) - 1.5
            val maxV = (values.maxOrNull() ?: 1.0) + 1.5
            val span = (maxV - minV).coerceAtLeast(1.0)
            val path = Path()
            val points = values.mapIndexed { idx, v ->
                val x = pad + (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * plotW
                val normY = ((v - minV) / span).toFloat().coerceIn(0f, 1f)
                val y = pad + plotH * (1f - normY)
                Offset(x, y)
            }
            points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEach { pt ->
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
            }
        }

        drawSeries(entries.map { it.weightKg }, PerformanceTeal)
        if (entries.any { it.waistCm > 0.0 }) {
            drawSeries(entries.map { it.waistCm }, ElectricCyan)
        }
    }
}
