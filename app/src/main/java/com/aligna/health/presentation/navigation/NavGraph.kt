package com.aligna.health.presentation.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aligna.health.BuildConfig
import com.aligna.health.R
import com.aligna.health.presentation.screens.*
import com.aligna.health.presentation.vm.AuthViewModel
import kotlinx.coroutines.launch

private data class Tab(val route: String, val labelRes: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, R.string.tab_home, Icons.Filled.Home),
    Tab(Routes.LIBRARY, R.string.tab_library, Icons.Filled.Search),
    Tab(Routes.PLANS, R.string.tab_plans, Icons.Filled.DateRange),
    Tab(Routes.HISTORY, R.string.tab_history, Icons.Filled.Refresh)
)

/** Drawer solo secundarios (Material 3: no duplica la barra inferior). */
private val DRAWER_ITEMS = listOf(
    Tab(Routes.PROFILE, R.string.profile_title, Icons.Filled.Person),
    Tab(Routes.CONTACT, R.string.contact_title, Icons.Filled.Call),
    Tab(Routes.RATE, R.string.rate_title, Icons.Filled.Star),
    Tab(Routes.TERMS, R.string.terms_title, Icons.Filled.Info),
    Tab(Routes.HELP, R.string.help_title, Icons.Filled.List),
    Tab(Routes.SETTINGS, R.string.tab_settings, Icons.Filled.Settings)
)

private val NO_CHROME = setOf(
    Routes.SPLASH, Routes.LOGIN, Routes.REGISTER, Routes.RECOVERY,
    Routes.ONBOARDING, Routes.MODE_SELECTION
)

/** Pantallas de enfoque total (ejercicio en curso): sin barra inferior. */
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
    // Barra inferior persistente (con Inicio) en todo lo que tenga chrome,
    // salvo ejercicio en curso. Volver a Inicio = 1 tap en su pestaña.
    val showTabs = showChrome && !isFocusRoute(current)
    val isTopLevel = current in TABS.map { it.route }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val authVm: AuthViewModel = hiltViewModel()

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showChrome,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Aligna",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(12.dp))
                DRAWER_ITEMS.forEach { tab ->
                    NavigationDrawerItem(
                        selected = current == tab.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            goTab(nav, tab.route)
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                NavigationDrawerItem(
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        authVm.logout()
                        nav.navigate(Routes.LOGIN) {
                            popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                        }
                    },
                    icon = { Icon(Icons.Filled.Close, contentDescription = null) },
                    label = { Text(stringResource(R.string.action_logout)) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                if (showChrome) {
                    TopAppBar(
                        title = { Text("Aligna") },
                        navigationIcon = {
                            if (isTopLevel) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.nav_cd_menu))
                                }
                            } else {
                                IconButton(onClick = { nav.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_cd_back))
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (showTabs) {
                    NavigationBar {
                        TABS.forEach { tab ->
                            NavigationBarItem(
                                selected = current == tab.route,
                                onClick = { goTab(nav, tab.route) },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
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
                        onLoggedIn = {
                            nav.navigate(Routes.MODE_SELECTION) {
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
                        onOk = {
                            nav.navigate(Routes.MODE_SELECTION) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onRegister = { nav.navigate(Routes.REGISTER) },
                        onRecovery = { nav.navigate(Routes.RECOVERY) }
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onOk = {
                            nav.navigate(Routes.ONBOARDING) {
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
                                popUpTo(Routes.RECOVERY) { inclusive = true }
                            }
                        },
                        onLogin = { nav.popBackStack() }
                    )
                }
                composable(Routes.ONBOARDING) { OnboardingScreen(onDone = { nav.navigate(Routes.MODE_SELECTION) }) }
                composable(Routes.MODE_SELECTION) { ModeSelectionScreen(onPick = {
                    nav.navigate(Routes.HOME) { popUpTo(Routes.MODE_SELECTION) { inclusive = true } }
                }) }
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenDetail = { id -> nav.navigate(Routes.exerciseDetail(id)) }
                )
            }
                composable(Routes.LIBRARY) { LibraryScreen(onOpen = { id -> nav.navigate(Routes.exerciseDetail(id)) }) }
                composable(
                    Routes.EXERCISE_DETAIL,
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType })
                ) { backStack ->
                    val id = backStack.arguments?.getString("exerciseId").orEmpty()
                    ExerciseDetailScreen(exerciseId = id, onStart = { nav.navigate(Routes.liveSession(id)) })
                }
                composable(
                    Routes.LIVE_SESSION,
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType })
                ) { backStack ->
                    val id = backStack.arguments?.getString("exerciseId").orEmpty()
                    LiveSessionScreen(
                        exerciseId = id,
                        onFinish = { reps -> nav.navigate(Routes.summary(id, reps)) },
                        onOpenCamera = { nav.navigate(Routes.cameraSession(id)) }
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
                        onManualFallback = { nav.popBackStack() }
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
                    SummaryScreen(exerciseId = id, reps = reps, onDone = {
                        nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                    })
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
                composable(Routes.PROFILE) { ProfileScreen() }
                composable(Routes.TERMS) { TermsScreen() }
                composable(Routes.HELP) { HelpScreen() }
            }
        }
    }
}
