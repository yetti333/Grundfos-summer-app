package com.example.gundfos_summer.data.models

import com.google.gson.annotations.SerializedName

// Odpověď ze GET /status
data class DeviceStatus(
    @SerializedName("mode")
    val mode: String,
    @SerializedName("pumpRunning")
    val pumpRunning: Boolean,
    @SerializedName("feedback")
    val feedback: Int,
    @SerializedName("feedbackStable")
    val feedbackStable: Boolean,
    @SerializedName("errors")
    val errors: ErrorInfo,
    @SerializedName("firmwareVersion")
    val firmwareVersion: String? = null
)

// Chyby ze zařízení
data class ErrorInfo(
    @SerializedName("wifi")
    val wifi: Boolean,
    @SerializedName("time")
    val time: Boolean,
    @SerializedName("pump")
    val pump: Boolean
)

// Požadavek na POST /mode
data class ModeRequest(
    @SerializedName("mode")
    val mode: String
)

// Odpověď na POST /mode
data class ModeResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("mode")
    val mode: String?
)

// Odpověď na POST /pump/start a /pump/stop
data class PumpResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("pumpRunning")
    val pumpRunning: Boolean?
)

// Požadavek na POST /pump/start
data class PumpStartRequest(
    @SerializedName("bypass")
    val bypass: Boolean
)

// Požadavek na POST /settings
data class SettingsRequest(
    @SerializedName("startTime")
    val startTime: String,
    @SerializedName("runMinutes")
    val runMinutes: Int,
    @SerializedName("feedbackTimeout")
    val feedbackTimeout: Int
)

// Odpověď na POST /settings
data class SettingsResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String?
)

// Záznam o chybě pro diagnostiku
data class ErrorRecord(
    val timestamp: Long,
    val type: String,
    val message: String
)
