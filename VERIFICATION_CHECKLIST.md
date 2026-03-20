# Kontrolní seznam - Propojení Komponent

## 1. ViewModely - Přijetí AppState ✅

| ViewModel | AppState | BLE Service | ApiRepository | Context Optional |
|-----------|----------|-------------|---------------|------------------|
| ProvisioningViewModel | ✅ | ✅ | ❌ | ✅ |
| DashboardViewModel | ✅ | ❌ | ✅ | ✅ |
| ManualViewModel | ✅ | ❌ | ✅ | ✅ |
| SettingsViewModel | ✅ | ❌ | ✅ | ✅ |
| DiagnosticsViewModel | ✅ | ❌ | ✅ | ✅ |

## 2. Screen Komponenty - Povinné ViewModely ✅

| Screen | ViewModel Povinný | Default | Navigace |
|--------|-------------------|---------|----------|
| ProvisioningScreen | ✅ | ❌ | onProvisioningDone |
| DashboardScreen | ✅ | ❌ | Manual/Settings/Diagnostics |
| ManualScreen | ✅ | ❌ | ← Dashboard |
| SettingsScreen | ✅ | ❌ | ← Dashboard |
| DiagnosticsScreen | ✅ | ❌ | ← Dashboard |

## 3. Provisioning → Dashboard Flow ✅

| Krok | Komponenta | Akce | StateFlow |
|------|-----------|------|-----------|
| 1 | ProvisioningScreen | sendCredentials() | - |
| 2 | BleProvisioningService | onCredentialsSent() callback | - |
| 3 | ProvisioningViewModel | appState.setProvisioningDone() | ✅ provisioningDone |
| 4 | PreferencesStorage | putBoolean("provisioning_done", true) | - |
| 5 | AppNavHost | Detekuje StateFlow změnu | navigate(Dashboard) |
| 6 | DashboardScreen | Zobrazí se | - |

## 4. Dashboard → Manual/Settings/Diagnostics ✅

| Navigace | Callback | NavController | ViewModels |
|----------|----------|---------------|-----------|
| Dashboard → Manual | onNavigateToManual | navigate() | manualViewModel |
| Dashboard → Settings | onNavigateToSettings | navigate() | settingsViewModel |
| Dashboard → Diagnostics | onNavigateToDiagnostics | navigate() | diagnosticsViewModel |

## 5. BLE Service Integration ✅

| Komponenta | Součást | Callback Handler |
|-----------|---------|------------------|
| ProvisioningViewModel | BleProvisioningService | ✅ |
| BleProvisioningService | startScan() | onDevicesFound() |
| BleProvisioningService | connectToDevice() | onConnected() |
| BleProvisioningService | sendCredentials() | onCredentialsSent() → AppState |
| BleProvisioningService | Error Handler | onError() |

## 6. REST API Integration ✅

| ViewModel | Endpoint | Metoda | Frekvence |
|-----------|----------|--------|-----------|
| Dashboard | /status | getStatus() | 2s periodic |
| Dashboard | /mode | setMode() | On-demand |
| Dashboard | /pump/start | startPump() | On-demand |
| Dashboard | /pump/stop | stopPump() | On-demand |
| Manual | /status | getStatus() | 2s periodic |
| Manual | /pump/start | startPump() | On-demand |
| Manual | /pump/stop | stopPump() | On-demand |
| Settings | /status | getStatus() | On load |
| Settings | /settings | updateSettings() | On save |
| Diagnostics | /status | getStatus() | On load |

## 7. Dependency Injection Chain ✅

```
MainActivity
    ↓
AppState ← PreferencesStorage ← SharedPreferences
    ↓
AppNavHost
    ├─ ProvisioningViewModel(context, appState)
    │   ↓
    │   BleProvisioningService
    │
    ├─ DashboardViewModel(context, appState)
    │   ↓
    │   ApiRepository ← ApiClient ← Retrofit
    │
    ├─ ManualViewModel(context, appState)
    │   ↓
    │   ApiRepository ← ApiClient ← Retrofit
    │
    ├─ SettingsViewModel(context, appState)
    │   ↓
    │   ApiRepository ← ApiClient ← Retrofit
    │
    └─ DiagnosticsViewModel(context, appState)
        ↓
        ApiRepository ← ApiClient ← Retrofit
```

## 8. Import Ověření ✅

### ProvisioningViewModel.kt
- ✅ import com.example.gundfos_summer.data.ble.BleProvisioningService
- ✅ import com.example.gundfos_summer.utils.AppState
- ✅ import com.example.gundfos_summer.utils.PreferencesStorage (indirect via AppState)

### DashboardViewModel.kt
- ✅ import com.example.gundfos_summer.data.repository.ApiRepository
- ✅ import com.example.gundfos_summer.utils.AppState

### ManualViewModel.kt
- ✅ import com.example.gundfos_summer.data.repository.ApiRepository
- ✅ import com.example.gundfos_summer.utils.AppState

### SettingsViewModel.kt
- ✅ import com.example.gundfos_summer.data.repository.ApiRepository
- ✅ import com.example.gundfos_summer.utils.AppState

### DiagnosticsViewModel.kt
- ✅ import com.example.gundfos_summer.data.repository.ApiRepository
- ✅ import com.example.gundfos_summer.utils.AppState

### AppNavHost.kt
- ✅ import com.example.gundfos_summer.viewmodel.*
- ✅ import com.example.gundfos_summer.utils.AppState

### MainActivity.kt
- ✅ import com.example.gundfos_summer.utils.AppState
- ✅ import com.example.gundfos_summer.viewmodel.ProvisioningViewModel
- ✅ import com.example.gundfos_summer.navigation.AppNavHost

## 9. Build Status ✅

- ✅ compileDebugKotlin
- ✅ compileReleaseKotlin
- ✅ packageDebug
- ✅ assembleDebug
- ✅ No compilation errors
- ✅ All gradle tasks passed

## 10. State Flow & Observation ✅

| ViewModel | StateFlow | Observers | Update Trigger |
|-----------|-----------|-----------|-----------------|
| AppState | provisioningDone | AppNavHost | setProvisioningDone() |
| DashboardViewModel | deviceStatus | Dashboard Screen | API getStatus() |
| DashboardViewModel | isLoading | Dashboard Screen | Launch/Complete |
| DashboardViewModel | error | Dashboard Screen | API Error |
| ManualViewModel | pumpRunning | Manual Screen | API response |
| ManualViewModel | feedback | Manual Screen | API getStatus() |
| ManualViewModel | feedbackStable | Manual Screen | API getStatus() |
| SettingsViewModel | startTime | Settings Screen | API response |
| SettingsViewModel | runMinutes | Settings Screen | API response |
| DiagnosticsViewModel | errorHistory | Diagnostics Screen | API getStatus() |
| DiagnosticsViewModel | pulseHistory | Diagnostics Screen | API getStatus() |

## Finální Status

```
🎉 KOMPLETNÍ INTEGRACI HOTOVA 🎉

✅ Všechny ViewModely propojeny s AppState
✅ Všechny obrazovky přijímají ViewModely
✅ BLE → Provisioning → Dashboard flow
✅ REST API → Všechny obrazovky
✅ Importy ověřeny a kompletní
✅ Projekt se úspěšně kompiluje
✅ Dependency injection správně nastaven
✅ SharedPreferences integrován přes PreferencesStorage
```

