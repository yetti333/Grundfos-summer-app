package com.example.gundfos_summer

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.gundfos_summer.navigation.AppNavHost
import com.example.gundfos_summer.ui.theme.GundfossummerTheme
import com.example.gundfos_summer.utils.AppState
import com.example.gundfos_summer.utils.BlePermissionHelper
import com.example.gundfos_summer.utils.BlePermissionResult
import com.example.gundfos_summer.utils.PreferencesStorage
import com.example.gundfos_summer.viewmodel.ProvisioningViewModel

class MainActivity : ComponentActivity() {

    private val blePermissionHelper = BlePermissionHelper()
    private lateinit var appState: AppState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Inicializuj AppState — načte provisioning příznak ze SharedPreferences
        appState = AppState(applicationContext)
        val storedEspIp = PreferencesStorage(applicationContext).getString("esp32_ip", "")
        Log.d(TAG, "Načtená uložená IP ESP32 při startu: '$storedEspIp'")

        // Registruj launcher PŘED prvním zobrazením UI
        blePermissionHelper.register(this)

        // Zkontroluj a vyžádej BLE permissiony
        if (!blePermissionHelper.allGranted(this)) {
            Log.d(TAG, "BLE permissiony chybí: ${blePermissionHelper.missingPermissions(this)}")
            blePermissionHelper.request { result ->
                when (result) {
                    is BlePermissionResult.Granted -> {
                        Log.d(TAG, "Všechny BLE permissiony uděleny")
                    }
                    is BlePermissionResult.Denied -> {
                        Log.w(TAG, "Zamítnuto: ${result.denied}")
                        if (result.rationale.isNotEmpty()) {
                            Log.d(TAG, "Zobraz rationale pro: ${result.rationale}")
                        }
                    }
                    is BlePermissionResult.PermanentlyDenied -> {
                        Log.e(TAG, "Trvale zamítnuto — uživatel musí přejít do Nastavení: ${result.permanentlyDenied}")
                    }
                }
            }
        }

        setContent {
            GundfossummerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val navController         = rememberNavController()
                    val provisioningViewModel = remember { ProvisioningViewModel(this@MainActivity, appState) }

                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AppNavHost(
                            navController         = navController,
                            appState              = appState,
                            provisioningViewModel = provisioningViewModel,
                            context               = this@MainActivity
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
