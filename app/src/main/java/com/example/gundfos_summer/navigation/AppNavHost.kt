package com.example.gundfos_summer.navigation

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.gundfos_summer.ui.dashboard.DashboardScreen
import com.example.gundfos_summer.ui.diagnostics.DiagnosticsScreen
import com.example.gundfos_summer.ui.manual.ManualScreen
import com.example.gundfos_summer.ui.provisioning.ProvisioningScreen
import com.example.gundfos_summer.ui.settings.SettingsScreen
import com.example.gundfos_summer.utils.AppState
import com.example.gundfos_summer.utils.StartupState
import com.example.gundfos_summer.viewmodel.DashboardViewModel
import com.example.gundfos_summer.viewmodel.DiagnosticsViewModel
import com.example.gundfos_summer.viewmodel.ManualViewModel
import com.example.gundfos_summer.viewmodel.ProvisioningViewModel
import com.example.gundfos_summer.viewmodel.SettingsViewModel

@Composable
fun AppNavHost(
    navController: NavHostController,
    appState: AppState,
    provisioningViewModel: ProvisioningViewModel,
    context: Context
) {
    val startupState by appState.startupState.collectAsStateWithLifecycle()

    // ── 1. Loading screen dokud probíhá kontrola ESP32 ───────────────────────
    if (startupState == StartupState.CHECKING) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Kontroluji dostupnost ESP32...",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return  // NavHost se ještě nezobrazí
    }

    // ── 2. startDestination závisí na výsledku kontroly ──────────────────────
    val startDestination = if (startupState == StartupState.READY) {
        AppRoutes.Dashboard.route
    } else {
        AppRoutes.Provisioning.route
    }

    // ── 3. Pokud se startupState změní na READY během sezení (po provisioningu)
    //       → naviguj na Dashboard (funguje i tehdy, kdy user je na Provisioning)
    LaunchedEffect(startupState) {
        if (startupState == StartupState.READY) {
            val current = navController.currentDestination?.route
            if (current != null && current != AppRoutes.Dashboard.route) {
                navController.navigate(AppRoutes.Dashboard.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    // ── 4. NavHost ────────────────────────────────────────────────────────────
    NavHost(
        navController    = navController,
        startDestination = startDestination
    ) {

        composable(AppRoutes.Provisioning.route) {
            ProvisioningScreen(viewModel = provisioningViewModel)
        }

        composable(AppRoutes.Dashboard.route) {
            val dashboardViewModel = remember(context) { DashboardViewModel(context) }
            DashboardScreen(
                viewModel               = dashboardViewModel,
                onNavigateToManual      = { navController.navigate(AppRoutes.Manual.route) },
                onNavigateToSettings    = { navController.navigate(AppRoutes.Settings.route) },
                onNavigateToDiagnostics = { navController.navigate(AppRoutes.Diagnostics.route) }
            )
        }

        composable(AppRoutes.Manual.route) {
            val manualViewModel = remember(context) { ManualViewModel(context) }
            ManualScreen(viewModel = manualViewModel)
        }

        composable(AppRoutes.Settings.route) {
            val settingsViewModel = remember(context) { SettingsViewModel(context) }
            SettingsScreen(viewModel = settingsViewModel)
        }

        composable(AppRoutes.Diagnostics.route) {
            val diagnosticsViewModel = remember(context) { DiagnosticsViewModel(context) }
            DiagnosticsScreen(viewModel = diagnosticsViewModel)
        }
    }
}
