package com.example.gundfos_summer.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gundfos_summer.data.models.ErrorRecord
import com.example.gundfos_summer.data.network.ApiResult
import com.example.gundfos_summer.data.repository.ApiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DiagnosticsViewModel(context: Context) : ViewModel() {

    private val apiRepository = ApiRepository(context.applicationContext)

    // Historie chyb detekovaných na zařízení
    private val _errorHistory = MutableStateFlow<List<ErrorRecord>>(emptyList())
    val errorHistory: StateFlow<List<ErrorRecord>> = _errorHistory.asStateFlow()

    // Historie pulzů (feedback hodnoty v čase)
    private val _pulseHistory = MutableStateFlow<List<Int>>(emptyList())
    val pulseHistory: StateFlow<List<Int>> = _pulseHistory.asStateFlow()

    // Loading stav
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Chybová zpráva (síťová chyba apod.)
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Verze firmware zařízení
    private val _firmwareVersion = MutableStateFlow("N/A")
    val firmwareVersion: StateFlow<String> = _firmwareVersion.asStateFlow()

    init {
        loadDiagnostics()
    }

    /**
     * Načte diagnostická data ze serveru:
     * - aktuální chybové příznaky převede na [ErrorRecord] záznamy
     * - přidá aktuální feedback hodnotu do [pulseHistory]
     */
    fun loadDiagnostics() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            when (val result = apiRepository.getStatus()) {
                is ApiResult.Success -> {
                    val status = result.data
                    val now = System.currentTimeMillis()

                    // Převeď ErrorInfo příznaky na ErrorRecord seznam
                    val records = buildList {
                        if (status.errors.wifi) {
                            add(ErrorRecord(
                                timestamp = now,
                                type      = "WIFI",
                                message   = "Chyba WiFi připojení"
                            ))
                        }
                        if (status.errors.time) {
                            add(ErrorRecord(
                                timestamp = now,
                                type      = "TIME",
                                message   = "Chyba synchronizace času"
                            ))
                        }
                        if (status.errors.pump) {
                            add(ErrorRecord(
                                timestamp = now,
                                type      = "PUMP",
                                message   = "Chyba pumpy"
                            ))
                        }
                    }

                    // Přidej nové záznamy na začátek (nejnovější první), zachovej max 100
                    _errorHistory.value = (records + _errorHistory.value).take(100)

                    // Přidej aktuální feedback hodnotu do pulzní historie, zachovej max 60 vzorků
                    _pulseHistory.value = (listOf(status.feedback) + _pulseHistory.value).take(60)

                    // Načti verzi firmware
                    _firmwareVersion.value = status.firmwareVersion ?: "N/A"
                }

                is ApiResult.Error -> {
                    _error.value = mapErrorToUserMessage(result)
                }
            }

            _isLoading.value = false
        }
    }

    /**
     * Vymaže lokální historii chyb a pulzů.
     */
    fun clearHistory() {
        _errorHistory.value = emptyList()
        _pulseHistory.value = emptyList()
    }

    // ─── Privátní helpers ─────────────────────────────────────────────────────

    private fun mapErrorToUserMessage(error: ApiResult.Error): String = when (error) {
        is ApiResult.Error.Timeout   -> "Timeout: ${error.message}"
        is ApiResult.Error.Network   -> "Chyba sítě: ${error.message}"
        is ApiResult.Error.JsonParse -> "Chyba formátu odpovědi: ${error.message}"
        is ApiResult.Error.Http      -> "Server chyba (${error.code}): ${error.message}"
        is ApiResult.Error.Unknown   -> "Neznámá chyba: ${error.message}"
    }
}
