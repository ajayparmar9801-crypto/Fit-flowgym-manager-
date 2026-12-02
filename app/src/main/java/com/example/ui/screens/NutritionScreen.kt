package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiTaskState
import com.example.data.model.BodyProgressEntry
import com.example.data.model.GymMember
import com.example.data.model.NutritionPlan
import com.example.data.model.ScannedMealInsight
import com.example.data.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceTeal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    membersState: UiState<List<GymMember>>,
    nutritionPlansState: UiState<List<NutritionPlan>>,
    progressState: UiState<List<BodyProgressEntry>>,
    nutritionGenState: AiTaskState<NutritionPlan>,
    mealScanState: AiTaskState<ScannedMealInsight>,
    onGenerateNutritionPlan: (
        dietGoal: String,
        dietPreference: String,
        bodyWeightKg: Double,
        activityLevel: String,
        member: GymMember?
    ) -> Unit,
    onUpdateHydration: (NutritionPlan, Double) -> Unit,
    onUpdateAdherence: (NutritionPlan, Long) -> Unit,
    onDeletePlan: (String) -> Unit,
    onLogBodyProgress: (BodyProgressEntry) -> Unit,
    onDeleteBodyProgress: (String) -> Unit,
    onScanMealPhoto: (Bitmap, String) -> Unit,
    onLogScannedMealToPlan: (NutritionPlan, ScannedMealInsight) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val plans = (nutritionPlansState as? UiState.Success)?.data.orEmpty()
    val progressEntries = (progressState as? UiState.Success)?.data.orEmpty()
    val activePlan = plans.firstOrNull()

    var selectedPortalTab by remember { mutableIntStateOf(0) }
    var selectedGoal by remember { mutableStateOf("Lean Muscle") }
    var selectedPref by remember { mutableStateOf("High-Protein") }
    var selectedActivity by remember { mutableStateOf("4-5x Training/Wk") }
    var weightKg by remember { mutableDoubleStateOf(74.0) }
    var selectedMember by remember { mutableStateOf<GymMember?>(null) }
    var scannedMealBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var decodeError by remember { mutableStateOf<String?>(null) }

    val mealPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            decodeError = null
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val source = ImageDecoder.createSource(context.contentResolver, uri)
                            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                                decoder.isMutableRequired = true
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                        }
                    }.getOrNull()
                }
                if (decoded != null) {
                    scannedMealBitmap = decoded
                    onScanMealPhoto(decoded, selectedGoal)
                } else {
                    decodeError = "Could not load selected photo. Try another image."
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            listOf("Macro & Meals", "AI Meal Scan", "Body & Habits").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedPortalTab == idx,
                    onClick = { selectedPortalTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                    modifier = Modifier.testTag("portal_subtab_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        if (selectedPortalTab == 2) {
            BodyProgressPortalTab(
                members = members,
                progressEntries = progressEntries,
                onLogBodyProgress = onLogBodyProgress,
                onDeleteProgress = onDeleteBodyProgress
            )
        } else if (selectedPortalTab == 1) {
            AiMealVisionScannerTab(
                selectedGoal = selectedGoal,
                onSelectGoal = { selectedGoal = it },
                scannedBitmap = scannedMealBitmap,
                decodeError = decodeError,
                mealScanState = mealScanState,
                activePlan = activePlan,
                onPickPhoto = {
                    mealPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onReanalyzePhoto = { bmp -> onScanMealPhoto(bmp, selectedGoal) },
                onLogScannedMealToPlan = onLogScannedMealToPlan
            )
        } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Hero Nutrition Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_nutrition_hero),
                    contentDescription = stringResource(R.string.cd_nutrition_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(label = "INTEGRATED NUTRITION & HEALTH", color = PerformanceTeal)
                    Text(
                        text = "Macro & Hydration Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "AI-calibrated daily meal schedules, macro ratios & hydration logs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        // Active Macro & Hydration Overview
        if (activePlan != null) {
            item {
                StudioCard(accentBorderColor = PerformanceTeal.copy(alpha = 0.5f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activePlan.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val ownerTag = if (activePlan.memberName.isNotBlank()) " • ${activePlan.memberName}" else ""
                                Text(
                                    text = "${activePlan.dietGoal} • ${activePlan.dietPreference}$ownerTag",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(label = "${activePlan.dailyCalories} kcal", color = MaterialTheme.colorScheme.primary)
                        }

                        // Macro Distribution Ring + Breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            MacroDonutChart(
                                protein = activePlan.proteinGrams,
                                carbs = activePlan.carbsGrams,
                                fats = activePlan.fatsGrams
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MacroRow("Protein", "${activePlan.proteinGrams}g", PerformanceTeal)
                                MacroRow("Carbs", "${activePlan.carbsGrams}g", ElectricCyan)
                                MacroRow("Healthy Fats", "${activePlan.fatsGrams}g", AmberPulse)
                            }
                        }

                        // Interactive Hydration Tracker
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.LocalDrink, contentDescription = null, tint = ElectricCyan)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Hydration", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%.2f / %.1f L",
                                            activePlan.hydrationCurrentLiters,
                                            activePlan.waterLiters
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = {
                                        (activePlan.hydrationCurrentLiters / activePlan.waterLiters.coerceAtLeast(0.5))
                                            .toFloat()
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = ElectricCyan
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = { onUpdateHydration(activePlan, 0.25) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("250ml")
                                    }
                                    FilledTonalButton(
                                        onClick = { onUpdateHydration(activePlan, 0.5) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("500ml")
                                    }
                                }
                            }
                        }

                        // Adherence Check-In
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Adherence", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${activePlan.adherencePercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccess
                            )
                        }
                        Slider(
                            value = activePlan.adherencePercent.toFloat(),
                            onValueChange = { onUpdateAdherence(activePlan, it.toLong()) },
                            valueRange = 0f..100f
                        )
                    }
                }
            }
        }

        // AI Nutrition Plan Generator Card
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "AI Nutritional Plan Generator",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (members.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedMember == null,
                                onClick = { selectedMember = null },
                                label = { Text("Personal") }
                            )
                            members.take(5).forEach { member ->
                                FilterChip(
                                    selected = selectedMember?.id == member.id,
                                    onClick = {
                                        selectedMember = member
                                        weightKg = member.weightKg
                                    },
                                    label = { Text(member.fullName.substringBefore(" ")) }
                                )
                            }
                        }
                    }

                    Text("Nutrition Objective", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Lean Muscle", "Fat Loss", "Athletic Fuel", "Recomposition").forEach { goal ->
                            FilterChip(
                                selected = selectedGoal == goal,
                                onClick = { selectedGoal = goal },
                                label = { Text(goal) }
                            )
                        }
                    }

                    Text("Dietary Style", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("High-Protein", "Balanced", "Vegetarian", "Low-Carb Keto", "Vegan").forEach { pref ->
                            FilterChip(
                                selected = selectedPref == pref,
                                onClick = { selectedPref = pref },
                                label = { Text(pref) }
                            )
                        }
                    }

                    Text("Training Volume", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("2-3x/Wk", "4-5x Training/Wk", "6x+ Athlete").forEach { act ->
                            FilterChip(
                                selected = selectedActivity == act,
                                onClick = { selectedActivity = act },
                                label = { Text(act) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Body Weight", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${weightKg.toInt()} kg",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = weightKg.toFloat(),
                        onValueChange = { weightKg = it.toDouble() },
                        valueRange = 45f..140f
                    )

                    if (nutritionGenState is AiTaskState.Error) {
                        Text(
                            text = nutritionGenState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralAlert
                        )
                    }

                    Button(
                        onClick = {
                            onGenerateNutritionPlan(
                                selectedGoal,
                                selectedPref,
                                weightKg,
                                selectedActivity,
                                selectedMember
                            )
                        },
                        enabled = nutritionGenState !is AiTaskState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_ai_nutrition_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (nutritionGenState is AiTaskState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Calculating Macros & Meals...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate AI Meal & Macro Plan")
                        }
                    }
                }
            }
        }

        // Saved Meal Plans & Daily Schedule
        item {
            Text(
                text = "Saved Meal Plans (${plans.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (plans.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Restaurant,
                    title = "No Meal Plans Created",
                    description = "Use the AI Nutritional Plan Generator above to build a tailored macro target and full-day meal plan."
                )
            }
        } else {
            items(plans, key = { it.id }) { plan ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${plan.dailyCalories} kcal • P ${plan.proteinGrams}g • C ${plan.carbsGrams}g • F ${plan.fatsGrams}g",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PerformanceTeal
                                )
                            }
                            IconButton(onClick = { onDeletePlan(plan.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete nutrition plan")
                            }
                        }
                        plan.meals.forEach { meal ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = meal.slot.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${meal.calories} kcal • ${meal.proteinGrams}g P",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan
                                        )
                                    }
                                    Text(
                                        text = meal.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (meal.notes.isNotBlank()) {
                                        Text(
                                            text = meal.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun MacroDonutChart(
    protein: Long,
    carbs: Long,
    fats: Long
) {
    val total = (protein + carbs + fats).coerceAtLeast(1L).toFloat()
    val pSweep = 360f * (protein / total)
    val cSweep = 360f * (carbs / total)
    val fSweep = 360f * (fats / total)

    Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
            drawArc(color = PerformanceTeal, startAngle = -90f, sweepAngle = pSweep, useCenter = false, style = stroke)
            drawArc(color = ElectricCyan, startAngle = -90f + pSweep, sweepAngle = cSweep, useCenter = false, style = stroke)
            drawArc(color = AmberPulse, startAngle = -90f + pSweep + cSweep, sweepAngle = fSweep, useCenter = false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${protein + carbs + fats}g",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "MACROS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MacroRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMealVisionScannerTab(
    selectedGoal: String,
    onSelectGoal: (String) -> Unit,
    scannedBitmap: Bitmap?,
    decodeError: String?,
    mealScanState: AiTaskState<ScannedMealInsight>,
    activePlan: NutritionPlan?,
    onPickPhoto: () -> Unit,
    onReanalyzePhoto: (Bitmap) -> Unit,
    onLogScannedMealToPlan: (NutritionPlan, ScannedMealInsight) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(label = "MULTIMODAL VISION AI", color = ElectricCyan)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "AI Meal & Calorie Scanner",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pick any food or plate photo to instantly estimate calories, protein, carbs, fats & health score.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text("Goal Context", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Lean Muscle", "Fat Loss", "Athletic Fuel", "Recomposition").forEach { goal ->
                            FilterChip(
                                selected = selectedGoal == goal,
                                onClick = { onSelectGoal(goal) },
                                label = { Text(goal) }
                            )
                        }
                    }

                    if (scannedBitmap != null) {
                        Image(
                            bitmap = scannedBitmap.asImageBitmap(),
                            contentDescription = "Selected meal photo for AI nutrition scan",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "No meal photo selected yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Uses Android Photo Picker • zero storage permission required",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!decodeError.isNullOrBlank()) {
                        Text(
                            text = decodeError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralAlert
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickPhoto,
                            enabled = mealScanState !is AiTaskState.Loading,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pick_meal_photo_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (mealScanState is AiTaskState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Scanning...")
                            } else {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (scannedBitmap == null) "Pick Meal Photo" else "Pick Another")
                            }
                        }
                        if (scannedBitmap != null && mealScanState !is AiTaskState.Loading) {
                            FilledTonalButton(
                                onClick = { onReanalyzePhoto(scannedBitmap) },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("reanalyze_meal_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Re-Scan")
                            }
                        }
                    }
                }
            }
        }

        when (mealScanState) {
            is AiTaskState.Error -> {
                item {
                    StudioCard(accentBorderColor = CoralAlert) {
                        Text(
                            text = mealScanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralAlert,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is AiTaskState.Success -> {
                val insight = mealScanState.data
                item {
                    StudioCard(accentBorderColor = EmeraldSuccess.copy(alpha = 0.65f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = insight.dishName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Goal fit: $selectedGoal",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = "Score ${insight.healthScore}/10",
                                    color = if (insight.healthScore >= 7) EmeraldSuccess else AmberPulse
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                MacroDonutChart(
                                    protein = insight.proteinGrams,
                                    carbs = insight.carbsGrams,
                                    fats = insight.fatsGrams
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MacroRow("Calories", "${insight.estimatedCalories} kcal", MaterialTheme.colorScheme.primary)
                                    MacroRow("Protein", "${insight.proteinGrams}g", PerformanceTeal)
                                    MacroRow("Carbs", "${insight.carbsGrams}g", ElectricCyan)
                                    MacroRow("Healthy Fats", "${insight.fatsGrams}g", AmberPulse)
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "AI Coach Tip: ${insight.coachTip}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            if (activePlan != null) {
                                Button(
                                    onClick = { onLogScannedMealToPlan(activePlan, insight) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("add_scanned_meal_to_plan_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add to \"${activePlan.title}\"")
                                }
                            } else {
                                Text(
                                    text = "Create a meal plan in the Macro & Meals tab to save scanned dishes into your daily schedule.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
