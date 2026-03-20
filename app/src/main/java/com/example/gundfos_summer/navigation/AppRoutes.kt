package com.example.gundfos_summer.navigation

/**
 * Trasy pro Navigation Compose.
 */
sealed class AppRoutes(val route: String) {
    data object Provisioning : AppRoutes("provisioning")
    data object Dashboard : AppRoutes("dashboard")
    data object Manual : AppRoutes("manual")
    data object Settings : AppRoutes("settings")
    data object Diagnostics : AppRoutes("diagnostics")
}

