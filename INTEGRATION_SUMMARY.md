# Shrnutí Propojení ViewModelů, Repository a Služeb

## Provedené Změny

### 1. Vytvoření PreferencesStorage třídy ✅
- **Soubor**: `utils/PreferencesStorage.kt`
- **Funkce**: Obaluje SharedPreferences, poskytuje typu bezpečné metody
- **Klíčové metody**:
  - `putBoolean(key, value)` - uložení
  - `getBoolean(key, defaultValue)` - načtení
  - `remove(key)` - smazání
  - `clear()` - vymazání vše

### 2. Aktualizace AppState ✅
- **Soubor**: `utils/AppState.kt`
- **Změny**: Nyní používá `PreferencesStorage` místo přímého přístupu k SharedPreferences
- **Metody**:
  - `checkProvisioning()` - načte příznak ze storage
  - `setProvisioningDone()` - uloží a notifikuje pozorovatele
  - `resetProvisioning()` - resetuje příznak

### 3. ViewModely s AppState Integration ✅

#### ProvisioningViewModel
- **Změna**: Přijímá `AppState` jako parameter
- **Propojení**: Volá `appState.setProvisioningDone()` po úspěšném odeslání credentials
- **BLE**: Integrován `BleProvisioningService` se všemi callback handlery
- **SharedPreferences**: Automaticky ukládá stav provisioningu

#### DashboardViewModel
- **Změna**: Přijímá `AppState` parametr (optional)
- **API**: Používá `ApiRepository.getStatus()`, `setMode()`, `startPump()`, `stopPump()`
- **Periodické aktualizace**: Každé 2 sekundy via `viewModelScope`

#### ManualViewModel
- **Změna**: Přijímá `AppState` parametr (optional)
- **API**: Používá `ApiRepository.getStatus()`, `startPump()`, `stopPump()`
- **Periodické aktualizace**: Každé 2 sekundy
- **Real-time data**: Pulzy, stabilita zpětné vazby

#### SettingsViewModel
- **Změna**: Přijímá `AppState` parametr (optional)
- **API**: Používá `ApiRepository.getStatus()`, `updateSettings()`
- **Validace**: Formát času HH:mm, rozsahy minuty/sekundy

#### DiagnosticsViewModel
- **Změna**: Přijímá `AppState` parametr (optional)
- **API**: Používá `ApiRepository.getStatus()`
- **Data**: Buduje ErrorRecord historii, pulzní historii
- **Verze firmware**: Čte z DeviceStatus

### 4. Screen Komponenty - Povinné ViewModely ✅

#### ProvisioningScreen
- **Změna**: viewModel je nyní **povinný** parametr (ne optional)
- **Zdroj**: Předáván z MainActivity/AppNavHost
- **Funkce**: Scan, Connect, Send Credentials

#### DashboardScreen
- **Změna**: viewModel je nyní **povinný** parametr
- **Zdroj**: Vytvářen v AppNavHost s `remember { }`
- **Navigace**: Manual, Settings, Diagnostics

#### ManualScreen
- **Změna**: viewModel je nyní **povinný** parametr
- **Zdroj**: Předáván z AppNavHost
- **Ovládání**: Start/Stop pumpy, Bypass, Refresh

#### SettingsScreen
- **Změna**: viewModel je nyní **povinný** parametr
- **Zdroj**: Předáván z AppNavHost
- **Funkce**: Nastavení času, minut, timeout

#### DiagnosticsScreen
- **Změna**: viewModel je nyní **povinný** parametr
- **Zdroj**: Předáván z AppNavHost
- **Zobrazení**: Error historie, pulzní graf, verze firmware

### 5. AppNavHost - Centrální DI Point ✅
- **Změny**: Vytvářuje všechny ViewModely se sdíleným AppState
- **Pattern**:
  ```kotlin
  val dashboardViewModel = remember { 
      DashboardViewModel(context = context, appState = appState)
  }
  ```
- **Předání**: Předává ViewModely příslušným screenům

### 6. MainActivity - Context Propagation ✅
- **Změny**: Předává `context` do `AppNavHost`
- **AppState**: Vytvářen a spravován v onCreate()
- **ProvisioningViewModel**: Vytvářen s AppState

### 7. API Integration ✅

#### ApiRepository (Singleton pattern)
- **Endpoints**: /status, /mode, /pump/start, /pump/stop, /settings
- **Error Handling**: ErrorHandler.safeCall() mapuje chyby

#### ApiClient (Retrofit)
- **BASE_URL**: http://192.168.1.100:8080/
- **Timeout**: 15 sekund
- **Logging**: HttpLoggingInterceptor

#### Flow:
```
ViewModel → ApiRepository → ApiService → ErrorHandler → ApiResult<T>
                                              ↓
                                  Mapuje na user-friendly zprávy
```

### 8. Import Ověření ✅
Všechny soubory mají správné importy:
- `AppState` - `utils/AppState.kt`
- `PreferencesStorage` - `utils/PreferencesStorage.kt`
- `ProvisioningViewModel`, atd. - `viewmodel/*.kt`
- `ApiRepository` - `data/repository/ApiRepository.kt`
- `BleProvisioningService` - `data/ble/BleProvisioningService.kt`

## Architektura

### Dependency Injection Flow
```
MainActivity.onCreate()
    ↓
AppState(context)
    ├─ PreferencesStorage(context)
    │   └─ SharedPreferences.getSharedPreferences()
    └─ MutableStateFlow<Boolean>
    
ProvisioningViewModel(context, appState)
    ├─ BleProvisioningService
    └─ AppState
    
DashboardViewModel(context?, appState?)
ManualViewModel(context?, appState?)
SettingsViewModel(context?, appState?)
DiagnosticsViewModel(context?, appState?)
    └─ ApiRepository()
        └─ ApiClient.apiService
```

### Navigation & State Flow
```
Provisioning Screen
    ↓ (onProvisioningDone callback)
appState.setProvisioningDone()
    ↓ (StateFlow notification)
Dashboard Screen
    ├─ Manual Screen
    ├─ Settings Screen
    └─ Diagnostics Screen
```

### REST API Flow
```
Dashboard Screen ─┐
Manual Screen    ├─→ ViewModels ─→ ApiRepository ─→ Retrofit ─→ ESP32 API
Settings Screen  │
Diagnostics Scr. ┴─→ Periodic refresh (2 sec interval)
```

## Ověření Kontrolní Bod

✅ **Provisioning → Dashboard**: AppState.setProvisioningDone() → navigate
✅ **Dashboard → Manual/Settings/Diagnostics**: Navigation callbacks + navController
✅ **BLE → Provisioning**: BleProvisioningService callbacks → UI updates
✅ **REST → All Screens**: ApiRepository → ViewModels → StateFlow → UI
✅ **Importy**: Všechny správně a kompletně
✅ **Dependency Injection**: AppState prochází všemi ViewModely
✅ **Build Status**: ✓ Project builds successfully

## Chybějící/Neimplementované prvky

1. **Actual Device IP Address**: ApiClient.BASE_URL ukazuje na 192.168.1.100:8080
   - Ujistěte se, že je vyplněna správná IP adresa ESP32

2. **API Endpoint Validace**: Ověřte, že všechny endpointy existují na ESP32:
   - GET /status
   - POST /mode (body: {"mode": "AUTO|MANUAL"})
   - POST /pump/start (body: {"bypass": true|false})
   - POST /pump/stop
   - POST /settings (body: {"startTime": "HH:mm", "runMinutes": int, "feedbackTimeout": int})

3. **Error Responses**: Ujistěte se, že ESP32 vrací spravný formát error responses

## Buildovací Status

```
Task :app:compileDebugKotlin ✓
Task :app:packageDebug ✓
Task :app:assembleDebug ✓
Task :app:compileReleaseKotlin ✓
```

**Projekt se úspěšně kompiluje bez chyb!**

