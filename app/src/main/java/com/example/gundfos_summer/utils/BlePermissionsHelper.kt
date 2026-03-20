package com.example.gundfos_summer.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/**
 * Callback rozhraní pro zpracování výsledku BLE permission requestu.
 */
interface BlePermissionCallback {
    /**
     * Volání když jsou všechny BLE permissiony uděleny.
     */
    fun onPermissionsGranted()

    /**
     * Volání když jsou některé nebo všechny BLE permissiony zamítnuty.
     *
     * @param deniedPermissions Seznam zamítnutých permissionů
     */
    fun onPermissionsDenied(deniedPermissions: List<String>)
}

/**
 * Helper třída pro správu BLE permissionů s moderním Permission API.
 * Podporuje Android 12+ (API 31+) a starší verze.
 */
class BlePermissionsHelper {

    private var permissionLauncher: ActivityResultLauncher<Array<String>>? = null
    private var callback: BlePermissionCallback? = null

    /**
     * Inicializuje permission launcher v ActivityContextu.
     * MUSÍ být voláno v `onCreate()` Activity nebo v `Activity.onCreate()`.
     *
     * @param activity ComponentActivity (Compose activity)
     */
    fun initialize(activity: ComponentActivity) {
        permissionLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val deniedPermissions = permissions
                .filter { !it.value }
                .map { it.key }

            if (deniedPermissions.isEmpty()) {
                callback?.onPermissionsGranted()
            } else {
                callback?.onPermissionsDenied(deniedPermissions)
            }
        }
    }

    /**
     * Kontroluje, zda jsou všechny potřebné BLE permissiony uděleny.
     *
     * @param context Android context
     * @return True pokud jsou všechny permissiony uděleny, jinak False
     */
    fun checkPermissions(context: Context): Boolean {
        val permissions = getRequiredPermissions()
        return permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Požádá o potřebné BLE permissiony.
     * DŮLEŽITÉ: Musí být zavolána v response na uživatelskou akci (klik na tlačítko apod.).
     *
     * @param callback Callback pro zpracování výsledku
     */
    fun requestPermissions(callback: BlePermissionCallback) {
        if (permissionLauncher == null) {
            throw IllegalStateException("BlePermissionsHelper není inicializován! Zavolej initialize() v Activity.onCreate()")
        }

        this.callback = callback
        val permissions = getRequiredPermissions()
        permissionLauncher!!.launch(permissions.toTypedArray())
    }

    /**
     * Vrátí seznam BLE permissionů dle Android verze.
     * Android 12+ (API 31+): BLUETOOTH_SCAN, BLUETOOTH_CONNECT, BLUETOOTH_ADVERTISE
     * Android 11 a nižší: BLUETOOTH, BLUETOOTH_ADMIN, ACCESS_FINE_LOCATION
     *
     * @return Seznam permissionů k žádosti
     */
    private fun getRequiredPermissions(): List<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ (API 31+)
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            // Android 11 a nižší
            listOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }
}

