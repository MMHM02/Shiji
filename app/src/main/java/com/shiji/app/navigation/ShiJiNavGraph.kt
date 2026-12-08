package com.shiji.app.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shiji.core.common.i18n.AppLocale
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shiji.app.ui.MainViewModel
import com.shiji.app.ui.about.PrivacyPolicyScreen
import com.shiji.app.ui.about.AboutScreen
import com.shiji.app.ui.softops.SoftwareViewModel
import com.shiji.app.ui.softops.SoftwareScreen
import com.shiji.app.ui.aisettings.AiSettingsScreen
import com.shiji.app.ui.camera.CameraScreen
import com.shiji.app.ui.chat.AiChatScreen
import com.shiji.app.ui.data.DataScreen
import com.shiji.app.ui.diet.DietLogScreen
import com.shiji.app.ui.export.DataExportScreen
import com.shiji.app.ui.foodlibrary.FoodLibraryScreen
import com.shiji.app.ui.goal.GoalSettingScreen
import com.shiji.app.ui.home.HomeScreen
import com.shiji.app.ui.home.HomeCard
import com.shiji.app.ui.manual.ManualEntryScreen
import com.shiji.app.ui.onboarding.OnboardingScreen
import com.shiji.app.ui.profile.AccountViewModel
import com.shiji.app.ui.profile.AccountScreen
import com.shiji.app.ui.profile.ContactScreen
import com.shiji.app.ui.profile.AccountSection
import com.shiji.app.ui.profile.AnnualCard
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import com.shiji.app.ui.profile.ProfileScreen
import com.shiji.app.ui.theme.ThemeSelectionScreen
import com.shiji.app.ui.theme.ShiJiTheme
import com.shiji.app.ui.theme.MetricColor
import com.shiji.app.ui.theme.Fat
import com.shiji.app.ui.theme.Carbs
import com.shiji.app.ui.theme.Protein
import com.shiji.app.ui.home.ExerciseOrange
import com.shiji.app.ui.textrecord.TextRecordScreen
import com.shiji.app.ui.water.WaterScreen
import com.shiji.app.ui.weight.WeightScreen
import com.shiji.core.data.entity.UserGoalEntity
import java.time.LocalDate

data class BottomNavTab(val route: String, val label: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector)
val bottomNavTabs = listOf(
    BottomNavTab("home", "首页", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab("data", "数据", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    *editionTabs.toTypedArray(),
    BottomNavTab("profile", "我的", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun ShiJiNavGraph(
    requestedTab: String? = null,
    onTabOpened: () -> Unit = {},
    requestedImportUri: Uri? = null,
    onImportHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val mainViewModel: MainViewModel = hiltViewModel()

    val account: AccountViewModel = hiltViewModel()
    val accountState by account.state.collectAsStateWithLifecycle()
    val recentWeightHistory by mainViewModel.recentWeightHistory.collectAsStateWithLifecycle()
    val layoutOwner = accountState.username
    val layoutFlow = remember(mainViewModel, layoutOwner) { mainViewModel.homeLayout(layoutOwner) }
    val homeLayout by key(layoutOwner) { layoutFlow.collectAsStateWithLifecycle(initialValue = null) }
    val habitsFlow = remember(mainViewModel, layoutOwner) { mainViewModel.habits(layoutOwner) }
    val habits by key(layoutOwner) { habitsFlow.collectAsStateWithLifecycle(initialValue = emptyList()) }
    val software: SoftwareViewModel = hiltViewModel()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, software) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                software.reportActive()
                delay(15 * 60_000L)
            }
        }
    }
    LaunchedEffect(owner, accountState.username) {
        if (accountState.username != null) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (account.state.value.username != null) {
                try {
                    account.observeDelivery()
                } catch (_: java.io.IOException) {
                    delay(60_000L)
                }
            }
        }
    }

    val currentDate by mainViewModel.currentDate.collectAsStateWithLifecycle()
    val currentDateRecords by mainViewModel.currentDateRecords.collectAsStateWithLifecycle()
    val weekRecords by mainViewModel.weekRecords.collectAsStateWithLifecycle()
    val cachedFoods by mainViewModel.cachedFoods.collectAsStateWithLifecycle()
    val userGoal by mainViewModel.userGoal.collectAsStateWithLifecycle()
    val onboardingDone by mainViewModel.onboardingDone.collectAsStateWithLifecycle()
    val userName by mainViewModel.userName.collectAsStateWithLifecycle()
    val userAvatar by mainViewModel.userAvatar.collectAsStateWithLifecycle()
    val exercises by mainViewModel.exercises.collectAsStateWithLifecycle()
    val waterMl by mainViewModel.waterMl.collectAsStateWithLifecycle()
    val exerciseGoal by mainViewModel.exerciseGoal.collectAsStateWithLifecycle()
    val waterGoal by mainViewModel.waterGoal.collectAsStateWithLifecycle()
    val aiUsage by mainViewModel.aiUsageSummary.collectAsStateWithLifecycle()
    val datesWithRecords by mainViewModel.datesWithRecords.collectAsStateWithLifecycle()
    val latestWeight by mainViewModel.latestWeight.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val storedAppLanguageTag by mainViewModel.storedAppLanguageTag.collectAsStateWithLifecycle()
    val appLanguage by mainViewModel.appLanguage.collectAsStateWithLifecycle()
    LaunchedEffect(storedAppLanguageTag) {
        val tag = storedAppLanguageTag ?: return@LaunchedEffect
        AppLocale.syncFromStoredPreference(context, tag)
    }

    val systemDark = isSystemInDarkTheme()
    val darkPref by mainViewModel.isDarkTheme.collectAsStateWithLifecycle()
    val isDarkTheme = darkPref ?: systemDark

    val savedMetricColors = account.metricColors
    val metricColors = remember(savedMetricColors, isDarkTheme, account.themeAccent) {
        MetricColor.entries.associateWith { it.resolve(savedMetricColors, isDarkTheme, account.themeAccent) }
    }

    val startDestination = when (onboardingDone) {
        null -> null
        false -> "onboarding"
        else -> "home"
    }

    ShiJiTheme(darkTheme = isDarkTheme, accent = account.themeAccent, customTones = account.appearanceTones) {
        if (startDestination == null) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@ShiJiTheme
        }

        val card by account.card.collectAsStateWithLifecycle()
        card?.let { AnnualCard(it, account::closeCard) }
        val entry by navController.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        val showTabs = route == "home"
        val profilePage = bottomNavTabs.lastIndex
        val healthPage = bottomNavTabs.indexOfFirst { it.route == "health_journal" }
        var homeHealthSection by remember { mutableStateOf<HomeCard?>(null) }
        val pager = rememberPagerState { bottomNavTabs.size }
        var stagedImportUri by remember { mutableStateOf<Uri?>(null) }
        LaunchedEffect(requestedImportUri, route, startDestination) {
            val uri = requestedImportUri ?: return@LaunchedEffect
            if (startDestination == null) return@LaunchedEffect
            stagedImportUri = uri
            onImportHandled()
            if (route != "data_export") {
                if (startDestination == "onboarding") {
                    mainViewModel.completeOnboarding()
                    navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                }
                navController.navigate("data_export") { launchSingleTop = true }
            }
        }
        LaunchedEffect(requestedTab, route, startDestination) {
            val tab = requestedTab ?: return@LaunchedEffect
            val index = bottomNavTabs.indexOfFirst { it.route == tab }
            if (index < 0) onTabOpened()
            else if (route == "home") {
                pager.scrollToPage(index)
                onTabOpened()
            } else if (route != null && startDestination == "home") {
                if (!navController.popBackStack("home", inclusive = false)) {
                    navController.navigate("home") { launchSingleTop = true }
                }
            }
        }
        val scope = rememberCoroutineScope()
        fun selectPage(index: Int) {
            scope.launch { pager.animateScrollToPage(index, animationSpec = tween(225)) }
        }
        val backdrop = rememberGraphicsLayer()
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = { fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(130)) },
                modifier = Modifier.fillMaxSize().then(
                    if (showTabs && supportsGlassBackdrop) Modifier.drawWithContent {
                        backdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(backdrop)
                    } else Modifier
                ).safeDrawingPadding()
            ) {
                composable("home") { homeEntry ->
                    val lifecycle by homeEntry.lifecycle.currentStateFlow.collectAsState()
                    val profileVisible = lifecycle == Lifecycle.State.RESUMED && pager.settledPage == profilePage
                    LaunchedEffect(profileVisible, accountState.username) {
                        if (profileVisible && accountState.username != null) account.refreshTheme()
                    }
                    BackHandler(enabled = pager.currentPage != 0) { selectPage(0) }
                    HorizontalPager(state = pager, beyondViewportPageCount = 2,
                        userScrollEnabled = false, modifier = Modifier.fillMaxSize()) { page ->
                        Box(Modifier.fillMaxSize().graphicsLayer()) {
                            when (page) {
                                0 -> key(layoutOwner) { HomeScreen(
                                    storedLayout = homeLayout,
                                    saveLayout = { mainViewModel.saveHomeLayout(layoutOwner, it) },
                                    onNavigateToHealth = if (healthPage < 0) null else { card ->
                                        homeHealthSection = card
                                        selectPage(healthPage)
                                    },
                                    ringColor = metricColors[MetricColor.Calories],
                                    waterColor = metricColors[MetricColor.Water] ?: Fat,
                                    exerciseColor = metricColors[MetricColor.Exercise] ?: ExerciseOrange,
                                    proteinColor = metricColors[MetricColor.Protein] ?: Protein,
                                    carbsColor = metricColors[MetricColor.Carbs] ?: Carbs,
                                    fatColor = metricColors[MetricColor.Fat] ?: Fat,
                                    active = lifecycle == Lifecycle.State.RESUMED && pager.settledPage == 0 && !pager.isScrollInProgress,
                                    todayRecords = currentDateRecords,
                                    weekRecords = weekRecords,
                                    onRepeatFood = { record -> mainViewModel.saveRecords(listOf(record)) },
                                    calorieTarget = userGoal?.dailyCalories?.toFloat() ?: 2000f,
                                    proteinTarget = userGoal?.proteinTargetGrams?.toFloat() ?: 60f,
                                    carbsTarget = userGoal?.carbsTargetGrams?.toFloat() ?: 250f,
                                    fatTarget = userGoal?.fatTargetGrams?.toFloat() ?: 65f,
                                    exerciseGoal = exerciseGoal,
                                    onSetExerciseGoal = mainViewModel::setExerciseGoal,
                                    exercises = exercises.filter { it.recordDate == currentDate.toString() },
                                    onSaveExercise = { entry, kcal -> mainViewModel.saveExercise(currentDate, entry, kcal) },
                                    onDeleteExercise = mainViewModel::deleteExercise,
                                    waterMl = waterMl,
                                    waterGoalMl = waterGoal,
                                    selectedDate = currentDate,
                                    datesWithRecords = datesWithRecords,
                                    onDateChange = { mainViewModel.setDate(it) },
                                    onAddWater = { mainViewModel.addWater(it) },
                                    onSetWaterGoal = { mainViewModel.setWaterGoal(it) },
                                    onNavigateToCamera = { navController.navigate("camera") },
                                    onNavigateToTextRecord = { navController.navigate("textrecord") },
                                    onNavigateToManual = { navController.navigate("manual") },
                                    weightHistory = recentWeightHistory,
                                    habits = habits,
                                    onCompleteHabit = { mainViewModel.setHabitCompleted(layoutOwner, it, currentDate, true) },
                                    onNavigateToHabits = { navController.navigate("habits") },
                                    onNavigateToGoals = { navController.navigate("nutrition_detail") },
                                    onNavigateToWeight = { navController.navigate("weight") },
                                    onNavigateToSettings = { selectPage(profilePage) },
                                    onNavigateToDietLog = { navController.navigate("diet_log") }
                                ) }
                                1 -> DataScreen(
                                    weekRecords = weekRecords,
                                    todayRecords = weekRecords.filter { it.recordDate == LocalDate.now().toString() },
                                    calorieTarget = userGoal?.dailyCalories ?: 2000.0,
                                    proteinTarget = userGoal?.proteinTargetGrams ?: 60.0,
                                    fatTarget = userGoal?.fatTargetGrams ?: 65.0,
                                    onNavigateToDietLog = { navController.navigate("diet_log") },
                                    onNavigateToWeight = { navController.navigate("weight") },
                                    onNavigateToAIChat = { prompt -> navController.navigate("ai_chat/${Uri.encode(prompt)}") }
                                )
                                profilePage -> ProfileScreen(
                                    themeUnlocked = account.colorsAvailable,
                                    accountContent = { AccountSection(account,
                                        onLogin = { account.dismissError(); account.refreshPicture(); navController.navigate("account") }) },
                                    userName = userName, userAvatar = userAvatar,
                                    isDarkTheme = isDarkTheme,
                                    appLanguage = appLanguage,
                                    aiUsage = aiUsage,
                                    onEditProfile = { name, avatar -> mainViewModel.updateProfile(name, avatar) },
                                    onToggleDarkTheme = { mainViewModel.setDarkTheme(it) },
                                    onSelectLanguage = { lang -> mainViewModel.setAppLanguage(context, lang) },
                                    onNavigateToGoal = { navController.navigate("goal") },
                                    onNavigateToAiSettings = { navController.navigate("ai_settings") },
                                    onNavigateToAIChat = { navController.navigate("ai_chat") },
                                    onNavigateToFoodLibrary = { navController.navigate("food_library") },
                                    onNavigateToDataExport = { navController.navigate("data_export") },
                                    onNavigateToWeight = { navController.navigate("weight") },
                                    onNavigateToWater = { navController.navigate("water") },
                                    onNavigateToPrivacy = { navController.navigate("privacy") },
                                    onContact = { navController.navigate("contact") },
                                    onNavigateToAbout = { navController.navigate("about") },
                                    onNavigateToThemes = { support ->
                                        navController.navigate(if (support) "support_author" else "theme_colors")
                                    }
                                )
                                else -> key(layoutOwner) {
                                    val healthFlow = remember(layoutOwner) { mainViewModel.homeLayout(layoutOwner, "health") }
                                    val healthLayout by healthFlow.collectAsStateWithLifecycle(initialValue = null)
                                    EditionPage(
                                    storedLayout = healthLayout,
                                    saveLayout = { mainViewModel.saveHomeLayout(layoutOwner, it, "health") },
                                    active = pager.settledPage == page && !pager.isScrollInProgress,
                                    homeSection = homeHealthSection,
                                    onOpened = { homeHealthSection = null },
                                    onNavigateToAiSettings = { navController.navigate("ai_settings") }
                                    )
                                }
                            }
                        }
                    }
                }

                composable("account") {
                    AccountScreen(account, { navController.popBackStack() }, { navController.navigate("privacy") },
                        forgot = { navController.navigate("contact_password") })
                }
                composable("contact") {
                    ContactScreen(account, passwordHelp = false) { navController.popBackStack() }
                }
                composable("contact_password") {
                    ContactScreen(account, passwordHelp = true) {
                        account.refreshPicture()
                        navController.popBackStack()
                    }
                }
                composable("ai_chat") {
                    AiChatScreen(initialPrompt = "", userName = userName,
                        onBack = { navController.popBackStack() },
                        onNavigateToAiSettings = { navController.navigate("ai_settings") })
                }
                composable(
                    route = "ai_chat/{prompt}",
                    arguments = listOf(navArgument("prompt") { type = NavType.StringType; defaultValue = "" })
                ) { backStackEntry ->
                    AiChatScreen(
                        initialPrompt = Uri.decode(backStackEntry.arguments?.getString("prompt") ?: ""),
                        userName = userName,
                        onBack = { navController.popBackStack() },
                        onNavigateToAiSettings = { navController.navigate("ai_settings") })
                }

                composable("ai_settings") { AiSettingsScreen(onBack = { navController.popBackStack() }) }

                composable("camera") {
                    CameraScreen(onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                        selectedDate = currentDate,
                        onNavigateToAiSettings = { navController.navigate("ai_settings") },
                        onNavigateToTextRecord = {
                            navController.navigate("textrecord") { popUpTo("camera") { inclusive = true } }
                        })
                }
                composable("textrecord") {
                    TextRecordScreen(onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                        selectedDate = currentDate,
                        onNavigateToAiSettings = { navController.navigate("ai_settings") })
                }
                composable("manual") {
                    ManualEntryScreen(cachedFoods = cachedFoods,
                        selectedDate = currentDate,
                        onSearchFoods = { q -> cachedFoods.filter { it.name.contains(q, ignoreCase = true) } },
                        onSaved = { record -> mainViewModel.saveRecords(listOf(record)); navController.popBackStack() },
                        onBack = { navController.popBackStack() })
                }

                composable("diet_log") {
                    DietLogScreen(
                        records = currentDateRecords,
                        date = currentDate,
                        onDateChange = { mainViewModel.setDate(it) },
                        onDeleteRecord = { id -> mainViewModel.deleteRecord(id) },
                        onBack = { navController.popBackStack() },
                        waterMl = waterMl,
                        waterGoalMl = waterGoal,
                        datesWithRecords = datesWithRecords,
                        onAddRecord = { navController.navigate("manual") }
                    )
                }
                composable("food_library") {
                    FoodLibraryScreen(foods = cachedFoods,
                        onAddFood = { food -> mainViewModel.addCachedFood(food) },
                        onDeleteFood = { id -> mainViewModel.deleteCachedFood(id) },
                        onBack = { navController.popBackStack() })
                }

                composable("habits") {
                    key(layoutOwner) {
                        com.shiji.app.ui.home.HabitScreen(
                            habits, currentDate, onBack = { navController.popBackStack() },
                            onSave = { mainViewModel.saveHabit(layoutOwner, it) },
                            onDelete = { mainViewModel.deleteHabit(layoutOwner, it) },
                            onSetDone = { id, done -> mainViewModel.setHabitCompleted(layoutOwner, id, currentDate, done) }
                        )
                    }
                }
                composable("nutrition_detail") {
                    com.shiji.app.ui.home.NutritionDetail(
                        records = currentDateRecords, goal = userGoal, date = currentDate,
                        onBack = { navController.popBackStack() },
                        onEditGoal = { navController.navigate("goal") },
                        colors = listOf(metricColors[MetricColor.Protein] ?: Protein,
                            metricColors[MetricColor.Carbs] ?: Carbs, metricColors[MetricColor.Fat] ?: Fat)
                    )
                }
                composable("weight") {
                    WeightScreen(onBack = { navController.popBackStack() },
                        onSaveWeight = { mainViewModel.saveWeight(it) },
                        weightHistory = mainViewModel.weightHistoryFlow(
                            LocalDate.now().minusDays(90).toString(), LocalDate.now().toString()))
                }
                composable("water") {
                    WaterScreen(onBack = { navController.popBackStack() },
                        waterMl = waterMl, waterGoalMl = waterGoal,
                        onAddWater = { mainViewModel.addWater(it) },
                        onSetWaterGoal = { mainViewModel.setWaterGoal(it) })
                }
                composable("goal") {
                    GoalSettingScreen(
                        onBack = { navController.popBackStack() },
                        existingGoal = userGoal,
                        latestWeight = latestWeight,
                        onSave = { goal -> mainViewModel.saveGoal(goal); navController.popBackStack() })
                }

                composable("onboarding") {
                    var step by rememberSaveable { mutableIntStateOf(1) }
                    OnboardingScreen(
                        step = step,
                        onStepChange = { step = it },
                        appLanguage = appLanguage,
                        onSelectLanguage = { lang -> mainViewModel.setAppLanguage(context, lang) },
                        onComplete = { heightCm, weightKg, goalType, dailyCals, protein, carbs, fat ->
                            mainViewModel.saveGoal(UserGoalEntity(
                                heightCm = heightCm, currentWeightKg = weightKg, goalType = goalType,
                                dailyCalories = dailyCals, proteinTargetGrams = protein,
                                carbsTargetGrams = carbs, fatTargetGrams = fat,
                                updatedAt = System.currentTimeMillis()))
                            mainViewModel.completeOnboarding()
                            navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                        },
                        onSkip = {
                            mainViewModel.completeOnboarding()
                            navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                        },
                        onNavigateToAiSettings = { navController.navigate("ai_settings") })
                }

                composable("data_export") {
                    DataExportScreen(
                        onBack = { navController.popBackStack() },
                        incomingImportUri = stagedImportUri,
                        onIncomingImportConsumed = { stagedImportUri = null },
                        onAppearanceRestored = { account.reloadAppearance() }
                    )
                }
                composable("privacy") { PrivacyPolicyScreen(onBack = { navController.popBackStack() }) }
                composable("about") {
                    AboutScreen(onBack = { navController.popBackStack() },
                        onSoftware = { navController.navigate("software_updates") })
                }
                composable("theme_colors") {
                    ThemeSelectionScreen(account, isDarkTheme, back = { navController.popBackStack() },
                        onSupport = { navController.navigate("support_author") }, onLogin = {
                            account.dismissError()
                            account.refreshPicture()
                            navController.navigate("account")
                        })
                }
                composable("support_author") {
                    ThemeSelectionScreen(account, isDarkTheme, support = true,
                        back = { navController.popBackStack() }, onSupport = {}, onLogin = {
                            account.dismissError()
                            account.refreshPicture()
                            navController.navigate("account")
                        })
                }
                composable("software_updates") { SoftwareScreen(software) { navController.popBackStack() } }
            }
            if (showTabs) {
                GlassTabBar(pager, isDarkTheme, backdrop, Modifier.align(Alignment.BottomCenter)) { index ->
                    if (pager.targetPage != index) selectPage(index)
                }
            }
        }
    }
}
