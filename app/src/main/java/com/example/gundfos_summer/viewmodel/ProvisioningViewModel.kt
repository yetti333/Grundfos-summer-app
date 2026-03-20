package com.example.gundfos_summer.viewmodel

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.gundfos_summer.data.ble.BleProvisioningService
import com.example.gundfos_summer.utils.AppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProvisioningViewModel(context: Context, private val appState: AppState = AppState(context)) : ViewModel() {

    private val _devices = MutableStateFlow<List<String>>(emptyList())
    val devices: StateFlow<List<String>> = _devices.asStateFlow()

    private val _provisioningStatus = MutableStateFlow("Idle")
    val provisioningStatus: StateFlow<String> = _provisioningStatus.asStateFlow()

    val ssid: MutableState<String> = mutableStateOf("")
    val password: MutableState<String> = mutableStateOf("")

    private val bleProvisioningService = BleProvisioningService(
        context = context,
        callback = object : BleProvisioningService.ProvisioningCallback {
            override fun onDevicesFound(devices: List<String>) {
                _devices.value = devices
                _provisioningStatus.value = "Devices found: ${devices.size}"
            }

            override fun onConnected() {
                _provisioningStatus.value = "Connected"
            }

            override fun onCredentialsSent() {
                _provisioningStatus.value = "Credentials sent"
                // Ulož provisioning, nastav ESP32 jako ready → AppNavHost automaticky přejde na Dashboard
                appState.setEsp32Ready()
            }

            override fun onError(message: String) {
                _provisioningStatus.value = "Error: $message"
            }
        }
    )

    fun scanDevices() {
        _provisioningStatus.value = "Scanning for ${BleProvisioningService.DEVICE_NAME_FILTER} devices..."
        bleProvisioningService.startScan()
    }

    fun connectToDevice(name: String) {
        if (name.isBlank()) {
            _provisioningStatus.value = "Error: Device name is empty"
            return
        }

        _provisioningStatus.value = "Connecting to $name..."
        bleProvisioningService.connectToDevice(name)
    }

    fun sendCredentials(ssid: String, password: String) {
        this.ssid.value = ssid
        this.password.value = password

        if (ssid.isBlank() || password.isBlank()) {
            _provisioningStatus.value = "Error: SSID or password is empty"
            return
        }

        _provisioningStatus.value = "Sending credentials..."
        bleProvisioningService.sendCredentials(ssid = ssid, password = password)
    }

    override fun onCleared() {
        bleProvisioningService.stopScan()
        bleProvisioningService.disconnect()
        super.onCleared()
    }
}

