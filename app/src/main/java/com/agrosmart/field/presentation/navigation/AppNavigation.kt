package com.agrosmart.field.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.agrosmart.field.presentation.screens.AlertsScreen
import com.agrosmart.field.presentation.screens.DashboardScreen
import com.agrosmart.field.presentation.screens.DeviceCenterScreen
import com.agrosmart.field.presentation.screens.LoginScreen
import com.agrosmart.field.presentation.screens.PlotDetailScreen
import com.agrosmart.field.presentation.screens.PlotsScreen
import com.agrosmart.field.presentation.screens.ReportsScreen
import com.agrosmart.field.presentation.screens.SensorsScreen
import com.agrosmart.field.presentation.screens.SettingsScreen
import com.agrosmart.field.presentation.screens.ToolsScreen
import com.agrosmart.field.presentation.viewmodel.AgroSmartViewModel
import com.agrosmart.field.ui.theme.WarningOrange
import androidx.compose.material3.MaterialTheme

@Composable
fun AppNavigation(
    navController: NavHostController,
    viewModel: AgroSmartViewModel
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val pendingAlerts by viewModel.pendingAlerts.collectAsState()

    val showBottomBar = currentRoute != null && currentRoute != Screen.Login.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        bottomNavItems.forEach { screen ->
                            val selected = currentRoute == screen.route
                            NavigationBarItem(
                                selected = selected,
                                alwaysShowLabel = true,
                                onClick = {
                                    if (currentRoute != screen.route) {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    val icon = screen.icon ?: return@NavigationBarItem
                                    if (screen == Screen.Alerts && pendingAlerts.isNotEmpty()) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = WarningOrange,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(pendingAlerts.size.toString())
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = screen.title,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = screen.title,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = screen.title,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Login.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToPlot = { plotId ->
                        navController.navigate(Screen.PlotDetail.createRoute(plotId))
                    },
                    onNavigateToAlerts = {
                        navController.navigate(Screen.Alerts.route)
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onNavigateToSensors = {
                        navController.navigate(Screen.Sensors.route)
                    },
                    onNavigateToTools = {
                        navController.navigate(Screen.Tools.route)
                    },
                    onNavigateToDevices = {
                        navController.navigate(Screen.DeviceCenter.route)
                    }
                )
            }

            composable(Screen.Plots.route) {
                PlotsScreen(
                    viewModel = viewModel,
                    onNavigateToPlotDetail = { plotId ->
                        navController.navigate(Screen.PlotDetail.createRoute(plotId))
                    }
                )
            }

            composable(
                route = Screen.PlotDetail.route,
                arguments = listOf(navArgument("plotId") { type = NavType.StringType })
            ) { backStackEntry ->
                val plotId = backStackEntry.arguments?.getString("plotId") ?: "P-01"
                PlotDetailScreen(
                    plotId = plotId,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAlerts = { navController.navigate(Screen.Alerts.route) }
                )
            }

            composable(Screen.Alerts.route) {
                AlertsScreen(viewModel = viewModel)
            }

            composable(Screen.Sensors.route) {
                SensorsScreen(viewModel = viewModel)
            }

            composable(Screen.Reports.route) {
                ReportsScreen(viewModel = viewModel)
            }

            composable(Screen.Tools.route) {
                ToolsScreen(
                    viewModel = viewModel,
                    onNavigateToPlot = { plotId ->
                        navController.navigate(Screen.PlotDetail.createRoute(plotId))
                    },
                    onNavigateToDevices = {
                        navController.navigate(Screen.DeviceCenter.route)
                    }
                )
            }

            composable(Screen.DeviceCenter.route) {
                DeviceCenterScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Dashboard.route) { inclusive = true }
                        }
                    },
                    onNavigateToSensors = {
                        navController.navigate(Screen.Sensors.route)
                    },
                    onNavigateToDevices = {
                        navController.navigate(Screen.DeviceCenter.route)
                    }
                )
            }
        }
    }
}