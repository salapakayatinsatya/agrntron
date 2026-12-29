package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AudioGuidanceManager
import com.example.core.configureAppCheck
import com.example.core.signOut
import com.example.data.YatraAiRepository
import com.example.data.YatraRepository
import com.example.ui.YatraViewModel
import com.example.ui.components.AppGuideDialog
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.ProfileAudioSettingsDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.NearbyScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.VoiceGuideScreen
import com.example.ui.screens.WebPageScreen
import com.example.ui.theme.YatraVaniTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DISCOVER("Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    VOICE("Mitra", Icons.Filled.GraphicEq, Icons.Filled.GraphicEq, "nav_voice"),
    PLANNER("Planner", Icons.Filled.Map, Icons.Outlined.Map, "nav_planner"),
    NEARBY("Nearby", Icons.Filled.NearMe, Icons.Outlined.NearMe, "nav_nearby"),
    BUDGET("Budget", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budget")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            YatraVaniTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            YatraVaniShell(
                userId = user.uid,
                userName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YatraVaniShell(
    userId: String,
    userName: String,
    userEmail: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: YatraViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                YatraViewModel(
                    repository = YatraRepository(appContext),
                    aiRepository = YatraAiRepository(),
                    audioManager = AudioGuidanceManager(appContext)
                )
            }
        }
    )

    val tripsState by viewModel.tripsState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val guidesState by viewModel.guidesState.collectAsStateWithLifecycle()
    val voiceMessages by viewModel.voiceMessages.collectAsStateWithLifecycle()
    val voiceMode by viewModel.voiceMode.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val audioStatus by viewModel.audioStatus.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val planActionState by viewModel.planActionState.collectAsStateWithLifecycle()
    val selectedTripId by viewModel.selectedTripId.collectAsStateWithLifecycle()
    val budgetAdvice by viewModel.budgetAdvice.collectAsStateWithLifecycle()
    val budgetAdviceState by viewModel.budgetAdviceState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var showCreateTripSheet by remember { mutableStateOf(false) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showWebPage by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    // Sub-tab BackHandler returns to Discover when not inside a Trip detail
    BackHandler(enabled = activeTab != AppTab.DISCOVER && selectedTripId == null) {
        activeTab = AppTab.DISCOVER
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (tab != AppTab.PLANNER) viewModel.selectTrip(null)
                                activeTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = when (activeTab) {
                                    AppTab.DISCOVER -> "Explore India"
                                    AppTab.VOICE -> "Mitra Voice Guide"
                                    AppTab.PLANNER -> "Planner"
                                    AppTab.NEARBY -> "Nearby Essentials"
                                    AppTab.BUDGET -> "Budget"
                                },
                                style = MaterialTheme.typography.headlineMedium
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { showGuideDialog = true },
                                modifier = Modifier.testTag("app_guide_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentDescription = "How to use and key features",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier.testTag("profile_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Profile and audio settings",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                floatingActionButton = {
                    when {
                        activeTab == AppTab.PLANNER && selectedTripId == null -> {
                            ExtendedFloatingActionButton(
                                onClick = { showCreateTripSheet = true },
                                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                text = { Text("New AI Plan") },
                                modifier = Modifier.testTag("fab_new_trip")
                            )
                        }

                        activeTab == AppTab.BUDGET -> {
                            ExtendedFloatingActionButton(
                                onClick = { showAddExpenseSheet = true },
                                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                text = { Text("Add Expense") },
                                modifier = Modifier.testTag("fab_add_expense")
                            )
                        }
                    }
                },
                bottomBar = {
                    Column(
                        modifier = if (useRail) {
                            Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        } else {
                            Modifier
                        }
                    ) {
                        if (activeTab != AppTab.VOICE) {
                            AudioMiniPlayerBar(
                                audioStatus = audioStatus,
                                onStop = { viewModel.audioManager.stopSpeaking() },
                                onOpenVoice = { activeTab = AppTab.VOICE }
                            )
                        }
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (tab != AppTab.PLANNER) viewModel.selectTrip(null)
                                            activeTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeTab) {
                        AppTab.DISCOVER -> DiscoverScreen(
                            userName = userName,
                            tripsState = tripsState,
                            expensesState = expensesState,
                            guidesState = guidesState,
                            onOpenVoiceGuide = { mode, starterPrompt ->
                                viewModel.setVoiceMode(mode)
                                activeTab = AppTab.VOICE
                                if (!starterPrompt.isNullOrBlank()) {
                                    viewModel.sendVoicePrompt(starterPrompt)
                                }
                            },
                            onQuickPlan = { preset ->
                                activeTab = AppTab.PLANNER
                                viewModel.generateAndSaveTrip(
                                    region = preset.region,
                                    days = preset.days,
                                    budgetInr = preset.budgetInr,
                                    focus = preset.focus,
                                    travelStyle = "Student Group"
                                )
                            },
                            onOpenTrip = { tripId ->
                                viewModel.selectTrip(tripId)
                                activeTab = AppTab.PLANNER
                            },
                            onOpenPlanner = { activeTab = AppTab.PLANNER },
                            onOpenBudget = { activeTab = AppTab.BUDGET },
                            onSpeakGuide = { guide ->
                                viewModel.audioManager.speakNow(guide.script, title = guide.title)
                            },
                            onDeleteGuide = { guideId -> viewModel.deleteGuide(guideId) },
                            onOpenWebPage = { showWebPage = true }
                        )

                        AppTab.VOICE -> VoiceGuideScreen(
                            messages = voiceMessages,
                            voiceMode = voiceMode,
                            selectedLanguage = selectedLanguage,
                            isAiThinking = isAiThinking,
                            audioStatus = audioStatus,
                            voiceError = voiceError,
                            onModeChange = { viewModel.setVoiceMode(it) },
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onStartListening = { viewModel.startVoiceListening() },
                            onStopListening = { viewModel.stopVoiceListening() },
                            onSendPrompt = { viewModel.sendVoicePrompt(it) },
                            onSpeakText = { text, title ->
                                viewModel.audioManager.speakNow(text, title = title)
                            },
                            onStopSpeaking = { viewModel.audioManager.stopSpeaking() },
                            onToggleAutoSpeak = { viewModel.audioManager.setAutoSpeak(it) },
                            onSaveTip = { msg -> viewModel.saveGuideTip(msg) },
                            onClearError = { viewModel.clearVoiceError() }
                        )

                        AppTab.PLANNER -> PlannerScreen(
                            tripsState = tripsState,
                            selectedTripId = selectedTripId,
                            planActionState = planActionState,
                            showCreateSheet = showCreateTripSheet,
                            onShowCreateSheetChange = { showCreateTripSheet = it },
                            onSelectTrip = { viewModel.selectTrip(it) },
                            onGenerateTrip = { region, days, budget, focus, style ->
                                viewModel.generateAndSaveTrip(
                                    region = region,
                                    days = days,
                                    budgetInr = budget,
                                    focus = focus,
                                    travelStyle = style
                                )
                            },
                            onClearError = { viewModel.clearPlanActionError() },
                            onToggleStop = { trip, idx -> viewModel.toggleStopCompleted(trip, idx) },
                            onSpeakStop = { stop ->
                                val script = stop.guidanceScript.ifBlank {
                                    "${stop.title} in ${stop.location}. Estimated cost ${stop.estimatedCostInr} rupees."
                                }
                                viewModel.audioManager.speakNow(script, title = stop.title)
                            },
                            onSpeakTripOverview = { trip ->
                                viewModel.audioManager.speakNow(
                                    text = "${trip.title} in ${trip.region}. ${trip.summary} Estimated cost is ${trip.estimatedCostInr} rupees.",
                                    title = trip.title
                                )
                            },
                            onDeleteTrip = { tripId -> viewModel.deleteTrip(tripId) }
                        )

                        AppTab.NEARBY -> NearbyScreen()

                        AppTab.BUDGET -> BudgetScreen(
                            tripsState = tripsState,
                            expensesState = expensesState,
                            budgetAdvice = budgetAdvice,
                            budgetAdviceState = budgetAdviceState,
                            showAddSheet = showAddExpenseSheet,
                            onShowAddSheetChange = { showAddExpenseSheet = it },
                            onAddExpense = { tripId, title, cat, amount, note ->
                                viewModel.addExpense(tripId, title, cat, amount, note)
                            },
                            onDeleteExpense = { expenseId -> viewModel.deleteExpense(expenseId) },
                            onAskBudgetCoach = { budget, list ->
                                viewModel.generateBudgetAdvice(budget, list)
                            },
                            onSpeakAdvice = { advice ->
                                viewModel.audioManager.speakNow(advice, title = "Budget Coach")
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        ProfileAudioSettingsDialog(
            displayName = userName,
            email = userEmail,
            audioStatus = audioStatus,
            onToggleAutoSpeak = { viewModel.audioManager.setAutoSpeak(it) },
            onSpeechRateChange = { viewModel.audioManager.setSpeechRate(it) },
            onTestAudio = {
                viewModel.audioManager.speakNow(
                    "Namaste from Mitra! Ready to guide your next India adventure across tourism, youth sports, and culture.",
                    title = "Voice Check"
                )
            },
            onSignOut = {
                showSettingsDialog = false
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onBeforeSignOut = { viewModel.audioManager.stopSpeaking() },
                    onSignOutComplete = onSignedOut
                )
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showGuideDialog) {
        AppGuideDialog(onDismiss = { showGuideDialog = false })
    }

    if (showWebPage) {
        WebPageScreen(onBack = { showWebPage = false })
    }
}
