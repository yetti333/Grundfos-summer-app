# Architektura aplikace Gundfos Summer

## Přehled
Aplikace je strukturována podle MVVM (Model-View-ViewModel) architektuře s centralizovaným stavem přes `AppState`.

## Tok dat

### 1. Provisioning → Dashboard
```
MainActivity.onCreate()
  ├─ AppState(context) - inicializuje provisioning příznak ze SharedPreferences
  ├─ ProvisioningViewModel(context, appState)
  └─ AppNavHost se startDestination podle appState.provisioningDone
  
ProvisioningScreen
  ├─ BLE Scanning → BleProvisioningService
  ├─ Device selection → BleProvisioningService.connectToDevice()
  ├─ Credentials upload → BleProvisioningService.sendCredentials()
  └─ onProvisioningDone() callback
    ├─ appState.setProvisioningDone() - uloží do SharedPreferences
    └─ navController.navigate(Dashboard) - přesměruje na Dashboard
```

### 2. Dashboard → Manual/Settings/Diagnostics
```
DashboardScreen (viewModel: DashboardViewModel)
  ├─ REST API → ApiRepository.getStatus()
  ├─ Real-time updates každé 2 sekundy
  └─ Navigation callbacks:
    ├─ onNavigateToManual()
    ├─ onNavigateToSettings()
    └─ onNavigateToDiagnostics()
```

### 3. BLE Provisioning Flow
```
ProvisioningViewModel
  ├─ BleProvisioningService
  │  ├─ startScan() - vyhledává ESP32 zařízení
  │  ├─ connectToDevice(name) - připojuje se k BLE zařízení
  │  ├─ sendCredentials(ssid, password) - odesílá WiFi credentials
  │  └─ Callbacks:
  │     ├─ onDevicesFound()
  │     ├─ onConnected()
  │     ├─ onCredentialsSent() → appState.setProvisioningDone()
  │     └─ onError()
  └─ SharedPreferences (via PreferencesStorage)
```

### 4. REST API Integration
```
All ViewModels → ApiRepository → ApiClient (Retrofit)

ApiClient Setup:
  ├─ BASE_URL: http://192.168.1.100:8080/
  ├─ Interceptor: HttpLoggingInterceptor
  └─ Timeouts: 15 seconds

ApiService Endpoints:
  ├─ GET  /status                  → DashboardViewModel, ManualViewModel, DiagnosticsViewModel
  ├─ POST /mode                    → DashboardViewModel
  ├─ POST /pump/start              → DashboardViewModel, ManualViewModel
  ├─ POST /pump/stop               → DashboardViewModel, ManualViewModel
  └─ POST /settings                → SettingsViewModel

Error Handling:
  └─ ErrorHandler.safeCall()
     ├─ Timeout errors
     ├─ Network errors
     ├─ JSON parsing errors
     ├─ HTTP errors (4xx, 5xx)
     └─ Unknown errors
```

## Dependency Injection

### ViewModels s AppState

1. **ProvisioningViewModel**
   ```kotlin
   ProvisioningViewModel(context: Context, appState: AppState = AppState(context))
   ```
   - Používá: BleProvisioningService, AppState
   - Volá: appState.setProvisioningDone() po úspěšném provisioningu

2. **DashboardViewModel**
   ```kotlin
   DashboardViewModel(context: Context?, appState: AppState?)
   ```
   - Používá: ApiRepository
   - Volá: getStatus(), setMode(), startPump(), stopPump()

3. **ManualViewModel**
   ```kotlin
   ManualViewModel(context: Context?, appState: AppState?)
   ```
   - Používá: ApiRepository
   - Volá: getStatus(), startPump(), stopPump()
   - Periodické refreshe každé 2 sekundy

4. **SettingsViewModel**
   ```kotlin
   SettingsViewModel(context: Context?, appState: AppState?)
   ```
   - Používá: ApiRepository
   - Volá: getStatus(), updateSettings()

5. **DiagnosticsViewModel**
   ```kotlin
   DiagnosticsViewModel(context: Context?, appState: AppState?)
   ```
   - Používá: ApiRepository
   - Volá: getStatus()
   - Buduje ErrorRecord historii z error flags

## Shared Preferences Storage

### PreferencesStorage
- Obaluje Android SharedPreferences
- Klíčové metody:
  - `putBoolean(key, value)` - uložení
  - `getBoolean(key, defaultValue)` - načtení
  - `remove(key)` - smazání
  - `clear()` - vymazání vše

### AppState
- Používá PreferencesStorage pro persistenci
- Jedinou hodnotou: `provisioningDone` boolean
- StateFlow propaguje změny všem pozorovatelům

## Navigation Flow

```
AppNavHost (startDestination určeno appState.provisioningDone)
├─ Provisioning Route
│  └─ ProvisioningScreen(viewModel, onProvisioningDone)
│
└─ Dashboard Route (default po provisioningu)
   ├─ DashboardScreen(viewModel) → Manual/Settings/Diagnostics
   ├─ Manual Route
   │  └─ ManualScreen(viewModel)
   ├─ Settings Route
   │  └─ SettingsScreen(viewModel)
   └─ Diagnostics Route
      └─ DiagnosticsScreen(viewModel)
```

## Import Pattern

Všechny obrazovky nyní vyžadují ViewModely jako povinné parametry:
- `@Composable fun ScreenName(viewModel: ViewModelType, ...)`
- Výmapují se v AppNavHost s `remember { }`
- Vytvářeny se sdíleným AppState instancí

## Chyby a Validace

### API Error Handling
Všechny ViewModely správně mapují ApiResult.Error na user-friendly zprávy:
- Timeout → "Timeout: ..."
- Network → "Chyba sítě: ..."
- JsonParse → "Chyba formátu odpovědi: ..."
- Http → "Server chyba (status): ..."
- Unknown → "Neznámá chyba: ..."

### Input Validation
- SettingsViewModel validuje čas formát HH:mm
- ProvisioningViewModel validuje SSID a password nejsou prázdné
- ManualViewModel ověřuje pump stav před akcemi

