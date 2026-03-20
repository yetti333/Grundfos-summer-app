package com.example.gundfos_summer.data.repository

import android.content.Context
import android.util.Log
import com.example.gundfos_summer.data.api.ApiClient
import com.example.gundfos_summer.data.api.ApiService
import com.example.gundfos_summer.data.models.DeviceStatus
import com.example.gundfos_summer.data.models.ModeRequest
import com.example.gundfos_summer.data.models.ModeResponse
import com.example.gundfos_summer.data.models.PumpResponse
import com.example.gundfos_summer.data.models.PumpStartRequest
import com.example.gundfos_summer.data.models.SettingsRequest
import com.example.gundfos_summer.data.models.SettingsResponse
import com.example.gundfos_summer.data.network.ApiResult
import com.example.gundfos_summer.data.network.ErrorHandler
import com.example.gundfos_summer.utils.PreferencesStorage

class ApiRepository(context: Context) {

    private val preferencesStorage = PreferencesStorage(context.applicationContext)

    private fun apiService(): ApiService {
        val esp32Ip = preferencesStorage.getString(KEY_ESP32_IP, "").trim()
        Log.d(TAG, "Načtená IP ESP32 z preferences: '$esp32Ip'")

        require(esp32Ip.isNotBlank()) {
            "ESP32 IP není uložená. Dokončete provisioning znovu."
        }

        return ApiClient.createApiService("http://$esp32Ip:$ESP32_PORT/")
    }

    /**
     * Získá aktuální stav zařízení.
     *
     * @return ApiResult s DeviceStatus nebo Error
     */
    suspend fun getStatus(): ApiResult<DeviceStatus> {
        return ErrorHandler.safeCall {
            apiService().getStatus()
        }
    }

    /**
     * Nastaví režim zařízení.
     *
     * @param mode Režim (např. "AUTO", "MANUAL")
     * @return ApiResult s ModeResponse nebo Error
     */
    suspend fun setMode(mode: String): ApiResult<ModeResponse> {
        return ErrorHandler.safeCall {
            apiService().setMode(ModeRequest(mode = mode))
        }
    }

    /**
     * Spustí pumpu.
     *
     * @param bypass Obejít normální časový plán
     * @return ApiResult s PumpResponse nebo Error
     */
    suspend fun startPump(bypass: Boolean): ApiResult<PumpResponse> {
        return ErrorHandler.safeCall {
            val request = PumpStartRequest(bypass = bypass)
            apiService().startPump(request)
        }
    }

    /**
     * Zastaví pumpu.
     *
     * @return ApiResult s PumpResponse nebo Error
     */
    suspend fun stopPump(): ApiResult<PumpResponse> {
        return ErrorHandler.safeCall {
            apiService().stopPump()
        }
    }

    /**
     * Aktualizuje nastavení zařízení.
     *
     * @param startTime Čas spuštění (formát: HH:mm)
     * @param runMinutes Doba běhu v minutách
     * @param feedbackTimeout Timeout pro zpětnou vazbu v sekundách
     * @return ApiResult s SettingsResponse nebo Error
     */
    suspend fun updateSettings(
        startTime: String,
        runMinutes: Int,
        feedbackTimeout: Int
    ): ApiResult<SettingsResponse> {
        return ErrorHandler.safeCall {
            val request = SettingsRequest(
                startTime = startTime,
                runMinutes = runMinutes,
                feedbackTimeout = feedbackTimeout
            )
            apiService().updateSettings(request)
        }
    }

    companion object {
        private const val TAG = "ApiRepository"
        private const val KEY_ESP32_IP = "esp32_ip"
        private const val ESP32_PORT = 80
    }
}

