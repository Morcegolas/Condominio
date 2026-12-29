package pt.condominio.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pt.condominio.app.ui.components.rememberIsExpandedWidth
import pt.condominio.app.ui.screens.DashboardScreen
import pt.condominio.app.ui.screens.DetailScreen
import pt.condominio.app.ui.screens.HistoryScreen
import pt.condominio.app.ui.screens.PaymentFormScreen
import pt.condominio.app.ui.screens.PaymentsScreen
import pt.condominio.app.ui.screens.ReadingScreen
import pt.condominio.app.ui.screens.ReadingsScreen
import pt.condominio.app.ui.screens.SettingsScreen

private data class Destination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Destination("dashboard", "Início", Icons.Default.Home),
    Destination("payments", "Pagamentos", Icons.AutoMirrored.Filled.List),
    Destination("history", "Histórico", Icons.Default.DateRange),
    Destination("settings", "Definições", Icons.Default.Settings),
)

@Composable
fun AppNav(vm: CondominioViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val expanded = rememberIsExpandedWidth()
    val showTabs = destinations.any { it.route == currentRoute }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
            launchSingleTop = true
        }
    }

    LaunchedEffect(Unit) {
        vm.message.collect { snackbarHostState.showSnackbar(it) }
    }

    val sharedDraft by vm.sharedDraft.collectAsState()
    LaunchedEffect(sharedDraft) {
        if (sharedDraft != null) {
            navController.navigate("payment/0?pending=true")
        }
    }
    val sharedError by vm.sharedError.collectAsState()

    // Telemóvel: barra inferior. Tablets/ecrãs largos: rail lateral.
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showTabs && !expanded) {
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = { navigateToTab(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Row(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (showTabs && expanded) {
                NavigationRail {
                    destinations.forEach { destination ->
                        NavigationRailItem(
                            selected = currentRoute == destination.route,
                            onClick = { navigateToTab(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = "dashboard",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                enterTransition = {
                    fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 24 }
                },
                exitTransition = { fadeOut(tween(150)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = {
                    fadeOut(tween(150)) + slideOutVertically(tween(220)) { it / 24 }
                },
            ) {
                composable("dashboard") {
                    DashboardScreen(
                        vm = vm,
                        onNewPayment = { navController.navigate("payment/0?pending=false") },
                        onNewPending = { navController.navigate("payment/0?pending=true") },
                        onOpenPayment = { id -> navController.navigate("detail/$id") },
                        onNewReading = { navController.navigate("reading") },
                        onOpenReadings = { navController.navigate("readings") },
                    )
                }
                composable("payments") {
                    PaymentsScreen(
                        vm = vm,
                        onOpen = { id -> navController.navigate("detail/$id") },
                        onNew = { navController.navigate("payment/0") },
                        onRegisterMonth = { month ->
                            navController.navigate("payment/0?pending=true&month=$month")
                        },
                    )
                }
                composable("history") {
                    HistoryScreen(
                        vm = vm,
                        onOpenYear = { year ->
                            vm.setSelectedYear(year)
                            navigateToTab("payments")
                        },
                    )
                }
                composable("settings") {
                    SettingsScreen(vm)
                }
                composable("reading") {
                    ReadingScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable("readings") {
                    ReadingsScreen(vm, onBack = { navController.popBackStack() })
                }
                composable(
                    route = "payment/{id}?pending={pending}&month={month}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType },
                        navArgument("pending") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                        navArgument("month") {
                            type = NavType.IntType
                            defaultValue = 0
                        },
                    ),
                ) { entry ->
                    PaymentFormScreen(
                        vm = vm,
                        paymentId = entry.arguments?.getLong("id") ?: 0L,
                        startUnpaid = entry.arguments?.getBoolean("pending") ?: false,
                        prefillMonth = entry.arguments?.getInt("month") ?: 0,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = "detail/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    DetailScreen(
                        vm = vm,
                        paymentId = entry.arguments?.getLong("id") ?: 0L,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate("payment/$id") },
                    )
                }
            }
        }
    }

    sharedError?.let { error ->
        AlertDialog(
            onDismissRequest = vm::dismissSharedError,
            title = { Text("Partilha") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = vm::dismissSharedError) { Text("Fechar") }
            },
        )
    }
}
