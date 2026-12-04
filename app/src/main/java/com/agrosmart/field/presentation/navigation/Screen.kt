package com.agrosmart.field.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Login : Screen("login", "Acceso")
    object Dashboard : Screen("dashboard", "Inicio", Icons.Default.Home)
    object Plots : Screen("plots", "Parcelas", Icons.Default.GridView)
    object Alerts : Screen("alerts", "Alertas", Icons.Default.Notifications)
    object Reports : Screen("reports", "Reportes", Icons.Default.Assessment)
    object Tools : Screen("tools", "Herramientas", Icons.Default.Build)
    object Sensors : Screen("sensors", "Sensores", Icons.Default.Sensors)
    object DeviceCenter : Screen("devices", "Dispositivos")
    object Settings : Screen("settings", "Ajustes", Icons.Default.Settings)
    object PlotDetail : Screen("plot_detail/{plotId}", "Detalle de Parcela") {
        fun createRoute(plotId: String) = "plot_detail/$plotId"
    }
}

val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Plots,
    Screen.Alerts,
    Screen.Reports,
    Screen.Tools
)
