package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.data.LocalGuestRepository
import com.example.data.VitalyAiRepository
import com.example.data.VitalyRepository
import com.example.firebase.configureAppCheck
import com.example.model.UiState
import com.example.ui.components.GuestImportDialog
import com.example.ui.components.GuestLoginPromptDialog
import com.example.ui.components.VitalyAnimatedBackground
import com.example.ui.components.VitalyBottomNavBar
import com.example.ui.components.VitalyNavTab
import com.example.ui.screens.ActivityStudioScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DietPlannerScreen
import com.example.ui.screens.HomeBmiScreen
import com.example.ui.screens.NutritionGuideScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.VitalyTheme
import com.example.viewmodel.AuthSession
import com.example.viewmodel.LoginPromptReason
import com.example.viewmodel.VitalyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_DIET_PLANNER = "diet_planner"
private const val ROUTE_NUTRITION_GUIDE = "nutrition_guide"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            VitalyTheme {
                VitalyAnimatedBackground {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = remember { Firebase.auth }
    var currentUser by remember(auth) { mutableStateOf(auth.currentUser) }
    val authUserFlow = remember(auth) { auth.authStateFlow() }
    val collectedUser by authUserFlow.collectAsStateWithLifecycle(initialValue = currentUser)
    var hasEnteredAsGuest by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(collectedUser) {
        currentUser = collectedUser
    }

    val initialSession = remember {
        currentUser?.let {
            AuthSession(
                uid = it.uid,
                displayName = it.displayName ?: "Friend",
                email = it.email
            )
        }
    }

    val viewModel: VitalyViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VitalyViewModel(
                    repository = VitalyRepository(db),
                    aiRepository = VitalyAiRepository(),
                    localGuestRepository = LocalGuestRepository(app),
                    initialSession = initialSession
                )
            }
        }
    )

    LaunchedEffect(currentUser) {
        val u = currentUser
        viewModel.onSessionUpdated(
            u?.let {
                AuthSession(
                    uid = it.uid,
                    displayName = it.displayName ?: "Friend",
                    email = it.email
                )
            }
        )
    }

    if (currentUser == null && !hasEnteredAsGuest) {
        AuthScreen(
            onContinueAsGuest = { hasEnteredAsGuest = true },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        VitalyMainShell(
            viewModel = viewModel,
            onAuthUserRefreshed = {
                currentUser = Firebase.auth.currentUser
            }
        )
    }
}

@Composable
private fun VitalyMainShell(
    viewModel: VitalyViewModel,
    onAuthUserRefreshed: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val isAuthenticated by viewModel.isAuthenticated.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val weightLogsState by viewModel.weightLogsState.collectAsStateWithLifecycle()
    val dailyWellnessState by viewModel.dailyWellnessState.collectAsStateWithLifecycle()
    val mealPlansState by viewModel.mealPlansState.collectAsStateWithLifecycle()
    val coachMessagesState by viewModel.coachMessagesState.collectAsStateWithLifecycle()
    val coachStreamingState by viewModel.coachStreamingState.collectAsStateWithLifecycle()
    val dietDraftState by viewModel.dietDraftState.collectAsStateWithLifecycle()
    val replacingMealKey by viewModel.replacingMealKey.collectAsStateWithLifecycle()
    val workoutRecState by viewModel.workoutRecState.collectAsStateWithLifecycle()
    val weeklyInsightState by viewModel.weeklyInsightState.collectAsStateWithLifecycle()
    val bmiResult by viewModel.bmiResult.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val loginPromptReason by viewModel.loginPromptReason.collectAsStateWithLifecycle()
    val pendingGuestImport by viewModel.pendingGuestImport.collectAsStateWithLifecycle()
    val isImportingGuestData by viewModel.isImportingGuestData.collectAsStateWithLifecycle()
    val guestImportSummary by viewModel.guestImportSummary.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val snackbarHostState = remember { SnackbarHostState() }

    fun triggerGoogleSignIn() {
        authErrorMessage = null
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                authErrorMessage = null
                onAuthUserRefreshed()
            },
            onAuthError = { msg ->
                isSigningIn = false
                authErrorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    fun navigateToTab(tab: VitalyNavTab) {
        navController.navigate(tab.route) {
            popUpTo(VitalyNavTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        val useRail = maxWidth >= 760.dp
        val isFullScreenSubRoute =
            currentRoute == ROUTE_DIET_PLANNER || currentRoute == ROUTE_NUTRITION_GUIDE
        val showBottomNav = !useRail && !isFullScreenSubRoute

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && !isFullScreenSubRoute) {
                NavigationRail(
                    containerColor = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    VitalyNavTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = if (selected) InkPrimary else InkSecondary
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = VitalyNavTab.HOME.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(VitalyNavTab.HOME.route) {
                        HomeBmiScreen(
                            profile = profile,
                            bmiResult = bmiResult,
                            isAuthenticated = isAuthenticated,
                            onCalculateBmi = { w, h, a -> viewModel.calculateBmi(w, h, a) },
                            onSaveBmiReading = { w, h, a, g, u, note ->
                                viewModel.saveBmiReading(w, h, a, g, u, note)
                            },
                            onUnitChanged = { viewModel.updateGuestUnitSystem(it) },
                            onOpenProfile = { navigateToTab(VitalyNavTab.PROFILE) },
                            onOpenNutritionGuide = { navController.navigate(ROUTE_NUTRITION_GUIDE) },
                            onOpenDietPlanner = { navController.navigate(ROUTE_DIET_PLANNER) },
                            onOpenActivityStudio = { navigateToTab(VitalyNavTab.ACTIVITY) }
                        )
                    }
                    composable(VitalyNavTab.PROGRESS.route) {
                        ProgressScreen(
                            profile = profile,
                            weightLogsState = weightLogsState,
                            weeklyInsightState = weeklyInsightState,
                            isAuthenticated = isAuthenticated,
                            onLogWeight = { w, h, a, g, u, note ->
                                viewModel.saveBmiReading(w, h, a, g, u, note)
                            },
                            onDeleteLog = { viewModel.deleteWeightLog(it) },
                            onRequestWeeklyInsight = { viewModel.requestWeeklyAiInsight() },
                            onPromptCloudSyncLogin = {
                                viewModel.requestLoginPrompt(LoginPromptReason.WEEKLY_INSIGHTS)
                            }
                        )
                    }
                    composable(VitalyNavTab.COACH.route) {
                        AiCoachScreen(
                            isAuthenticated = isAuthenticated,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            messagesState = coachMessagesState,
                            streamingState = coachStreamingState,
                            onSendMessage = { viewModel.sendCoachMessage(it) },
                            onClearHistory = { viewModel.clearCoachHistory() },
                            onOpenDietPlanner = { navController.navigate(ROUTE_DIET_PLANNER) },
                            onLoginClick = { triggerGoogleSignIn() },
                            onCreateAccountClick = { triggerGoogleSignIn() },
                            onContinueAsGuestClick = {
                                authErrorMessage = null
                                navigateToTab(VitalyNavTab.HOME)
                            }
                        )
                    }
                    composable(VitalyNavTab.ACTIVITY.route) {
                        ActivityStudioScreen(
                            profile = profile,
                            dailyWellnessState = dailyWellnessState,
                            workoutRecState = workoutRecState,
                            onSelectAvatar = { viewModel.setTrainerAvatar(it) },
                            onRequestAiWorkout = { viewModel.requestAiWorkoutRecommendation() },
                            onUpdateWellness = { w, m, toggleW, habit ->
                                viewModel.updateDailyWellness(w, m, toggleW, habit)
                            }
                        )
                    }
                    composable(VitalyNavTab.PROFILE.route) {
                        ProfileScreen(
                            isAuthenticated = isAuthenticated,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            profile = profile,
                            guestImportSummary = guestImportSummary,
                            isImportingGuestData = isImportingGuestData,
                            onSaveProfile = { name, age, gender, h, w, gw, unit, act, goal, av, diet, alg ->
                                viewModel.updateProfile(
                                    name, age, gender, h, w, gw, unit, act, goal, av, diet, alg
                                )
                            },
                            onRequestImportGuestData = { viewModel.offerGuestDataImportIfAvailable() },
                            onLoginClick = { triggerGoogleSignIn() },
                            onCreateAccountClick = { triggerGoogleSignIn() },
                            onOpenNutritionGuide = { navController.navigate(ROUTE_NUTRITION_GUIDE) }
                        )
                    }
                    composable(ROUTE_DIET_PLANNER) {
                        DietPlannerScreen(
                            isAuthenticated = isAuthenticated,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            profile = profile,
                            draftState = dietDraftState,
                            savedPlansState = mealPlansState,
                            replacingMealKey = replacingMealKey,
                            onGeneratePlan = { viewModel.generateMealPlan(it) },
                            onSaveDraftPlan = { viewModel.saveDraftMealPlan() },
                            onReplaceDraftMeal = { dIdx, mIdx, alg ->
                                viewModel.replaceDraftMeal(dIdx, mIdx, alg)
                            },
                            onReplaceSavedMeal = { plan, dIdx, mIdx, alg ->
                                viewModel.replaceSavedMeal(plan, dIdx, mIdx, alg)
                            },
                            onToggleDraftGrocery = { viewModel.toggleDraftGrocery(it) },
                            onToggleSavedGrocery = { plan, idx ->
                                viewModel.toggleSavedPlanGrocery(plan, idx)
                            },
                            onDeleteSavedPlan = { viewModel.deleteSavedMealPlan(it) },
                            onLoginClick = { triggerGoogleSignIn() },
                            onCreateAccountClick = { triggerGoogleSignIn() },
                            onContinueAsGuestClick = {
                                authErrorMessage = null
                                navController.popBackStack()
                            },
                            onOpenNutritionGuide = { navController.navigate(ROUTE_NUTRITION_GUIDE) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ROUTE_NUTRITION_GUIDE) {
                        NutritionGuideScreen(
                            onOpenDietPlanner = { navController.navigate(ROUTE_DIET_PLANNER) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                if (showBottomNav) {
                    VitalyBottomNavBar(
                        currentRoute = currentRoute,
                        onSelectTab = { navigateToTab(it) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (showBottomNav) 86.dp else 16.dp)
                )
            }
        }
    }

    val promptReason = loginPromptReason
    if (promptReason != null && !isAuthenticated) {
        GuestLoginPromptDialog(
            reason = promptReason,
            isSigningIn = isSigningIn,
            errorMessage = authErrorMessage,
            onLoginClick = { triggerGoogleSignIn() },
            onCreateAccountClick = { triggerGoogleSignIn() },
            onContinueAsGuestClick = {
                authErrorMessage = null
                viewModel.dismissLoginPrompt()
            }
        )
    }

    val importSummary = pendingGuestImport
    if (importSummary != null && isAuthenticated) {
        GuestImportDialog(
            summary = importSummary,
            isImporting = isImportingGuestData,
            onConfirmImport = { viewModel.confirmImportGuestData() },
            onKeepLocalOnly = { viewModel.declineImportGuestData() }
        )
    }
}
