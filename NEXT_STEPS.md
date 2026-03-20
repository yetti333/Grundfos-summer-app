# Další Kroky & Debugging Guide

## Ověření & Testing

### 1. Compile & Build Ověření
```bash
cd C:\Users\Martin\AndroidStudioProjects\Gundfossummer
.\gradlew build          # Kompiluj projekt
.\gradlew assembleDebug  # Vytvoř Debug APK
```

Status: ✅ **Úspěšně kompilováno**

### 2. Provisioning Flow Test

**Scénář**: Aplikace spustí provisioning pokud `provisioning_done` je false

1. **Očistit SharedPreferences** (First Run)
   - Aplikace spustí ProvisioningScreen
   - User vybere ESP32 zařízení
   - User zadá WiFi SSID a heslo
   - User klikne "Odeslat do ESP32"
   
2. **BLE Komunikace**
   - BleProvisioningService spustí sken
   - Najde ESP32 zařízení
   - Připojí se přes GATT
   - Pošle SSID + heslo jako charakteristiku
   - ESP32 potvrdi `onCredentialsSent()` callback
   
3. **AppState Update**
   - ProvisioningViewModel detekuje `onCredentialsSent()`
   - Volá `appState.setProvisioningDone()`
   - AppState uloží do SharedPreferences
   - StateFlow notifikuje AppNavHost
   
4. **Navigation**
   - AppNavHost automaticky naviguje na Dashboard
   - ProvisioningScreen se odstraní z back stacku

**Debugging**:
```kotlin
// V ProvisioningViewModel
Log.d("BLE_PROV", "Callback onCredentialsSent called")

// V AppState
fun setProvisioningDone() {
    Log.d("APPSTATE", "setProvisioningDone() - uloží do SharedPreferences")
    preferencesStorage.putBoolean(KEY_PROVISIONING_DONE, true)
    _provisioningDone.value = true
}
```

### 3. Dashboard → API Integration Test

**Scénář**: Dashboard načítal status z ESP32 API

1. **Komunikace Ověření**
   - Aplikace spustí DashboardScreen
   - DashboardViewModel spustí `refreshStatus()` v init{}
   - ApiRepository zavolá `apiService.getStatus()`
   - Retrofit pošle GET /status na 192.168.1.100:8080
   
2. **Expect Status Response**
   ```json
   {
     "mode": "AUTO|MANUAL",
     "pumpRunning": true|false,
     "feedback": 0-100,
     "feedbackStable": true|false,
     "firmwareVersion": "1.0.0",
     "errors": {
       "wifi": false,
       "time": false,
       "pump": false
     }
   }
   ```

3. **Chyba Ověření**
   - Pokud API nedostupné → ApiResult.Error.Network
   - ErrorHandler mapuje na: "Chyba sítě: ..."
   - DashboardScreen zobrazí error zprávu

**Debugging**:
```kotlin
// V DashboardViewModel
fun refreshStatus() {
    viewModelScope.launch {
        _isLoading.value = true
        when (val result = apiRepository.getStatus()) {
            is ApiResult.Success -> {
                Log.d("DASHBOARD", "Status: ${result.data}")
                _deviceStatus.value = result.data
            }
            is ApiResult.Error -> {
                Log.e("DASHBOARD", "Error: ${mapErrorToUserMessage(result)}")
                _error.value = mapErrorToUserMessage(result)
            }
        }
        _isLoading.value = false
    }
}
```

### 4. Manual Screen → Pump Control Test

**Scénář**: Manual screen spustí/zastaví pumpu

1. **Vyžadované Endpointy**
   - POST /pump/start (body: {"bypass": true/false})
   - POST /pump/stop
   - GET /status (pro refresh)

2. **Expected Flow**
   - User klikne "START"
   - ManualViewModel volá `apiRepository.startPump(bypass)`
   - API vrátí PumpResponse s success=true
   - pumpRunning StateFlow změní na true
   - Screen zobrazí "BĚŽÍ" status

3. **Error Handling**
   - Pokud timeout → "Timeout: ..."
   - Pokud chyba API → "Server chyba (500): ..."

**Debugging**:
```kotlin
// V ManualViewModel
fun startPump(bypass: Boolean) {
    viewModelScope.launch {
        _isLoading.value = true
        when (val result = apiRepository.startPump(bypass)) {
            is ApiResult.Success -> {
                Log.d("MANUAL", "Pump started: ${result.data}")
                _pumpRunning.value = result.data.pumpRunning ?: true
            }
            is ApiResult.Error -> {
                Log.e("MANUAL", "Error: ${mapErrorToUserMessage(result)}")
                _error.value = mapErrorToUserMessage(result)
            }
        }
        _isLoading.value = false
    }
}
```

### 5. Settings Screen → Configuration Test

**Scénář**: Settings screen ukládá nastavení

1. **Expected Endpoint**
   - POST /settings
   - Body: 
   ```json
   {
     "startTime": "08:00",
     "runMinutes": 30,
     "feedbackTimeout": 10
   }
   ```

2. **Validace**
   - Čas formát: HH:mm (00:00 - 23:59)
   - Minuty: 1-1440
   - Timeout: 1-300 sekund
   - SettingsViewModel validuje před odesláním

3. **Response Expect**
   ```json
   {
     "success": true,
     "message": "Settings saved successfully"
   }
   ```

**Debugging**:
```kotlin
// V SettingsViewModel
fun saveSettings(startTime: String, runMinutes: Int, feedbackTimeout: Int) {
    if (!validateStartTime(startTime)) {
        _error.value = "Chyba: Čas musí být ve formátu HH:mm"
        return
    }
    
    viewModelScope.launch {
        _saving.value = true
        when (val result = apiRepository.updateSettings(startTime, runMinutes, feedbackTimeout)) {
            is ApiResult.Success -> {
                Log.d("SETTINGS", "Saved: $startTime, $runMinutes, $feedbackTimeout")
                _saveSuccess.value = true
            }
            is ApiResult.Error -> {
                Log.e("SETTINGS", "Error: ${mapErrorToUserMessage(result)}")
                _error.value = mapErrorToUserMessage(result)
            }
        }
        _saving.value = false
    }
}
```

### 6. Diagnostics Screen → History Test

**Scénário**: Diagnostics screen sbírá error historii

1. **Data Processing**
   - DiagnosticsViewModel volá `apiRepository.getStatus()`
   - Detekuje error flags (wifi, time, pump)
   - Konvertuje na ErrorRecord objekty
   - Přidá do errorHistory (max 100 záznamů)
   - Přidá feedback do pulseHistory (max 60 vzorků)

2. **Expected Response**
   ```json
   {
     "status": "OK",
     "errors": {
       "wifi": false,
       "time": true,     // Pokud chyba času
       "pump": false
     },
     "feedback": 45,
     "firmwareVersion": "1.0.0"
   }
   ```

3. **UI Display**
   - ErrorRecord seznam se timestamps
   - Pulzní graf z historických dat
   - Firmware verze ze status response

**Debugging**:
```kotlin
// V DiagnosticsViewModel
fun loadDiagnostics() {
    viewModelScope.launch {
        _isLoading.value = true
        when (val result = apiRepository.getStatus()) {
            is ApiResult.Success -> {
                val status = result.data
                val now = System.currentTimeMillis()
                
                // Konvertuj error flags na ErrorRecords
                val records = buildList {
                    if (status.errors.wifi) {
                        add(ErrorRecord(timestamp = now, type = "WIFI", message = "..."))
                    }
                    if (status.errors.time) {
                        add(ErrorRecord(timestamp = now, type = "TIME", message = "..."))
                    }
                }
                
                Log.d("DIAG", "Error records: ${records.size}")
                _errorHistory.value = (records + _errorHistory.value).take(100)
                _pulseHistory.value = (listOf(status.feedback) + _pulseHistory.value).take(60)
            }
        }
        _isLoading.value = false
    }
}
```

## Common Issues & Solutions

### Issue 1: "Cannot find symbol" - AppState/PreferencesStorage

**Příčina**: Import chybí

**Řešení**: Přidej imports:
```kotlin
import com.example.gundfos_summer.utils.AppState
import com.example.gundfos_summer.utils.PreferencesStorage
```

### Issue 2: Provisioning Flag se neurůčuje

**Příčina**: AppState nejsou sdíleny

**Řešení**: Zajisti, že AppState je stejná instance:
```kotlin
// MainActivity
val appState = AppState(applicationContext)
val provisioningViewModel = ProvisioningViewModel(this, appState)
AppNavHost(appState = appState, ...)
```

### Issue 3: API timeout/Network errors

**Příčina**: Nesprávná IP adresa nebo firewall blokuje port 8080

**Řešení**:
1. Ověř ESP32 IP adresu
2. Ověř, že port 8080 je otevřen
3. Ověř, že Android a ESP32 jsou ve stejné WiFi síti

**Debug**: Povolit HttpLoggingInterceptor v ApiClient
```kotlin
val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.BODY  // Vidíš request/response
}
```

### Issue 4: BLE scanning nenalezne zařízení

**Příčina**: Chybí BLE permissions nebo Bluetooth není zapnutý

**Řešení**:
1. Ověř permissions v AndroidManifest.xml
2. Ověř, že Bluetooth je zapnutý na telefonu
3. Ověř, že ESP32 vysílá BLE advertisement
4. Debug: Aktivuj logování v BleProvisioningService

## Production Checklist

- [ ] Změň BASE_URL na správnou IP adresu ESP32
- [ ] Ověř všechny API endpointy v ESP32 firmwaru
- [ ] Test Provisioning flow na fyzickém zařízení
- [ ] Test API komunikace s reálným ESP32
- [ ] Ověř BLE skenování a připojení
- [ ] Zkontroluj error messages jsou user-friendly
- [ ] Ověř periodické refreshe (2s interval)
- [ ] Test navigace mezi všemi obrazovkami
- [ ] Ověř AppState persistence po restart aplikace
- [ ] Load test s více API požadavky

## Deployment

```bash
# Debug APK
.\gradlew assembleDebug

# Release APK
.\gradlew assembleRelease

# Run na emulátoru
.\gradlew installDebug
adb shell am start -n com.example.gundfos_summer/.MainActivity
```

## Monitoring & Logs

```bash
# Real-time logování
adb logcat | grep -E "DASHBOARD|MANUAL|SETTINGS|DIAG|BLE_PROV|APPSTATE|API"

# Filtruj po konkrétní komponenítě
adb logcat | grep "DASHBOARD"
adb logcat | grep "BLE_PROV"
adb logcat | grep "API"
```

## Kontakt

Pro otázky či issues - viděj ARCHITECTURE.md a INTEGRATION_SUMMARY.md

