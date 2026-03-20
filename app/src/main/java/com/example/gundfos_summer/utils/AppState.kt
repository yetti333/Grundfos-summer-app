package com.example.gundfos_summer.utils

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Stav startu aplikace — určuje, která obrazovka se zobrazí. */
enum class StartupState {
    CHECKING,            // Probíhá kontrola dostupnosti ESP32
    PROVISIONING_NEEDED, // ESP32 není dostupný nebo IP není uložena
    READY                // ESP32 odpovídá → přejdi na Dashboard
}

class AppState(context: Context) {

    private val preferencesStorage = PreferencesStorage(context)
    private val appScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // ─── Startup state ────────────────────────────────────────────────────────

    private val _startupState = MutableStateFlow(StartupState.CHECKING)
    val startupState: StateFlow<StartupState> = _startupState.asStateFlow()

    // ─── Provisioning done flag (SharedPreferences) ───────────────────────────

    private val _provisioningDone = MutableStateFlow(false)
    val provisioningDone: StateFlow<Boolean> = _provisioningDone.asStateFlow()

    init {
        val done = preferencesStorage.getBoolean(KEY_PROVISIONING_DONE, false)
        _provisioningDone.value = done

        // Při každém startu aplikace otestuj dostupnost ESP32
        appScope.launch { checkEsp32Availability() }
    }

    /**
     * Zkusí HTTP GET /status na uloženou IP ESP32.
     * Výsledek zapíše do [startupState].
     * Volaj znovu po úspěšném provisioningu nebo z pull-to-refresh.
     */
    suspend fun checkEsp32Availability() {
        _startupState.value = StartupState.CHECKING

        val ip = preferencesStorage.getString(KEY_ESP32_IP, "").trim()
        if (ip.isBlank()) {
            Log.d(TAG, "ESP32 IP není uložena → zobrazuji Provisioning")
            _startupState.value = StartupState.PROVISIONING_NEEDED
            return
        }

        Log.d(TAG, "Testuji dostupnost ESP32 na http://$ip:$ESP32_PORT/status")
        try {
            withContext(Dispatchers.IO) {
                val url = URL("http://$ip:$ESP32_PORT/status")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 4_000
                conn.readTimeout    = 4_000
                conn.requestMethod  = "GET"
                val code = conn.responseCode
                conn.disconnect()
                Log.d(TAG, "ESP32 odpověděl HTTP $code")
                if (code in 200..299) {
                    Log.d(TAG, "ESP32 dostupný → Dashboard")
                    _startupState.value = StartupState.READY
                } else {
                    Log.w(TAG, "ESP32 vrátil HTTP $code → Provisioning")
                    _startupState.value = StartupState.PROVISIONING_NEEDED
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "ESP32 nedostupný: ${e.message} → Provisioning")
            _startupState.value = StartupState.PROVISIONING_NEEDED
        }
    }

    /**
     * Volej po úspěšném BLE provisioningu (IP přijata z ESP32).
     * Nastaví [startupState] na READY a přechod na Dashboard proběhne automaticky.
     */
    fun setEsp32Ready() {
        Log.d(TAG, "Provisioning dokončen → ESP32 READY")
        preferencesStorage.putBoolean(KEY_PROVISIONING_DONE, true)
        _provisioningDone.value = true
        _startupState.value = StartupState.READY
    }

    fun setProvisioningDone() {
        preferencesStorage.putBoolean(KEY_PROVISIONING_DONE, true)
        _provisioningDone.value = true
    }

    fun resetProvisioning() {
        preferencesStorage.remove(KEY_PROVISIONING_DONE)
        preferencesStorage.remove(KEY_ESP32_IP)
        _provisioningDone.value = false
        _startupState.value = StartupState.PROVISIONING_NEEDED
    }

    companion object {
        private const val TAG              = "AppState"
        private const val KEY_PROVISIONING_DONE = "provisioning_done"
        private const val KEY_ESP32_IP     = "esp32_ip"
        private const val ESP32_PORT       = 80
    }
}
