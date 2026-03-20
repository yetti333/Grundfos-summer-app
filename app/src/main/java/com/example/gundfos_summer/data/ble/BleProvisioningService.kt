package com.example.gundfos_summer.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.gundfos_summer.utils.PreferencesStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

class BleProvisioningService(
    private val context: Context,
    private val callback: ProvisioningCallback,
) {

    interface ProvisioningCallback {
        fun onDevicesFound(devices: List<String>)
        fun onConnected()
        fun onCredentialsSent()
        fun onError(message: String)
    }

    @Suppress("DEPRECATION")
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private val preferencesStorage = PreferencesStorage(context)

    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var scanJob: Job? = null
    private var connectJob: Job? = null
    private var ipReadTimeoutJob: Job? = null
    private var ipReadRetryJob: Job? = null

    /** Unikátní názvy nalezených zařízení (Set zaručuje jedinečnost). */
    private val discoveredDevices = mutableSetOf<String>()

    /** Mapa název → BluetoothDevice pro pozdější připojení bez nutnosti bondování. */
    private val discoveredDeviceMap = mutableMapOf<String, BluetoothDevice>()

    private var ssidToSend: String? = null
    private var passwordToSend: String? = null
    private var confirmSent = false
    private var ipReadAttempt = 0
    private var isReconnecting = false
    
    /** Aktuální stav provisioning procesu */
    private var provisioningState = ProvisioningState.IDLE
    
    /** Název zařízení, na které se zkoušíme připojit (pro reconnect) */
    private var currentDeviceName: String? = null
    /** MAC adresa zařízení pro robustní reconnect i když advert name je null/změněné. */
    private var currentDeviceAddress: String? = null

    enum class ProvisioningState {
        IDLE,                    // Neinicializováno
        SCANNING,                // Skenujeme zařízení
        CONNECTING,              // Připojujeme se
        PROVISIONING,            // Odesílání SSID/PASSWORD/CONFIRM
        WAITING_FOR_RECONNECT,   // Čekáme na reconnect po CONFIRM
        READING_IP,              // Čteme IP adresu
        DONE                     // Provisionging hotov
    }

    /**
     * Spustí BLE skenování a automaticky ho zastaví po [SCAN_TIMEOUT_MS] ms.
     */
    @SuppressLint("MissingPermission")
    fun startScan() {
        if (bluetoothAdapter == null) {
            callback.onError("Bluetooth není k dispozici na zařízení")
            return
        }
        if (!bluetoothAdapter.isEnabled) {
            callback.onError("Bluetooth není aktivován")
            return
        }

        discoveredDevices.clear()
        discoveredDeviceMap.clear()

        bluetoothLeScanner = bluetoothAdapter.bluetoothLeScanner
        if (bluetoothLeScanner == null) {
            callback.onError("BluetoothLeScanner není dostupný")
            return
        }

        val reconnectScan = provisioningState == ProvisioningState.WAITING_FOR_RECONNECT
        if (!reconnectScan) {
            provisioningState = ProvisioningState.SCANNING
        }
        val scanTimeout = if (reconnectScan) RECONNECT_SCAN_TIMEOUT_MS else SCAN_TIMEOUT_MS
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        bluetoothLeScanner?.startScan(null, scanSettings, bleScanCallback)

        scanJob?.cancel()
        scanJob = serviceScope.launch {
            delay(scanTimeout)
            stopScan()
            if (reconnectScan && provisioningState == ProvisioningState.WAITING_FOR_RECONNECT) {
                callback.onError("ESP32 se po restartu nenašlo (${scanTimeout / 1000}s)")
                closeGatt()
            } else if (!reconnectScan && discoveredDevices.isEmpty() && provisioningState == ProvisioningState.SCANNING) {
                callback.onError("Nebyla nalezena žádná zařízení ESP32")
            }
        }
    }

    /**
     * Zastaví probíhající BLE skenování a zruší timeout job.
     */
    @SuppressLint("MissingPermission")
    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        bluetoothLeScanner?.stopScan(bleScanCallback)
        bluetoothLeScanner = null
    }

    /**
     * Připojí se k BLE zařízení s daným názvem.
     */
    @SuppressLint("MissingPermission")
    fun connectToDevice(deviceName: String) {
        stopScan()
        closeGatt()

        if (bluetoothAdapter == null) {
            callback.onError("Bluetooth není k dispozici")
            return
        }
        if (!bluetoothAdapter.isEnabled) {
            callback.onError("Bluetooth není aktivován")
            return
        }

        val device = discoveredDeviceMap[deviceName]
            ?: bluetoothAdapter.bondedDevices?.find { it.name == deviceName }
            ?: run {
                callback.onError("Zařízení '$deviceName' nebylo nalezeno. Spusťte znovu scan.")
                return
            }

        currentDeviceName = deviceName
        currentDeviceAddress = device.address
        Log.d(TAG, "Připojuji se k: $deviceName (${device.address})")
        provisioningState = ProvisioningState.CONNECTING

        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }

        connectJob?.cancel()
        connectJob = serviceScope.launch {
            delay(CONNECT_TIMEOUT_MS)
            Log.w(TAG, "Connection timeout pro '$deviceName'")
            callback.onError("Timeout připojení k '$deviceName' (${CONNECT_TIMEOUT_MS / 1000}s)")
            closeGatt()
        }
    }

    /**
     * Odešle WiFi kredence do zařízení sekvencí zápisů:
     * 1. SSID (string)
     * 2. PASSWORD (string)
     * 3. CONFIRM (byteArrayOf(1)) — signalizuje zařízení, aby změní WiFi
     *
     * Sekvence zápisů je řízena [onCharacteristicWrite] callbackem.
     *
     * @param ssid Název WiFi sítě (nemělo by být prázdné).
     * @param password Heslo WiFi (nemělo by být prázdné).
     */
    @SuppressLint("MissingPermission")
    fun sendCredentials(ssid: String, password: String) {
        Log.d(TAG, "sendCredentials() voláno s SSID='$ssid'")

        // Validace: zařízení musí být připojeno a služby objeveny
        if (bluetoothGatt == null) {
            callback.onError("Zařízení není připojeno — provoďte connectToDevice() nejdřív")
            return
        }

        if (ssid.isBlank() || password.isBlank()) {
            callback.onError("SSID a heslo nesmí být prázdné")
            return
        }

        // Ověř dostupnost provisioning service — pokud není, zařízení není připraveno
        val gattService = bluetoothGatt?.getService(SERVICE_UUID)
        if (gattService == null) {
            callback.onError("Provisioning service není dostupná — zkuste znovu connectToDevice()")
            return
        }

        // Ulož do properties pro použití v onCharacteristicWrite sekvenci
        ssidToSend = ssid
        passwordToSend = password
        confirmSent = false
        provisioningState = ProvisioningState.PROVISIONING

        Log.d(TAG, "Zahajuji zápis: SSID → PASSWORD → CONFIRM")

        // Zahájit sekvenci: zapiš SSID (další dva se zavolají v onCharacteristicWrite callbacku)
        writeCharacteristic(gattService, SSID_UUID, ssid.toByteArray(Charsets.UTF_8))
    }

    /**
     * Ukončí připojení, zastaví scan a uvolní všechny prostředky.
     */
    @SuppressLint("MissingPermission")
    fun disconnect() {
        stopScan()
        closeGatt()
    }

    /**
     * Uzavře GATT spojení a zruší všechny timeouty.
     */
    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        connectJob?.cancel()
        connectJob = null
        ipReadTimeoutJob?.cancel()
        ipReadTimeoutJob = null
        ipReadRetryJob?.cancel()
        ipReadRetryJob = null
        bluetoothGatt?.apply {
            disconnect()
            close()
        }
        bluetoothGatt = null
        ssidToSend = null
        passwordToSend = null
        confirmSent = false
        ipReadAttempt = 0
    }

    /**
     * Zapíše data do charakteristiky.
     */
    @SuppressLint("MissingPermission")
    private fun writeCharacteristic(
        service: BluetoothGattService,
        uuid: UUID,
        data: ByteArray
    ) {
        val characteristic = service.getCharacteristic(uuid)
        if (characteristic == null) {
            callback.onError("Charakteristika $uuid nebyla nalezena")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bluetoothGatt?.writeCharacteristic(characteristic, data, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = data
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            bluetoothGatt?.writeCharacteristic(characteristic)
        }
    }

    /**
     * Čte data z charakteristiky.
     */
    @SuppressLint("MissingPermission")
    private fun readCharacteristic(
        service: BluetoothGattService,
        uuid: UUID
    ) {
        val characteristic = service.getCharacteristic(uuid)
        if (characteristic == null) {
            callback.onError("Charakteristika $uuid nebyla nalezena")
            return
        }

        @Suppress("DEPRECATION")
        bluetoothGatt?.readCharacteristic(characteristic)
    }

    // ============ Callback objekty ============

    private val bleScanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val advertisedName = result.scanRecord?.deviceName ?: result.device.name

            // Pokud čekáme na reconnect, připoj se automaticky
            if (provisioningState == ProvisioningState.WAITING_FOR_RECONNECT) {
                val addressMatch = currentDeviceAddress
                    ?.equals(result.device.address, ignoreCase = true) == true
                val nameMatch = currentDeviceName
                    ?.equals(advertisedName, ignoreCase = true) == true

                if (addressMatch || nameMatch) {
                    val key = currentDeviceName ?: advertisedName ?: result.device.address
                    discoveredDeviceMap[key] = result.device
                    Log.d(TAG, "ESP32 se znovu připojilo (${result.device.address}) — automaticky se připojuji...")
                    connectToDevice(key)
                    return
                }
            }

            val deviceName = advertisedName
                ?.takeIf { it.contains(DEVICE_NAME_FILTER, ignoreCase = true) }
                ?: return

            // Normální scan — přidej do seznamu
            if (discoveredDevices.add(deviceName)) {
                discoveredDeviceMap[deviceName] = result.device
                callback.onDevicesFound(discoveredDevices.toList())
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { onScanResult(0, it) }
        }

        override fun onScanFailed(errorCode: Int) {
            val reason = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED          -> "Scan již běží"
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "Chyba registrace aplikace"
                SCAN_FAILED_FEATURE_UNSUPPORTED      -> "BLE scan není podporován"
                SCAN_FAILED_INTERNAL_ERROR           -> "Interní chyba BLE"
                else                                 -> "Neznámá chyba (kód $errorCode)"
            }
            callback.onError("BLE scan selhal: $reason")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        /**
         * Voláno při změně stavu GATT připojení.
         *
         * POZOR: Tento callback běží na vlákně Binder — UI/ViewModel operace
         * musí být dispatchovány přes [serviceScope] na Main vlákno.
         *
         * @param status Výsledek operace — [BluetoothGatt.GATT_SUCCESS] nebo chybový kód.
         * @param newState Nový stav — [BluetoothProfile.STATE_CONNECTED] / [STATE_DISCONNECTED].
         */
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(TAG, "onConnectionStateChange: status=$status newState=$newState state=$provisioningState")

            val expectedAfterConfirm =
                newState == BluetoothProfile.STATE_DISCONNECTED &&
                        provisioningState == ProvisioningState.PROVISIONING &&
                        confirmSent

            if (expectedAfterConfirm) {
                provisioningState = ProvisioningState.WAITING_FOR_RECONNECT
                Log.d(TAG, "ESP32 restartuje po CONFIRM — čekám na reconnect...")
                startScan()
                return
            }

            // status != GATT_SUCCESS znamená chybu při změně stavu (133 = GATT_ERROR, 8 = timeout)
            if (status != BluetoothGatt.GATT_SUCCESS) {
                val msg = gattStatusMessage(status)
                Log.e(TAG, "GATT chyba: $msg (status=$status)")
                serviceScope.launch { callback.onError("Chyba GATT připojení: $msg") }
                closeGatt()
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "GATT připojeno — žádám MTU ${MTU_SIZE}")
                    connectJob?.cancel()   // Zruš connection timeout

                    // Vyžádej větší MTU pro rychlejší přenos charakteristik (max 512 B)
                    // Po odpovědi onMtuChanged() zahájíme service discovery
                    gatt.requestMtu(MTU_SIZE)
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "GATT odpojeno (state=$provisioningState)")


                    // Jinak hlásíme chybu
                    if (provisioningState != ProvisioningState.DONE) {
                        serviceScope.launch { callback.onError("Zařízení se neočekávaně odpojilo") }
                    }
                    closeGatt()
                }
            }
        }

        /**
         * Voláno po dokončení MTU negotiation.
         * Bez ohledu na výsledek zahájíme GATT service discovery.
         */
        @SuppressLint("MissingPermission")
        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            Log.d(TAG, "MTU změněno na $mtu (status=$status)")
            // Spusť service discovery přímo na GATT callbacku (není třeba přepínat vlákno)
            val started = gatt.discoverServices()
            if (!started) {
                serviceScope.launch { callback.onError("Nepodařilo se spustit service discovery") }
                closeGatt()
            }
        }

        /**
         * Voláno po dokončení GATT service discovery.
         * Pokud jsou služby dostupné, hlásíme [ProvisioningCallback.onConnected].
         */
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            Log.d(TAG, "onServicesDiscovered: status=$status state=$provisioningState")

            if (status != BluetoothGatt.GATT_SUCCESS) {
                serviceScope.launch {
                    callback.onError("Service discovery selhalo (kód $status)")
                }
                closeGatt()
                return
            }

            // Zkontroluj, zda je dostupná požadovaná provisioning service
            val provisioningService = gatt.getService(SERVICE_UUID)
            if (provisioningService == null) {
                serviceScope.launch {
                    callback.onError("ESP32 provisioning service (UUID $SERVICE_UUID) nebyla nalezena")
                }
                closeGatt()
                return
            }

            Log.d(TAG, "Provisioning service nalezena")

            // Pokud čekáme na čtení IP (po reconnectu), přečti ji
            if (isReconnecting) {
                provisioningState = ProvisioningState.READING_IP
                ipReadAttempt = 1
                Log.d(TAG, "Čtu IP adresu z ESP32...")
                readCharacteristic(provisioningService, IP_ADDRESS_UUID)

                // Timeout pro čtení IP
                ipReadTimeoutJob?.cancel()
                ipReadTimeoutJob = serviceScope.launch {
                    delay(IP_READ_TIMEOUT_MS)
                    Log.w(TAG, "Timeout čtení IP adresy")
                    callback.onError("Timeout čtení IP adresy (${IP_READ_TIMEOUT_MS / 1000}s)")
                    closeGatt()
                }
                return
            }

            // Normální flow — prvotní připojení
            serviceScope.launch { callback.onConnected() }

            val ssid = ssidToSend
            val pass = passwordToSend
            if (ssid != null && pass != null) {
                serviceScope.launch { sendCredentials(ssid, pass) }
            }
        }

        /**
         * Voláno po dokončení zápisu charakteristiky.
         * Řídí sekvenci: SSID → PASSWORD → CONFIRM.
         */
        @SuppressLint("MissingPermission")
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            Log.d(TAG, "onCharacteristicWrite uuid=${characteristic.uuid} status=$status")

            if (status != BluetoothGatt.GATT_SUCCESS) {
                serviceScope.launch {
                    callback.onError("Zápis charakteristiky ${characteristic.uuid} selhal (kód $status)")
                }
                return
            }

            val service = gatt.getService(SERVICE_UUID) ?: run {
                serviceScope.launch { callback.onError("Provisioning service se ztratila při zápisu") }
                return
            }

            when (characteristic.uuid) {
                SSID_UUID     -> writeCharacteristic(service, PASSWORD_UUID, passwordToSend!!.toByteArray(Charsets.UTF_8))
                PASSWORD_UUID -> writeCharacteristic(service, CONFIRM_UUID, CONFIRM_PAYLOAD)
                CONFIRM_UUID  -> {
                    confirmSent = true
                    Log.d(TAG, "CONFIRM odeslán — čekám na reconnect ESP32...")
                    // Stav se změní na WAITING_FOR_RECONNECT v onConnectionStateChange
                }
            }
        }

        /**
         * Voláno po dokončení čtení charakteristiky.
         * Používáno pro čtení IP adresy po reconnectu.
         */
        @SuppressLint("MissingPermission")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            Log.d(TAG, "onCharacteristicRead uuid=${characteristic.uuid} status=$status")

            if (status != BluetoothGatt.GATT_SUCCESS) {
                serviceScope.launch {
                    callback.onError("Čtení charakteristiky ${characteristic.uuid} selhalo (kód $status)")
                }
                return
            }

            if (characteristic.uuid == IP_ADDRESS_UUID) {
                @Suppress("DEPRECATION")
                val ipAddress = characteristic.value?.let { String(it, Charsets.UTF_8) } ?: ""

                if (ipAddress.isNotBlank()) {
                    ipReadTimeoutJob?.cancel()
                    ipReadTimeoutJob = null
                    ipReadRetryJob?.cancel()
                    ipReadRetryJob = null

                    Log.d(TAG, "IP adresa přijata: $ipAddress")

                    // Ulož IP do SharedPreferences
                    preferencesStorage.putString(KEY_ESP32_IP, ipAddress)

                    provisioningState = ProvisioningState.DONE
                    serviceScope.launch { callback.onCredentialsSent() }
                } else {
                    if (provisioningState == ProvisioningState.READING_IP && ipReadAttempt < MAX_IP_READ_ATTEMPTS) {
                        ipReadAttempt += 1
                        Log.d(TAG, "IP je zatím prázdná — opakuji čtení (pokus $ipReadAttempt/$MAX_IP_READ_ATTEMPTS)")

                        ipReadRetryJob?.cancel()
                        ipReadRetryJob = serviceScope.launch {
                            delay(IP_READ_RETRY_INTERVAL_MS)
                            val activeGatt = bluetoothGatt
                            if (activeGatt != null && provisioningState == ProvisioningState.READING_IP) {
                                val provisioningService = activeGatt.getService(SERVICE_UUID)
                                if (provisioningService != null) {
                                    readCharacteristic(provisioningService, IP_ADDRESS_UUID)
                                }
                            }
                        }
                    } else {
                        serviceScope.launch {
                            callback.onError("IP adresa je prázdná — zařízení možná není připojeno k WiFi")
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "BleProvisioningService"

        const val DEVICE_NAME_FILTER  = "ESP32"
        const val SCAN_TIMEOUT_MS     = 5_000L
        const val RECONNECT_SCAN_TIMEOUT_MS = 20_000L
        const val CONNECT_TIMEOUT_MS  = 10_000L
        const val IP_READ_TIMEOUT_MS  = 25_000L
        const val IP_READ_RETRY_INTERVAL_MS = 2_000L
        const val MAX_IP_READ_ATTEMPTS = 10
        const val MTU_SIZE            = 512

        /** Payload odeslaný do CONFIRM_UUID pro potvrzení přijetí přihlašovacích údajů. */
        val CONFIRM_PAYLOAD: ByteArray = byteArrayOf(1)
        
        const val KEY_ESP32_IP = "esp32_ip"

        val SERVICE_UUID: UUID      = UUID.fromString("00001234-0000-1000-8000-00805f9b34fb")
        val SSID_UUID: UUID         = UUID.fromString("00001235-0000-1000-8000-00805f9b34fb")
        val PASSWORD_UUID: UUID     = UUID.fromString("00001236-0000-1000-8000-00805f9b34fb")
        val CONFIRM_UUID: UUID      = UUID.fromString("00001237-0000-1000-8000-00805f9b34fb")
        val IP_ADDRESS_UUID: UUID   = UUID.fromString("00001238-0000-1000-8000-00805f9b34fb")

        /**
         * Převede GATT status kód na čitelnou zprávu.
         * Nejčastější kódy: 0 = SUCCESS, 8 = timeout, 19 = peer disconnect,
         * 133 = GATT_ERROR (generic), 257 = handle out of range.
         */
        fun gattStatusMessage(status: Int): String = when (status) {
            0    -> "OK"
            8    -> "Připojení vypršelo (GATT timeout)"
            19   -> "Zařízení odpojilo spojení"
            22   -> "Chyba parametrů připojení"
            133  -> "Obecná GATT chyba (zkuste scan znovu)"
            257  -> "Neplatný handle charakteristiky"
            else -> "Neznámý GATT kód $status"
        }
    }
}
