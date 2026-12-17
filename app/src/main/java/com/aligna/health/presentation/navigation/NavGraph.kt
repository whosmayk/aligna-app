package com.aligna.health.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aligna.health.R
import com.aligna.health.presentation.components.AvatarButton
import com.aligna.health.presentation.screens.*
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.AuthViewModel

private data class Tab(val route: String, val labelRes: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, R.string.tab_home, Icons.Filled.Home),
    Tab(Routes.LIBRARY, R.string.tab_library, Icons.Filled.FitnessCenter),
    Tab(Routes.PLANS, R.string.tab_plans, Icons.Filled.CalendarMonth),
    Tab(Routes.HISTORY, R.string.tab_history, Icons.Filled.BarChart)
)

private val NO_CHROME = setOf(
    Routes.SPLASH, Routes.LOGIN, Routes.REGISTER, Routes.RECOVERY,
    Routes.ONBOARDING, Routes.MODE_SELECTION, Routes.ACCOUNT_ONBOARDING,
    Routes.ACCOUNT_MODE_SELECTION
)

/** Pantallas de enfoque total (ejercicio en curso): sin dock. */
private fun isFocusRoute(route: String?): Boolean {
    if (route == null) return false
    return route.startsWith("live_session/") || route.startsWith("camera_session/")
}

private fun goTab(nav: NavHostController, route: String) {
    nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlignaNavGraph() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val showChrome = current != null && current !in NO_CHROME
    // Dock persistente (con Inicio) en todo lo que tenga chrome,
    // salvo ejercicio en curso. Volver a Inicio = 1 tap en su pestaña.
    val showTabs = showChrome && !isFocusRoute(current)
    val isTopLevel = current in TABS.map { it.route }
    val authVm: AuthViewModel = hiltViewModel()
    var routineIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var routineIndex by rememberSaveable { mutableIntStateOf(0) }
    val sessionLabel by authVm.sessionLabel.collectAsState()
    val tokens = alignaTokens
    var confirmExerciseExit by remember(current) { mutableStateOf(false) }

    BackHandler(enabled = isFocusRoute(current)) {
        confirmExerciseExit = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showChrome) {
                // Barra slim transparente: atrás en rutas push, avatar→perfil en tabs.
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = {
                                if (isFocusRoute(current)) confirmExerciseExit = true
                                else nav.popBackStack()
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.nav_cd_back),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    actions = {
                        if (isTopLevel) {
                            AvatarButton(
                            letter = sessionLabel?.take(1) ?: "A",
                                onClick = { nav.navigate(Routes.PROFILE) },
                                contentDescription = stringResource(R.string.profile_open),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        },
        bottomBar = {
            if (showTabs) {
                // Dock flotante glass: píldora con las 4 tabs, activa en neón.
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.glass,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.glassBorder),
                        shadowElevation = 8.dp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TABS.forEach { tab ->
                                val selected = current == tab.route
                                Surface(
                                    onClick = { goTab(nav, tab.route) },
                                    modifier = Modifier.weight(1f).semantics { this.selected = selected; role = Role.Tab },
                                    shape = CircleShape,
                                    color = if (selected) tokens.neon else Color.Transparent,
                                    contentColor = if (selected) tokens.onNeon else tokens.dim,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(tab.icon, contentDescription = null)
                                        Text(
                                            stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Routes.SPLASH,
                modifier = Modifier.padding(padding)
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onLoggedIn = { needsOnboarding ->
                            nav.navigate(if (needsOnboarding) Routes.ACCOUNT_ONBOARDING else Routes.MODE_SELECTION) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                        onLogin = {
                            nav.navigate(Routes.LOGIN) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onOk = { needsOnboarding ->
                            nav.navigate(if (needsOnboarding) Routes.ACCOUNT_ONBOARDING else Routes.MODE_SELECTION) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onRegister = { nav.navigate(Routes.REGISTER) },
                        onRecovery = { nav.navigate(Routes.RECOVERY) }
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onOk = { needsOnboarding ->
                            nav.navigate(if (needsOnboarding) Routes.ACCOUNT_ONBOARDING else Routes.MODE_SELECTION) {
                                popUpTo(Routes.REGISTER) { inclusive = true }
                            }
                        },
                        onLogin = { nav.popBackStack() }
                    )
                }
                composable(Routes.RECOVERY) {
                    RecoveryScreen(
                        onOk = {
                            nav.navigate(Routes.MODE_SELECTION) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onLogin = { nav.popBackStack() }
                    )
                }
                composable(Routes.ONBOARDING) { OnboardingScreen(onDone = { nav.navigate(Routes.MODE_SELECTION) }) }
                composable(Routes.MODE_SELECTION) { ModeSelectionScreen(onPick = {
                    nav.navigate(Routes.HOME) { popUpTo(Routes.MODE_SELECTION) { inclusive = true } }
                }) }
                composable(Routes.ACCOUNT_ONBOARDING) {
                    OnboardingScreen(
                        requireReview = true,
                        onDone = { nav.navigate(Routes.ACCOUNT_MODE_SELECTION) }
                    )
                }
                composable(Routes.ACCOUNT_MODE_SELECTION) {
                    ModeSelectionScreen(
                        requireChoice = true,
                        onPick = {
                            nav.navigate(Routes.HOME) {
                                popUpTo(Routes.ACCOUNT_MODE_SELECTION) { inclusive = true }
                            }
                        }
                    )
                }
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenDetail = { id -> nav.navigate(Routes.exerciseDetail(id)) },
                    onOpenPlans = { goTab(nav, Routes.PLANS) },
                    onStartRoutine = { ids ->
                        if (ids.isNotEmpty()) {
                            routineIds = ids
                            routineIndex = 0
                            nav.navigate(Routes.cameraSession(ids.first()))
                        }
                    }
                )
            }
                composable(Routes.LIBRARY) { LibraryScreen(onOpen = { id -> nav.navigate(Routes.exerciseDetail(id)) }) }
                composable(
                    Routes.EXERCISE_DETAIL,
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType })
                ) { backStack ->
                    val id = backStack.arguments?.getString("exerciseId").orEmpty()
                    ExerciseDetailScreen(exerciseId = id, onStart = { nav.navigate(Routes.cameraSession(id)) })
                }
                composable(
                    Routes.LIVE_SESSION,
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType })
                ) { backStack ->
                    val id = backStack.arguments?.getString("exerciseId").orEmpty()
                    LiveSessionScreen(
                        exerciseId = id,
                        onFinish = { reps -> nav.navigate(Routes.summary(id, reps)) },
                        onOpenCamera = { nav.navigate(Routes.cameraSession(id)) },
                        onRequestExit = { confirmExerciseExit = true },
                        routineProgress = routineIds.getOrNull(routineIndex)?.takeIf { it == id }
                            ?.let { (routineIndex + 1) to routineIds.size }
                    )
                }
                composable(
                    Routes.CAMERA_SESSION,
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType })
                ) { backStack ->
                    val id = backStack.arguments?.getString("exerciseId").orEmpty()
                    com.aligna.health.camera.CameraSessionScreen(
                        exerciseId = id,
                        onFinish = { reps -> nav.navigate(Routes.summary(id, reps)) },
                        onManualFallback = { nav.popBackStack() },
                        onRequestExit = { confirmExerciseExit = true },
                        routineProgress = routineIds.getOrNull(routineIndex)?.takeIf { it == id }
                            ?.let { (routineIndex + 1) to routineIds.size }
                    )
                }
                composable(
                    Routes.SUMMARY,
                    arguments = listOf(
                        navArgument("exerciseId") { type = NavType.StringType },
                        navArgument("reps") { type = NavType.IntType }
                    )
                ) { backStack ->
                    val id = backStack.arguments?.getString("exerciseId").orEmpty()
                    val reps = backStack.arguments?.getInt("reps") ?: 0
                    val inRoutine = routineIds.getOrNull(routineIndex) == id
                    SummaryScreen(
                        exerciseId = id,
                        reps = reps,
                        routineProgress = if (inRoutine) (routineIndex + 1) to routineIds.size else null,
                        onDone = {
                            val nextIndex = routineIndex + 1
                            if (inRoutine && nextIndex < routineIds.size) {
                                routineIndex = nextIndex
                                nav.navigate(Routes.cameraSession(routineIds[nextIndex])) {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                }
                            } else {
                                routineIds = emptyList()
                                routineIndex = 0
                                nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                            }
                        }
                    )
                }
                composable(Routes.HISTORY) { HistoryScreen() }
                composable(Routes.PLANS) { PlansScreen() }
                composable(Routes.SETTINGS) {
                    SettingsScreen(onLogout = {
                        authVm.logout()
                        nav.navigate(Routes.LOGIN) {
                            popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                        }
                    })
                }
                composable(Routes.CONTACT) { ContactScreen() }
                composable(Routes.RATE) { RateScreen() }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onNavigate = { nav.navigate(it) },
                        onLogout = {
                            authVm.logout()
                            nav.navigate(Routes.LOGIN) {
                                popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.DELETE_ACCOUNT) {
                    DeleteAccountScreen(onDeleted = {
                        routineIds = emptyList()
                        routineIndex = 0
                        nav.navigate(Routes.LOGIN) {
                            popUpTo(nav.graph.id) { inclusive = true }
                        }
                    })
                }
                composable(Routes.TERMS) { TermsScreen() }
                composable(Routes.HELP) { HelpScreen() }
            }
        }

    if (confirmExerciseExit) {
        AlertDialog(
            onDismissRequest = { confirmExerciseExit = false },
            title = { Text(stringResource(R.string.exercise_exit_title)) },
            text = { Text(stringResource(R.string.exercise_exit_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmExerciseExit = false
                        if (routineIds.isNotEmpty()) {
                            routineIds = emptyList()
                            routineIndex = 0
                            nav.popBackStack(Routes.HOME, inclusive = false)
                        } else if (current?.startsWith("camera_session/") == true) {
                            nav.popBackStack()
                            nav.popBackStack()
                        } else {
                            nav.popBackStack()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.exercise_exit_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmExerciseExit = false }) {
                    Text(stringResource(R.string.exercise_exit_cancel))
                }
            }
        )
    }
}
