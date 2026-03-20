package com.example.gundfos_summer.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

// ─── Výsledek permission requestu ────────────────────────────────────────────

/**
 * Sealed class reprezentující výsledek BLE permission requestu.
 */
sealed class BlePermissionResult {

    /** Všechny potřebné permissiony byly uděleny. */
    data object Granted : BlePermissionResult()

    /**
     * Jeden nebo více permissionů bylo zamítnuto.
     *
     * @param denied   Permissiony, které uživatel zamítl.
     * @param rationale Permissiony, u nichž má smysl zobrazit vysvětlující dialog
     *                  (uživatel zamítl, ale nevybral "Nezobrazovat znovu").
     */
    data class Denied(
        val denied: List<String>,
        val rationale: List<String>
    ) : BlePermissionResult()

    /**
     * Permissiony byly trvale zamítnuty ("Nezobrazovat znovu") — uživatel musí
     * přejít do Nastavení aplikace ručně.
     *
     * @param permanentlyDenied Seznam trvale zamítnutých permissionů.
     */
    data class PermanentlyDenied(
        val permanentlyDenied: List<String>
    ) : BlePermissionResult()
}

// ─── Helper ───────────────────────────────────────────────────────────────────

/**
 * Helper pro správu BLE oprávnění s moderním [ActivityResultLauncher] API.
 *
 * **Životní cyklus:**
 * ```
 * // 1. Vytvoř instanci (může být ve ViewModel nebo Activity)
 * val helper = BlePermissionHelper()
 *
 * // 2. Registruj launcher — MUSÍ být v Activity.onCreate() před prvním resumem
 * helper.register(activity)
 *
 * // 3. Zkontroluj stav
 * if (!helper.allGranted(context)) {
 *     helper.request { result -> ... }
 * }
 * ```
 */
class BlePermissionHelper {

    private var launcher: ActivityResultLauncher<Array<String>>? = null
    private var pendingCallback: ((BlePermissionResult) -> Unit)? = null
    private var activityRef: ComponentActivity? = null

    /**
     * Registruje [ActivityResultLauncher] v kontextu [activity].
     * **Musí být voláno v `Activity.onCreate()`**, ještě před prvním zobrazením UI.
     */
    fun register(activity: ComponentActivity) {
        activityRef = activity
        launcher = activity.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
            handleResults(results)
        }
    }

    /**
     * Vrátí `true`, pokud jsou všechny BLE permissiony uděleny.
     *
     * @param context Libovolný Android [Context].
     */
    fun allGranted(context: Context): Boolean =
        requiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        }

    /**
     * Vrátí seznam permissionů, které zatím **nejsou** uděleny.
     *
     * @param context Libovolný Android [Context].
     */
    fun missingPermissions(context: Context): List<String> =
        requiredPermissions().filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) !=
                PackageManager.PERMISSION_GRANTED
        }

    /**
     * Vyžádá BLE permissiony od uživatele.
     *
     * @param callback Funkce volaná s výsledkem – viz [BlePermissionResult].
     * @throws IllegalStateException Pokud nebyl předem zavolán [register].
     */
    fun request(callback: (BlePermissionResult) -> Unit) {
        checkNotNull(launcher) {
            "BlePermissionHelper není inicializován. Zavolej register(activity) v onCreate()."
        }

        val missing = missingPermissions(
            activityRef ?: error("Activity reference není k dispozici.")
        )

        if (missing.isEmpty()) {
            // Všechno už je uděleno — callback voláme synchronně
            callback(BlePermissionResult.Granted)
            return
        }

        pendingCallback = callback
        launcher!!.launch(missing.toTypedArray())
    }

    // ─── Privátní helpers ─────────────────────────────────────────────────────

    private fun handleResults(results: Map<String, Boolean>) {
        val activity = activityRef ?: run {
            pendingCallback?.invoke(
                BlePermissionResult.Denied(
                    denied    = results.filter { !it.value }.keys.toList(),
                    rationale = emptyList()
                )
            )
            pendingCallback = null
            return
        }

        val denied              = results.filter { !it.value }.keys.toList()
        val permanentlyDenied   = denied.filter { permission ->
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
        val rationaleNeeded     = denied.filter { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }

        val result = when {
            denied.isEmpty()              -> BlePermissionResult.Granted
            permanentlyDenied.isNotEmpty() -> BlePermissionResult.PermanentlyDenied(permanentlyDenied)
            else                          -> BlePermissionResult.Denied(denied, rationaleNeeded)
        }

        pendingCallback?.invoke(result)
        pendingCallback = null
    }

    /**
     * Vrátí seznam požadovaných BLE permissionů dle verze Androidu.
     *
     * - **Android 12+ (API 31+):** [Manifest.permission.BLUETOOTH_SCAN],
     *   [Manifest.permission.BLUETOOTH_CONNECT], [Manifest.permission.ACCESS_FINE_LOCATION]
     * - **Android 11 a nižší:** [Manifest.permission.BLUETOOTH],
     *   [Manifest.permission.BLUETOOTH_ADMIN], [Manifest.permission.ACCESS_FINE_LOCATION]
     */
    fun requiredPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            listOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
}

