package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiTaskState
import com.example.data.model.CoachChatMessage
import com.example.data.model.GymMember
import com.example.data.model.UiState
import com.example.data.model.WorkoutRoutine
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PerformanceTeal
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachScreen(
    membersState: UiState<List<GymMember>>,
    routinesState: UiState<List<WorkoutRoutine>>,
    workoutGenState: AiTaskState<WorkoutRoutine>,
    liveBriefingState: AiTaskState<String>,
    chatMessages: List<CoachChatMessage>,
    isChatStreaming: Boolean,
    onGenerateWorkout: (
        goal: String,
        difficulty: String,
        equipment: String,
        targetMuscles: String,
        durationMinutes: Int,
        focusNotes: String,
        member: GymMember?
    ) -> Unit,
    onSaveRoutine: (WorkoutRoutine) -> Unit,
    onToggleExercise: (WorkoutRoutine, Int) -> Unit,
    onCompleteSession: (WorkoutRoutine, GymMember?) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSendChatMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val savedRoutines = (routinesState as? UiState.Success)?.data.orEmpty()

    var selectedGoal by remember { mutableStateOf("Hypertrophy") }
    var selectedLevel by remember { mutableStateOf("Intermediate") }
    var selectedEquipment by remember { mutableStateOf("Full Gym") }
    var selectedMuscles by remember { mutableStateOf("Upper Body & Core") }
    var durationMinutes by remember { mutableIntStateOf(45) }
    var focusNotes by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf<GymMember?>(null) }
    var chatInput by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Generator, 1 = Library, 2 = Coach Chat

    // Hands-Free Voice Coach (Android TextToSpeech)
    var voiceCoachEnabled by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale.US
                ttsReady = true
            }
        }
        ttsInstance = engine
        onDispose {
            ttsReady = false
            engine.stop()
            engine.shutdown()
            ttsInstance = null
        }
    }

    fun speakCue(text: String) {
        if (ttsReady && text.isNotBlank()) {
            ttsInstance?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ironpulse_coach_cue")
        }
    }

    // Live rest timer with optional voice cues
    var restSecondsRemaining by remember { mutableIntStateOf(0) }
    var wasRestTimerActive by remember { mutableStateOf(false) }
    LaunchedEffect(restSecondsRemaining, voiceCoachEnabled, ttsReady) {
        if (restSecondsRemaining > 0) {
            wasRestTimerActive = true
            if (voiceCoachEnabled && restSecondsRemaining in 1..3) {
                speakCue(restSecondsRemaining.toString())
            }
            delay(1000L)
            restSecondsRemaining -= 1
        } else if (wasRestTimerActive) {
            wasRestTimerActive = false
            if (voiceCoachEnabled) {
                speakCue("Rest complete. Start your next set!")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero AI Coach Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_coach_hero),
                    contentDescription = stringResource(R.string.cd_ai_coach_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(label = "REAL-TIME AI FITNESS COACH", color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Adaptive Workout Lab",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Personalized routines, live coaching cues & instant progression",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        // Mode Switcher Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("AI Builder", "Saved (${savedRoutines.size})", "Live Chat").forEachIndexed { index, label ->
                    FilterChip(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hands-Free Voice Coach Bar
        item {
            StudioCard(accentBorderColor = if (voiceCoachEnabled) PerformanceTeal else null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (voiceCoachEnabled) Icons.Filled.RecordVoiceOver else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Hands-free voice coach",
                            tint = if (voiceCoachEnabled) PerformanceTeal else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = "Hands-Free Voice Coach",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Auto-speaks 3-2-1 rest countdown & workout briefings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = voiceCoachEnabled,
                        onCheckedChange = { enabled ->
                            voiceCoachEnabled = enabled
                            if (enabled) {
                                speakCue("Voice coach enabled. Ready for your next set.")
                            } else {
                                ttsInstance?.stop()
                            }
                        },
                        modifier = Modifier.testTag("voice_coach_switch")
                    )
                }
            }
        }

        // Live Rest Timer Pill if active
        if (restSecondsRemaining > 0) {
            item {
                StudioCard(accentBorderColor = ElectricCyan) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Rest Timer: ${restSecondsRemaining}s",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                        }
                        OutlinedButton(onClick = { restSecondsRemaining = 0 }) {
                            Text("Reset")
                        }
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                // AI Routine Builder Form
                item {
                    StudioCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Configure Session Parameters",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (members.isNotEmpty()) {
                                Text(
                                    text = "Assign to Member (Optional)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedMember == null,
                                        onClick = { selectedMember = null },
                                        label = { Text("Personal") }
                                    )
                                    members.take(5).forEach { member ->
                                        FilterChip(
                                            selected = selectedMember?.id == member.id,
                                            onClick = { selectedMember = member },
                                            label = { Text(member.fullName.substringBefore(" ")) }
                                        )
                                    }
                                }
                            }

                            Text("Fitness Goal", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Hypertrophy", "Strength", "Fat Loss", "Athletic HIIT", "Mobility").forEach { goal ->
                                    FilterChip(
                                        selected = selectedGoal == goal,
                                        onClick = { selectedGoal = goal },
                                        label = { Text(goal) }
                                    )
                                }
                            }

                            Text("Experience & Equipment", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Beginner", "Intermediate", "Advanced").forEach { level ->
                                    FilterChip(
                                        selected = selectedLevel == level,
                                        onClick = { selectedLevel = level },
                                        label = { Text(level) }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Full Gym", "Dumbbells Only", "Kettlebells", "Bodyweight").forEach { eq ->
                                    FilterChip(
                                        selected = selectedEquipment == eq,
                                        onClick = { selectedEquipment = eq },
                                        label = { Text(eq) }
                                    )
                                }
                            }

                            Text("Target Focus", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Upper Body & Core", "Lower Body Power", "Push Split", "Pull Split", "Full Body").forEach { muscle ->
                                    FilterChip(
                                        selected = selectedMuscles == muscle,
                                        onClick = { selectedMuscles = muscle },
                                        label = { Text(muscle) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Duration", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "$durationMinutes min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = durationMinutes.toFloat(),
                                onValueChange = { durationMinutes = it.toInt() },
                                valueRange = 15f..90f,
                                steps = 14
                            )

                            OutlinedTextField(
                                value = focusNotes,
                                onValueChange = { focusNotes = it },
                                label = { Text("Focus or injury notes (optional)") },
                                placeholder = { Text("e.g., shoulder friendly, focus on explosiveness") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    onGenerateWorkout(
                                        selectedGoal,
                                        selectedLevel,
                                        selectedEquipment,
                                        selectedMuscles,
                                        durationMinutes,
                                        focusNotes,
                                        selectedMember
                                    )
                                },
                                enabled = workoutGenState !is AiTaskState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("generate_ai_workout_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (workoutGenState is AiTaskState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generating Real-Time Routine...")
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generate Personalized Routine")
                                }
                            }
                        }
                    }
                }

                // Live Streaming Coach Briefing
                item {
                    AnimatedVisibility(visible = liveBriefingState !is AiTaskState.Idle) {
                        val briefText = when (liveBriefingState) {
                            is AiTaskState.Loading -> "Analyzing recovery & training profile..."
                            is AiTaskState.Streaming -> liveBriefingState.text
                            is AiTaskState.Success -> liveBriefingState.data
                            is AiTaskState.Error -> liveBriefingState.message
                            AiTaskState.Idle -> ""
                        }
                        StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.6f)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = ElectricCyan)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Live Coach Briefing",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ElectricCyan
                                        )
                                    }
                                    if (liveBriefingState is AiTaskState.Success) {
                                        IconButton(
                                            onClick = { speakCue(liveBriefingState.data) },
                                            modifier = Modifier.testTag("speak_briefing_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Speak AI Coach briefing",
                                                tint = ElectricCyan
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = briefText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Generated Workout Result Card
                item {
                    when (workoutGenState) {
                        is AiTaskState.Error -> {
                            StudioCard(accentBorderColor = CoralAlert) {
                                Text(
                                    text = workoutGenState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoralAlert,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        is AiTaskState.Success -> {
                            val routine = workoutGenState.data
                            RoutineDetailCard(
                                routine = routine,
                                isSaved = false,
                                onSave = { onSaveRoutine(routine) },
                                onStartRestTimer = { sec -> restSecondsRemaining = sec },
                                onToggleExercise = null,
                                onCompleteSession = null,
                                onDelete = null
                            )
                        }
                        else -> Unit
                    }
                }
            }

            1 -> {
                if (savedRoutines.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Filled.FitnessCenter,
                            title = "No Saved Routines Yet",
                            description = "Generate a personalized routine with the AI Builder and save it here to track completed sets and member sessions.",
                            action = {
                                Button(onClick = { activeTab = 0 }) {
                                    Text("Open AI Builder")
                                }
                            }
                        )
                    }
                } else {
                    items(savedRoutines, key = { it.id }) { routine ->
                        val assignedMember = members.firstOrNull { it.id == routine.memberId }
                        RoutineDetailCard(
                            routine = routine,
                            isSaved = true,
                            onSave = null,
                            onStartRestTimer = { sec -> restSecondsRemaining = sec },
                            onToggleExercise = { idx -> onToggleExercise(routine, idx) },
                            onCompleteSession = { onCompleteSession(routine, assignedMember) },
                            onDelete = { onDeleteRoutine(routine.id) }
                        )
                    }
                }
            }

            else -> {
                items(chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    RoundedCornerShape(18.dp)
                                )
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (msg.isUser) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            label = { Text("Ask AI Coach anything...") },
                            placeholder = { Text("e.g., Swap barbell bench for knee-safe leg day") },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val text = chatInput
                                chatInput = ""
                                onSendChatMessage(text)
                            },
                            enabled = !isChatStreaming && chatInput.isNotBlank(),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("send_coach_chat_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineDetailCard(
    routine: WorkoutRoutine,
    isSaved: Boolean,
    onSave: (() -> Unit)?,
    onStartRestTimer: (Int) -> Unit,
    onToggleExercise: ((Int) -> Unit)?,
    onCompleteSession: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    StudioCard(accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val assignee = if (routine.memberName.isNotBlank()) " • For ${routine.memberName}" else ""
                    Text(
                        text = "${routine.fitnessGoal} • ${routine.difficulty} • ${routine.durationMinutes}m$assignee",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isSaved && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete routine",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(label = "${routine.estimatedCalories} kcal", color = AmberPulse)
                StatusPill(label = routine.targetMuscles, color = PerformanceTeal)
                if (isSaved) {
                    StatusPill(label = "${routine.completedSessions} done", color = EmeraldSuccess)
                }
            }

            if (routine.coachTip.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = routine.coachTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            routine.exercises.forEachIndexed { idx, ex ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = onToggleExercise != null) {
                            onToggleExercise?.invoke(idx)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onToggleExercise != null) {
                            Checkbox(
                                checked = ex.completed,
                                onCheckedChange = { onToggleExercise(idx) }
                            )
                        } else {
                            Icon(
                                imageVector = if (ex.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${ex.sets} sets × ${ex.reps} • Rest ${ex.restSeconds}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            if (ex.cue.isNotBlank()) {
                                Text(
                                    text = ex.cue,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onStartRestTimer(ex.restSeconds.toInt()) }) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Start rest timer",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (!isSaved && onSave != null) {
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_ai_routine_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Routine to Library")
                }
            } else if (isSaved && onCompleteSession != null) {
                Button(
                    onClick = onCompleteSession,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Complete & Log Workout Session")
                }
            }
        }
    }
}
