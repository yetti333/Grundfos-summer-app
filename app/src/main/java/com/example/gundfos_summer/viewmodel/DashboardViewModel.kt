package com.example.gundfos_summer.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gundfos_summer.data.models.DeviceStatus
import com.example.gundfos_summer.data.network.ApiResult
import com.example.gundfos_summer.data.repository.ApiRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DashboardViewModel(context: Context) : ViewModel() {

    private val apiRepository = ApiRepository(context.applicationContext)

    // StateFlow pro aktuální stav zařízení
    private val _deviceStatus = MutableStateFlow<DeviceStatus?>(null)
    val deviceStatus: StateFlow<DeviceStatus?> = _deviceStatus.asStateFlow()

    // StateFlow pro loading stav
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow pro chybové zprávy
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        // Ihned načíst první status
        refreshStatus()
        // Spustit periodické aktualizace každé 2 sekundy
        startPeriodicRefresh()
    }

    /**
     * Spustí periodické aktualizace stavu každé 2 sekundy.
     * Po prvním refreshStatus() v init{}, pak refresh → delay cyklus.
     */
    private fun startPeriodicRefresh() {
        viewModelScope.launch {
            while (isActive) {
                refreshStatus()
                delay(2000)
            }
        }
    }

    /**
     * Obnoví stav zařízení z API.
     */
    fun refreshStatus() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            when (val result = apiRepository.getStatus()) {
                is ApiResult.Success -> {
                    _deviceStatus.value = result.data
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
     * Přepne režim zařízení.
     * Pokud je aktuální režim AUTO, přepne na MANUAL a naopak.
     */
    fun switchMode() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val currentMode = _deviceStatus.value?.mode ?: "AUTO"
            val newMode = if (currentMode == "AUTO") "MANUAL" else "AUTO"

            when (val result = apiRepository.setMode(newMode)) {
                is ApiResult.Success -> {
                    if (result.data.success) {
                        _deviceStatus.value = _deviceStatus.value?.copy(mode = newMode)
                        _error.value = null
                    } else {
                        _error.value = "Chyba: Nepodařilo se změnit režim"
                    }
                }
                is ApiResult.Error -> {
                    _error.value = mapErrorToUserMessage(result)
                }
            }

            _isLoading.value = false
        }
    }

    /**
     * Spustí pumpu.
     *
     * @param bypass Obejít normální časový plán
     */
    fun startPump(bypass: Boolean) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            when (val result = apiRepository.startPump(bypass)) {
                is ApiResult.Success -> {
                    if (result.data.success) {
                        _deviceStatus.value = _deviceStatus.value?.copy(
                            pumpRunning = result.data.pumpRunning ?: true
                        )
                        _error.value = null
                    } else {
                        _error.value = "Chyba: Nepodařilo se spustit pumpu"
                    }
                }
                is ApiResult.Error -> {
                    _error.value = mapErrorToUserMessage(result)
                }
            }

            _isLoading.value = false
        }
    }

    /**
     * Zastaví pumpu.
     */
    fun stopPump() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            when (val result = apiRepository.stopPump()) {
                is ApiResult.Success -> {
                    if (result.data.success) {
                        _deviceStatus.value = _deviceStatus.value?.copy(
                            pumpRunning = result.data.pumpRunning ?: false
                        )
                        _error.value = null
                    } else {
                        _error.value = "Chyba: Nepodařilo se zastavit pumpu"
                    }
                }
                is ApiResult.Error -> {
                    _error.value = mapErrorToUserMessage(result)
                }
            }

            _isLoading.value = false
        }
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
                "Chyba síti: ${error.message}"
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

