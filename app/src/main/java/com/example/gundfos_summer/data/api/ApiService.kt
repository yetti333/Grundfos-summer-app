package com.example.gundfos_summer.data.api

import com.example.gundfos_summer.data.models.DeviceStatus
import com.example.gundfos_summer.data.models.ModeRequest
import com.example.gundfos_summer.data.models.ModeResponse
import com.example.gundfos_summer.data.models.PumpResponse
import com.example.gundfos_summer.data.models.PumpStartRequest
import com.example.gundfos_summer.data.models.SettingsRequest
import com.example.gundfos_summer.data.models.SettingsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ApiService {

    /**
     * Získá aktuální stav zařízení.
     * GET /status
     */
    @GET("/status")
    suspend fun getStatus(): DeviceStatus

    /**
     * Nastaví režim zařízení.
     * POST /mode
     */
    @POST("/mode")
    suspend fun setMode(@Body request: ModeRequest): ModeResponse

    /**
     * Spustí pumpu s bypass možností.
     * POST /pump/start
     */
    @POST("/pump/start")
    suspend fun startPump(@Body request: PumpStartRequest): PumpResponse

    /**
     * Zastaví pumpu.
     * POST /pump/stop
     */
    @POST("/pump/stop")
    suspend fun stopPump(): PumpResponse

    /**
     * Aktualizuje nastavení zařízení.
     * POST /settings
     */
    @POST("/settings")
    suspend fun updateSettings(@Body request: SettingsRequest): SettingsResponse
}

