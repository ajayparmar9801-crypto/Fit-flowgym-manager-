package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.NotificationHelper
import com.example.core.configureAppCheck
import com.example.data.model.GymMember
import com.example.data.model.UiState
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.GymOperationsRepository
import com.example.data.repository.GymRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.CustomerSheetsAiScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinancesScreen
import com.example.ui.screens.GymAccountSheet
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.WebLaunchScreen
import com.example.ui.theme.IronPulseTheme
import com.example.ui.viewmodel.IronPulseViewModel
import com.example.ui.viewmodel.UiEvent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_COACH = "ai_coach"
const val ROUTE_NUTRITION = "nutrition"
const val ROUTE_MEMBERS = "members"
const val ROUTE_FINANCES = "finances"
const val ROUTE_WEB_LAUNCH = "web_launch"
const val ROUTE_CUSTOMER_SHEETS_AI = "customer_sheets_ai"

private const val SHEETS_SCOPE = "https://www.googleapis.com/auth/spreadsheets"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(ROUTE_DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavDestinationItem(ROUTE_COACH, R.string.nav_coach, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach"),
    NavDestinationItem(ROUTE_NUTRITION, R.string.nav_nutrition, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, "nav_nutrition"),
    NavDestinationItem(ROUTE_MEMBERS, R.string.nav_members, Icons.Filled.People, Icons.Outlined.People, "nav_members"),
    NavDestinationItem(ROUTE_FINANCES, R.string.nav_finances, Icons.Filled.Payments, Icons.Outlined.Payments, "nav_finances")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before Compose UI or ViewModels
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)

        enableEdgeToEdge()
        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }
            IronPulseTheme(darkTheme = isDarkTheme) {
                AppContent(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = it }
                )
            }
        }
    }
}

@Composable
fun AppContent(
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = auth.currentUser },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            MainWorkspace(
                currentUserId = uid,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspace(
    currentUserId: String,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: IronPulseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                IronPulseViewModel(
                    gymRepository = GymRepository(db),
                    gymOperationsRepository = GymOperationsRepository(db),
                    aiCoachRepository = AiCoachRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val gymAccountState by viewModel.gymAccountState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val routinesState by viewModel.workoutRoutinesState.collectAsStateWithLifecycle()
    val nutritionPlansState by viewModel.nutritionPlansState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val trainersState by viewModel.trainersState.collectAsStateWithLifecycle()

    val workoutGenState by viewModel.workoutGenState.collectAsStateWithLifecycle()
    val liveBriefingState by viewModel.liveBriefingState.collectAsStateWithLifecycle()
    val nutritionGenState by viewModel.nutritionGenState.collectAsStateWithLifecycle()
    val mealScanState by viewModel.mealScanState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val isSyncingSheets by viewModel.isSyncingSheets.collectAsStateWithLifecycle()
    val isSyncingSupabase by viewModel.isSyncingSupabase.collectAsStateWithLifecycle()
    val portfolioAiState by viewModel.portfolioAiState.collectAsStateWithLifecycle()
    val sheetsCopilotMessages by viewModel.sheetsCopilotMessages.collectAsStateWithLifecycle()
    val isSheetsCopilotStreaming by viewModel.isSheetsCopilotStreaming.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var pendingCheckoutMember by remember { mutableStateOf<GymMember?>(null) }
    var pendingSheetsPullTarget by remember { mutableStateOf<String?>(null) }

    val unreadAlerts = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val account = (gymAccountState as? UiState.Success)?.data
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    fun executeSheetsWithToken(token: String) {
        val pullTarget = pendingSheetsPullTarget
        pendingSheetsPullTarget = null
        if (pullTarget != null) {
            viewModel.importCustomersFromGoogleSheet(token, pullTarget)
        } else {
            viewModel.syncToGoogleSheets(token)
        }
    }

    val sheetsConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    executeSheetsWithToken(token)
                } else {
                    pendingSheetsPullTarget = null
                    scope.launch { snackbarHostState.showSnackbar("Google Sheets authorization returned no access token.") }
                }
            } catch (e: Exception) {
                pendingSheetsPullTarget = null
                scope.launch { snackbarHostState.showSnackbar(e.localizedMessage ?: "Google Sheets authorization failed.") }
            }
        } else {
            pendingSheetsPullTarget = null
        }
    }

    fun requestGoogleSheetsAuth(pullTargetSheetOrUrl: String? = null) {
        pendingSheetsPullTarget = pullTargetSheetOrUrl
        val activity = context as? Activity
        if (activity == null) {
            pendingSheetsPullTarget = null
            scope.launch { snackbarHostState.showSnackbar("Unable to launch Google Sheets authorization.") }
            return
        }
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SHEETS_SCOPE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    val pendingIntent = authResult.pendingIntent
                    if (pendingIntent != null) {
                        sheetsConsentLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    }
                } else {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        executeSheetsWithToken(token)
                    } else {
                        pendingSheetsPullTarget = null
                        scope.launch { snackbarHostState.showSnackbar("Sign in with Google to authorize Google Sheets.") }
                    }
                }
            }
            .addOnFailureListener { err ->
                pendingSheetsPullTarget = null
                scope.launch { snackbarHostState.showSnackbar(err.localizedMessage ?: "Google Sheets auth unavailable on this device.") }
            }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Banner -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.OpenEmail -> {
                    val launched = NotificationHelper.launchEmailComposer(
                        context = context,
                        recipientEmail = event.recipient,
                        subject = event.subject,
                        body = event.body
                    )
                    if (!launched) {
                        snackbarHostState.showSnackbar("Automated email logged for ${event.recipient}")
                    }
                }
                is UiEvent.OpenUrl -> {
                    NotificationHelper.openUrl(context, event.url)
                }
            }
        }
    }

    fun navigateSingleTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = account?.gymName ?: stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "AI Coach & Gym Manager",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { navigateSingleTop(ROUTE_CUSTOMER_SHEETS_AI) },
                            modifier = Modifier.testTag("top_sheets_ai_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = stringResource(R.string.cd_customer_sheets_ai)
                            )
                        }
                        IconButton(
                            onClick = { navigateSingleTop(ROUTE_WEB_LAUNCH) },
                            modifier = Modifier.testTag("top_web_launch_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = stringResource(R.string.cd_web_launch)
                            )
                        }
                        IconButton(
                            onClick = { navigateSingleTop(ROUTE_FINANCES) },
                            modifier = Modifier.testTag("top_alerts_btn")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadAlerts > 0) {
                                        Badge { Text("$unreadAlerts") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("top_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Gym account settings"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateSingleTop(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateSingleTop(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                gymAccountState = gymAccountState,
                                membersState = membersState,
                                transactionsState = transactionsState,
                                routinesState = routinesState,
                                nutritionState = nutritionPlansState,
                                notificationsState = notificationsState,
                                isBusy = isBusy,
                                isSyncingSheets = isSyncingSheets,
                                isSyncingSupabase = isSyncingSupabase,
                                isSupabaseConfigured = viewModel.isSupabaseConfigured,
                                onNavigateToCoach = { navigateSingleTop(ROUTE_COACH) },
                                onNavigateToNutrition = { navigateSingleTop(ROUTE_NUTRITION) },
                                onNavigateToMembers = { navigateSingleTop(ROUTE_MEMBERS) },
                                onNavigateToFinances = { navigateSingleTop(ROUTE_FINANCES) },
                                onNavigateToWebLaunch = { navigateSingleTop(ROUTE_WEB_LAUNCH) },
                                onNavigateToCustomerSheetsAi = { navigateSingleTop(ROUTE_CUSTOMER_SHEETS_AI) },
                                onRunBillingReminders = {
                                    viewModel.runAutomatedBillingReminders(context, members, transactions)
                                },
                                onDispatchExpiryEmails = {
                                    val expiring = members.filter { it.isExpiringWithinDays(7L) }
                                    viewModel.dispatchAutomatedExpiryEmails(context, expiring)
                                },
                                onSyncGoogleSheets = { requestGoogleSheetsAuth(null) },
                                onOpenGoogleSheet = { url -> NotificationHelper.openUrl(context, url) },
                                onSyncSupabase = { viewModel.syncToSupabase() },
                                onLoadSampleRoster = { viewModel.loadSampleGymRoster() },
                                onMarkNotificationRead = { viewModel.markNotificationRead(it) }
                            )
                        }
                        composable(ROUTE_COACH) {
                            AiCoachScreen(
                                membersState = membersState,
                                routinesState = routinesState,
                                workoutGenState = workoutGenState,
                                liveBriefingState = liveBriefingState,
                                chatMessages = chatMessages,
                                isChatStreaming = isChatStreaming,
                                onGenerateWorkout = { goal, diff, eq, muscles, dur, notes, member ->
                                    viewModel.generateAiWorkoutAndBriefing(
                                        goal, diff, eq, muscles, dur, notes, member
                                    )
                                },
                                onSaveRoutine = { viewModel.saveGeneratedRoutine(it) },
                                onToggleExercise = { r, idx -> viewModel.toggleRoutineExercise(r, idx) },
                                onCompleteSession = { r, m -> viewModel.completeWorkoutSession(r, m) },
                                onDeleteRoutine = { viewModel.deleteWorkoutRoutine(it) },
                                onSendChatMessage = { viewModel.sendCoachChatMessage(it) }
                            )
                        }
                        composable(ROUTE_NUTRITION) {
                            NutritionScreen(
                                membersState = membersState,
                                nutritionPlansState = nutritionPlansState,
                                progressState = progressState,
                                nutritionGenState = nutritionGenState,
                                mealScanState = mealScanState,
                                onGenerateNutritionPlan = { goal, pref, wt, act, member ->
                                    viewModel.generateAndSaveNutritionPlan(goal, pref, wt, act, member)
                                },
                                onUpdateHydration = { plan, delta -> viewModel.updateHydration(plan, delta) },
                                onUpdateAdherence = { plan, adh -> viewModel.updateNutritionAdherence(plan, adh) },
                                onDeletePlan = { viewModel.deleteNutritionPlan(it) },
                                onLogBodyProgress = { viewModel.logBodyProgress(it) },
                                onDeleteBodyProgress = { viewModel.deleteBodyProgress(it) },
                                onScanMealPhoto = { bmp, goal -> viewModel.scanMealPhoto(bmp, goal) },
                                onLogScannedMealToPlan = { plan, insight ->
                                    viewModel.addScannedMealToActivePlan(plan, insight)
                                }
                            )
                        }
                        composable(ROUTE_MEMBERS) {
                            MembersScreen(
                                gymAccountState = gymAccountState,
                                membersState = membersState,
                                attendanceState = attendanceState,
                                trainersState = trainersState,
                                isBusy = isBusy,
                                onSaveMember = { viewModel.saveMember(it) },
                                onUpdateStatus = { m, st, note -> viewModel.updateMemberStatus(m, st, note) },
                                onLogProgress = { viewModel.logMemberProgress(it) },
                                onDeleteMember = { viewModel.deleteMember(it) },
                                onCollectPayment = { member ->
                                    pendingCheckoutMember = member
                                    navigateSingleTop(ROUTE_FINANCES)
                                },
                                onSendFollowUpEmail = { member ->
                                    viewModel.dispatchAutomatedExpiryEmails(context, listOf(member), openSingleEmailComposer = true)
                                },
                                onSendWhatsAppReminder = { member ->
                                    val launched = NotificationHelper.launchWhatsAppUpiReminder(
                                        context = context,
                                        member = member,
                                        upiId = account?.upiId.orEmpty(),
                                        gymName = account?.gymName ?: "IronPulse Studio",
                                        currencySymbol = account?.currencySymbol ?: "$"
                                    )
                                    if (!launched) {
                                        scope.launch { snackbarHostState.showSnackbar("No WhatsApp or sharing app found.") }
                                    }
                                },
                                onToggleCheckInOut = { m, method -> viewModel.toggleMemberCheckInOut(m, method) },
                                onCheckInByQrToken = { token -> viewModel.checkInByQrToken(token) },
                                onSaveTrainer = { viewModel.saveTrainer(it) },
                                onDeleteTrainer = { viewModel.deleteTrainer(it) },
                                onAssignTrainerToMember = { m, tr -> viewModel.assignTrainerToMember(m, tr) },
                                onLoadSampleRoster = { viewModel.loadSampleGymRoster() }
                            )
                        }
                        composable(ROUTE_FINANCES) {
                            FinancesScreen(
                                gymAccountState = gymAccountState,
                                membersState = membersState,
                                transactionsState = transactionsState,
                                notificationsState = notificationsState,
                                isBusy = isBusy,
                                initialCheckoutMember = pendingCheckoutMember,
                                onClearInitialCheckout = { pendingCheckoutMember = null },
                                onProcessPayment = { member, cents, method, pendingId ->
                                    viewModel.processPayment(context, member, cents, method, pendingId)
                                },
                                onCreatePendingInvoice = { member, cents, desc ->
                                    viewModel.createPendingInvoice(member, cents, desc)
                                },
                                onSendBillingReminder = { member, tx ->
                                    viewModel.sendBillingReminder(context, member, tx)
                                },
                                onSendWhatsAppReminder = { member, amountCents ->
                                    val launched = NotificationHelper.launchWhatsAppUpiReminder(
                                        context = context,
                                        member = member,
                                        upiId = account?.upiId.orEmpty(),
                                        gymName = account?.gymName ?: "IronPulse Studio",
                                        currencySymbol = account?.currencySymbol ?: "$",
                                        dueAmountCents = amountCents
                                    )
                                    if (!launched) {
                                        scope.launch { snackbarHostState.showSnackbar("No WhatsApp or sharing app found.") }
                                    }
                                },
                                onRunAllBillingReminders = {
                                    viewModel.runAutomatedBillingReminders(context, members, transactions)
                                },
                                onDispatchExpiryEmails = { list, openComposer ->
                                    viewModel.dispatchAutomatedExpiryEmails(context, list, openComposer)
                                },
                                onMarkNotificationRead = { viewModel.markNotificationRead(it) }
                            )
                        }
                        composable(ROUTE_WEB_LAUNCH) {
                            WebLaunchScreen(
                                account = account,
                                onBack = { navController.popBackStack() },
                                onShowMessage = { message ->
                                    scope.launch { snackbarHostState.showSnackbar(message) }
                                }
                            )
                        }
                        composable(ROUTE_CUSTOMER_SHEETS_AI) {
                            CustomerSheetsAiScreen(
                                account = account,
                                members = members,
                                portfolioAiState = portfolioAiState,
                                copilotMessages = sheetsCopilotMessages,
                                isCopilotStreaming = isSheetsCopilotStreaming,
                                isSyncingSheets = isSyncingSheets,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onRunPortfolioAiAudit = { viewModel.analyzeCustomerPortfolioWithAi() },
                                onSendCopilotMessage = { q -> viewModel.sendCustomerCopilotMessage(q) },
                                onConnectGoogleSheet = { urlOrId -> viewModel.connectExistingGoogleSheet(urlOrId) },
                                onPushToGoogleSheets = { requestGoogleSheetsAuth(null) },
                                onPullFromGoogleSheet = { urlOrId ->
                                    requestGoogleSheetsAuth(urlOrId.ifBlank { account?.googleSheetId.orEmpty() })
                                },
                                onOpenGoogleSheet = { url -> NotificationHelper.openUrl(context, url) },
                                onImportCsvCustomers = { csv -> viewModel.importCustomersFromCsv(csv) },
                                onSendWhatsAppCustom = { phone, _, msg ->
                                    val ok = NotificationHelper.launchWhatsAppCustomMessage(context, phone, msg)
                                    if (!ok) {
                                        scope.launch { snackbarHostState.showSnackbar("No WhatsApp or sharing app found.") }
                                    }
                                },
                                onShowMessage = { message ->
                                    scope.launch { snackbarHostState.showSnackbar(message) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        GymAccountSheet(
            account = account,
            isDarkTheme = isDarkTheme,
            isSupabaseConfigured = viewModel.isSupabaseConfigured,
            supabaseSchemaSql = viewModel.supabaseSchemaSql,
            onToggleTheme = onToggleTheme,
            onDismiss = { showSettingsSheet = false },
            onSaveSettings = { gName, oName, oEmail, curr, target, cap, upi, autoBill, autoExp, ownerAlerts ->
                viewModel.updateGymSettings(
                    gName, oName, oEmail, curr, target, cap, upi, autoBill, autoExp, ownerAlerts
                )
            },
            onSyncGoogleSheets = { requestGoogleSheetsAuth(null) },
            onSyncSupabase = { viewModel.syncToSupabase() },
            onTestSupabase = { viewModel.testSupabaseConnection() },
            onCopiedSchemaToast = {
                scope.launch { snackbarHostState.showSnackbar("Supabase PostgreSQL schema copied to clipboard") }
            },
            onSignOut = onSignOut
        )
    }
}
