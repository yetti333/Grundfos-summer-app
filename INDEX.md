# 📑 Gundfos Summer - Index Dokumentace & Změn

## 🚀 Začít tady!

**→ [README.md](README.md)** - Obecný přehled projektu a rychlý start

---

## 📚 Dokumentace Projektů

### 1. 🎯 [FINAL_STATUS.md](FINAL_STATUS.md) - HLAVNÍ PŘEHLED
- **Obsah**: Kompletní shrnutí všech 14 provedených změn
- **Délka**: 365 řádků
- **Pro**: Rychlý přehled co bylo změněno a proč
- **Když si chceš**: Vidět všechny změny v jednom místě

### 2. 🏗️ [ARCHITECTURE.md](ARCHITECTURE.md) - ARCHITEKTURA
- **Obsah**: Architektura aplikace, tok dat, DI pattern
- **Délka**: 142 řádků
- **Pro**: Pochopení jak se komponenty propojují
- **Když si chceš**: Vidět celkový design

### 3. 🔗 [INTEGRATION_SUMMARY.md](INTEGRATION_SUMMARY.md) - INTEGRACE
- **Obsah**: Shrnutí všech integračních bodů
- **Délka**: 161 řádků
- **Pro**: Jak se ViewModely propojují s repository a služby
- **Když si chceš**: Vidět konkrétní propojení

### 4. ✅ [VERIFICATION_CHECKLIST.md](VERIFICATION_CHECKLIST.md) - KONTROLA
- **Obsah**: Tabulky stavů a kontrolní seznam
- **Délka**: 137 řádků
- **Pro**: Ověření, že všechno je správně
- **Když si chceš**: Zaškrtnout co je hotovo

### 5. 🔧 [NEXT_STEPS.md](NEXT_STEPS.md) - TESTING & DEBUG
- **Obsah**: Testing guide, common issues, debugging tipy
- **Délka**: 298 řádků
- **Pro**: Jak testovat jednotlivé komponenty
- **Když si chceš**: Vyzkoušet aplikaci nebo řešit problémy

---

## 📋 Seznam Všech Změn

### Nové Soubory (1)
1. **✨ [PreferencesStorage.kt](app/src/main/java/com/example/gundfos_summer/utils/PreferencesStorage.kt)**
   - Nová třída pro správu SharedPreferences
   - Obaluje Android SharedPreferences
   - Metody: `putBoolean()`, `getBoolean()`, `remove()`, `clear()`

### Upravené ViewModely (5)
1. **📝 [ProvisioningViewModel.kt](app/src/main/java/com/example/gundfos_summer/viewmodel/ProvisioningViewModel.kt)**
   - Přidán `AppState` parametr
   - Volá `appState.setProvisioningDone()` po úspěchu
   - Volání `appState.setProvisioningDone()` v `onCredentialsSent()` callback

2. **📝 [DashboardViewModel.kt](app/src/main/java/com/example/gundfos_summer/viewmodel/DashboardViewModel.kt)**
   - Přidán `AppState?` optional parametr
   - Přidán `import AppState`

3. **📝 [ManualViewModel.kt](app/src/main/java/com/example/gundfos_summer/viewmodel/ManualViewModel.kt)**
   - Přidán `AppState?` optional parametr
   - Přidán `import AppState`

4. **📝 [SettingsViewModel.kt](app/src/main/java/com/example/gundfos_summer/viewmodel/SettingsViewModel.kt)**
   - Přidán `AppState?` optional parametr
   - Přidán `import AppState`

5. **📝 [DiagnosticsViewModel.kt](app/src/main/java/com/example/gundfos_summer/viewmodel/DiagnosticsViewModel.kt)**
   - Přidán `AppState?` optional parametr
   - Přidán `import AppState`

### Upravené Obrazovky (5)
1. **📝 [ProvisioningScreen.kt](app/src/main/java/com/example/gundfos_summer/ui/provisioning/ProvisioningScreen.kt)**
   - `viewModel` je nyní POVINNÝ (ne optional)
   - Odstraněn `remember { ProvisioningViewModel() }`
   - Všechny `provisioningViewModel.` → `viewModel.`
   - Odstraněn `LocalContext` import

2. **📝 [DashboardScreen.kt](app/src/main/java/com/example/gundfos_summer/ui/dashboard/DashboardScreen.kt)**
   - `viewModel` je nyní POVINNÝ parametr
   - Odstraněn `remember { DashboardViewModel() }`

3. **📝 [ManualScreen.kt](app/src/main/java/com/example/gundfos_summer/ui/manual/ManualScreen.kt)**
   - `viewModel` je nyní POVINNÝ parametr
   - Všechny `manualViewModel.` → `viewModel.`
   - Odstraněn `LocalContext` import
   - Odstraněn `remember` import

4. **📝 [SettingsScreen.kt](app/src/main/java/com/example/gundfos_summer/ui/settings/SettingsScreen.kt)**
   - `viewModel` je nyní POVINNÝ parametr

5. **📝 [DiagnosticsScreen.kt](app/src/main/java/com/example/gundfos_summer/ui/diagnostics/DiagnosticsScreen.kt)**
   - `viewModel` je nyní POVINNÝ parametr

### Upravená Navigation (1)
1. **📝 [AppNavHost.kt](app/src/main/java/com/example/gundfos_summer/navigation/AppNavHost.kt)**
   - Přidán `context: Context?` parametr
   - Vytvářeny všechny ViewModely s `remember { }`
   - ViewModely se předávají screenům
   - Přidány importy pro všechny ViewModely
   - Sdílená AppState instance pro všechny ViewModely

### Upravená Activity (1)
1. **📝 [MainActivity.kt](app/src/main/java/com/example/gundfos_summer/MainActivity.kt)**
   - Přidán `context` parametr do `AppNavHost` call
   - `ProvisioningViewModel` nyní přijímá `appState`
   - Konstruktor: `ProvisioningViewModel(this@MainActivity, appState)`

### Upravené Utility (1)
1. **📝 [AppState.kt](app/src/main/java/com/example/gundfos_summer/utils/AppState.kt)**
   - Nyní používá `PreferencesStorage` místo přímého SharedPreferences
   - `prefs` → `preferencesStorage`
   - Volání: `preferencesStorage.putBoolean()`, `getBoolean()`, `remove()`

---

## 🎯 Doporučený Postup Čtení

### Pro Rychlý Přehled (5-10 minut)
1. Přečtěte si [README.md](README.md)
2. Podívejte se na [FINAL_STATUS.md](FINAL_STATUS.md) - tabulka "Ověření Toků"

### Pro Hlubší Porozumění (30 minut)
1. [ARCHITECTURE.md](ARCHITECTURE.md) - Architektura
2. [INTEGRATION_SUMMARY.md](INTEGRATION_SUMMARY.md) - Integrace
3. [VERIFICATION_CHECKLIST.md](VERIFICATION_CHECKLIST.md) - Ověření

### Pro Praktickou Práci (Testing)
1. [NEXT_STEPS.md](NEXT_STEPS.md) - Testing guide
2. Spusťte projekt dle "Compile & Build Ověření"
3. Postupujte přes jednotlivé test scénáře

---

## 📊 Statistika Projektu

| Aspekt | Počet |
|--------|-------|
| Nové soubory | 1 |
| Upravené ViewModely | 5 |
| Upravené Obrazovky | 5 |
| Upravená Navigation | 1 |
| Upravená Activity | 1 |
| Upravená Utility | 1 |
| **Celkem změněných souborů** | **14** |
| Řádky dokumentace | 1,383 |

---

## ✅ Status Ověření

- ✅ Všechny ViewModely mají AppState
- ✅ Všechny Obrazovky mají povinné ViewModely
- ✅ AppNavHost vytváří a předává ViewModely
- ✅ MainActivity správně inicializuje
- ✅ PreferencesStorage vytvořen a integrován
- ✅ Všechny importy jsou správné
- ✅ Projekt se úspěšně kompiluje
- ✅ Žádné chyby nebo warningy

---

## 🔍 Hledání Specifických Informací

### "Jak se provisioning uloží do SharedPreferences?"
→ [FINAL_STATUS.md - Ověření Toků](FINAL_STATUS.md#-provisioning--dashboard)

### "Jak se ViewModely propojují?"
→ [ARCHITECTURE.md - Dependency Injection](ARCHITECTURE.md#dependency-injection)

### "Jaké endpointy API existují?"
→ [README.md - API Endpointy](README.md#-api-endpointy)

### "Jak testovat aplikaci?"
→ [NEXT_STEPS.md - Testing Guide](NEXT_STEPS.md#ověření--testing)

### "Co když se něco rozbije?"
→ [NEXT_STEPS.md - Common Issues](NEXT_STEPS.md#common-issues--solutions)

### "Jaké jsou klíčové soubory?"
→ [FINAL_STATUS.md - Přehled Všech Změn](FINAL_STATUS.md#přehled-všech-provedených-změn)

---

## 💡 Tipy & Triky

### Logování v Debug Mode
```bash
adb logcat | grep -E "DASHBOARD|MANUAL|SETTINGS|DIAG|BLE_PROV|APPSTATE"
```

### Přepínání BASE_URL
Soubor: `app/src/main/java/com/example/gundfos_summer/data/api/ApiClient.kt`
```kotlin
private const val BASE_URL = "http://YOUR_IP:8080/"  // ← ZMĚŇ TADY
```

### Reset SharedPreferences
```bash
adb shell pm clear com.example.gundfos_summer
```

### Pokračování v Provisioningu
Pokud se застрахne, zavolej:
```kotlin
appState.resetProvisioning()  // V DiagnosticsScreen nebo přidej tlačítko
```

---

## 📞 FAQ

**Q: Kde začít?**
A: Přečtěte si [README.md](README.md) a pak [FINAL_STATUS.md](FINAL_STATUS.md)

**Q: Jak kompilovat?**
A: `.\gradlew build` nebo viděj [README.md - Compile](README.md#-rychlý-start)

**Q: Co když se projekt nekompiluje?**
A: Viděj [NEXT_STEPS.md - Common Issues](NEXT_STEPS.md#common-issues--solutions)

**Q: Jak testovat Provisioning?**
A: Viděj [NEXT_STEPS.md - Section 2](NEXT_STEPS.md#2-provisioning-flow-test)

**Q: Jak testovat API?**
A: Viděj [NEXT_STEPS.md - Section 3](NEXT_STEPS.md#3-dashboard--api-integration-test)

---

## 🎓 Doporučené Pořadí Čtení Kódu

1. **PreferencesStorage.kt** - Nejjednoduší, klidná logika
2. **AppState.kt** - Persistence a StateFlow
3. **ProvisioningViewModel.kt** - BLE + AppState integraci
4. **DashboardViewModel.kt** - REST API + StateFlow
5. **AppNavHost.kt** - DI pattern a Navigation
6. **MainActivity.kt** - Inicializace a startup

---

## 🚀 Příští Kroky

1. ✅ Projet se kompiluje
2. ✅ Dokumentace je hotova
3. → Spusťte projekt na emulátoru/zařízení
4. → Testujte Provisioning flow
5. → Testujte API komunikaci
6. → Nasaďte na Play Store

---

## 📬 Kontakt & Support

Pro otázky nebo problémy:
1. Přečtěte si relevantní .md soubor
2. Hledejte v tabulkách a check-listech
3. Viděj debugging guide v NEXT_STEPS.md

---

*Index vytvořen: 18.03.2026*
*Status: ✅ KOMPLETNÍ*

