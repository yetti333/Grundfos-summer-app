package com.example.gundfos_summer.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gundfos_summer.data.network.ApiResult
import com.example.gundfos_summer.data.repository.ApiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(context: Context) : ViewModel() {

    private val apiRepository = ApiRepository(context.applicationContext)

    // StateFlow pro čas spuštění (formát HH:mm)
    private val _startTime = MutableStateFlow("08:00")
    val startTime: StateFlow<String> = _startTime.asStateFlow()

    // StateFlow pro dobu běhu v minutách
    private val _runMinutes = MutableStateFlow(30)
    val runMinutes: StateFlow<Int> = _runMinutes.asStateFlow()

    // StateFlow pro timeout zpětné vazby v sekundách
    private val _feedbackTimeout = MutableStateFlow(10)
    val feedbackTimeout: StateFlow<Int> = _feedbackTimeout.asStateFlow()

    // StateFlow pro stav ukládání
    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    // StateFlow pro loading stav
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow pro chybové zprávy
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // StateFlow pro úspěšné uložení
    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess: StateFlow<Boolean> = _saveSuccess.asStateFlow()

    init {
        // Ihned načíst nastavení při inicializaci
        loadSettings()
    }

    /**
     * Načte aktuální nastavení ze serveru.
     */
    fun loadSettings() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            when (val result = apiRepository.getStatus()) {
                is ApiResult.Success -> {
                    // Pokud máme data, mohli bychom je použít
                    // V praxi bychom měli vlastní endpoint pro getSettings()
                    _error.value = null
                }
                is ApiResult.Error -> {
                    _error.value = mapErrorToUserMessage(result)
                }
            }

            _isLoading.value = false
        }
    }

    /**
     * Uloží nastavení na server.
     *
     * @param startTime Čas spuštění ve formátu HH:mm
     * @param runMinutes Doba běhu v minutách
     * @param feedbackTimeout Timeout zpětné vazby v sekundách
     */
    fun saveSettings(startTime: String, runMinutes: Int, feedbackTimeout: Int) {
        // Validace vstupů
        if (!validateStartTime(startTime)) {
            _error.value = "Chyba: Čas musí být ve formátu HH:mm (00:00 - 23:59)"
            return
        }

        if (runMinutes <= 0 || runMinutes > 1440) {
            _error.value = "Chyba: Doba běhu musí být 1-1440 minut"
            return
        }

        if (feedbackTimeout <= 0 || feedbackTimeout > 300) {
            _error.value = "Chyba: Timeout musí být 1-300 sekund"
            return
        }

        viewModelScope.launch {
            _saving.value = true
            _error.value = null
            _saveSuccess.value = false

            when (val result = apiRepository.updateSettings(startTime, runMinutes, feedbackTimeout)) {
                is ApiResult.Success -> {
                    if (result.data.success) {
                        // Aktualizuj lokální stavy
                        _startTime.value = startTime
                        _runMinutes.value = runMinutes
                        _feedbackTimeout.value = feedbackTimeout
                        _saveSuccess.value = true
                        _error.value = null
                    } else {
                        _error.value = result.data.message ?: "Chyba: Nepodařilo se uložit nastavení"
                    }
                }
                is ApiResult.Error -> {
                    _error.value = mapErrorToUserMessage(result)
                }
            }

            _saving.value = false
        }
    }

    /**
     * Validuje formát času HH:mm
     */
    private fun validateStartTime(time: String): Boolean {
        val regex = Regex("^([0-1][0-9]|2[0-3]):[0-5][0-9]$")
        return regex.matches(time)
    }

    /**
     * Mapuje ApiResult.Error na uživatelsky srozumitelnou zprávu
     */
    private fun mapErrorToUserMessage(error: ApiResult.Error): String {
        return when (error) {
            is ApiResult.Error.Timeout -> {
                "Timeout: ${error.message}"
            }
            is ApiResult.Error.Network -> {
                "Chyba sítě: ${error.message}"
            }
            is ApiResult.Error.JsonParse -> {
                "Chyba formátu odpovědi: ${error.message}"
            }
            is ApiResult.Error.Http -> {
                "Server chyba (${error.code}): ${error.message}"
            }
            is ApiResult.Error.Unknown -> {
                "Neznámá chyba: ${error.message}"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope.cancel() je automaticky zavolán
    }
}

