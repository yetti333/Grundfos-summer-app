package com.example.gundfos_summer.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gundfos_summer.data.network.ApiResult
import com.example.gundfos_summer.data.repository.ApiRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ManualViewModel(context: Context) : ViewModel() {

    private val apiRepository = ApiRepository(context.applicationContext)

    // StateFlow pro stav pumpy
    private val _pumpRunning = MutableStateFlow(false)
    val pumpRunning: StateFlow<Boolean> = _pumpRunning.asStateFlow()

    // StateFlow pro bypass flaga
    private val _bypass = MutableStateFlow(false)
    val bypass: StateFlow<Boolean> = _bypass.asStateFlow()

    // StateFlow pro zpětnou vazbu (feedback)
    private val _feedback = MutableStateFlow(0)
    val feedback: StateFlow<Int> = _feedback.asStateFlow()

    // StateFlow pro stabilitu zpětné vazby
    private val _feedbackStable = MutableStateFlow(false)
    val feedbackStable: StateFlow<Boolean> = _feedbackStable.asStateFlow()

    // StateFlow pro loading stav
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow pro chybové zprávy
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        // Spustit periodické aktualizace stavu
        startPeriodicRefresh()
        // Ihned načíst první status
        refreshStatus()
    }

    /**
     * Spustí periodické aktualizace stavu každé 2 sekundy.
     */
    private fun startPeriodicRefresh() {
        viewModelScope.launch {
            while (isActive) {
                delay(2000) // Čekej 2 sekundy
                refreshStatus()
            }
        }
    }

    /**
     * Obnoví stav pumpy z API.
     */
    fun refreshStatus() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            when (val result = apiRepository.getStatus()) {
                is ApiResult.Success -> {
                    val status = result.data
                    _pumpRunning.value = status.pumpRunning
                    _feedback.value = status.feedback
                    _feedbackStable.value = status.feedbackStable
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
     * Spustí pumpu.
     *
     * @param bypass Obejít normální časový plán
     */
    fun startPump(bypass: Boolean) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _bypass.value = bypass

            when (val result = apiRepository.startPump(bypass)) {
                is ApiResult.Success -> {
                    if (result.data.success) {
                        _pumpRunning.value = result.data.pumpRunning ?: true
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
            _bypass.value = false

            when (val result = apiRepository.stopPump()) {
                is ApiResult.Success -> {
                    if (result.data.success) {
                        _pumpRunning.value = result.data.pumpRunning ?: false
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

