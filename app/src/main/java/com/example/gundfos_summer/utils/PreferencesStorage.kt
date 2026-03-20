package com.example.gundfos_summer.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Třída pro správu ukládání a načítání preferencí aplikace.
 * Obaluje SharedPreferences a poskytuje typu bezpečné metody.
 */
class PreferencesStorage(context: Context) {

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * Uloží boolean hodnotu do SharedPreferences.
     *
     * @param key Klíč pro uložení
     * @param value Hodnota k uložení
     */
    fun putBoolean(key: String, value: Boolean) {
        sharedPreferences.edit().putBoolean(key, value).apply()
    }

    /**
     * Načte boolean hodnotu ze SharedPreferences.
     *
     * @param key Klíč k načtení
     * @param defaultValue Výchozí hodnota, pokud klíč neexistuje
     * @return Uložená boolean hodnota nebo výchozí hodnota
     */
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return sharedPreferences.getBoolean(key, defaultValue)
    }

    /**
     * Uloží String hodnotu do SharedPreferences.
     *
     * @param key Klíč pro uložení
     * @param value Hodnota k uložení
     */
    fun putString(key: String, value: String) {
        sharedPreferences.edit().putString(key, value).apply()
    }

    /**
     * Načte String hodnotu ze SharedPreferences.
     *
     * @param key Klíč k načtení
     * @param defaultValue Výchozí hodnota, pokud klíč neexistuje
     * @return Uložená String hodnota nebo výchozí hodnota
     */
    fun getString(key: String, defaultValue: String = ""): String {
        return sharedPreferences.getString(key, defaultValue) ?: defaultValue
    }

    /**
     * Odebere hodnotu ze SharedPreferences.
     *
     * @param key Klíč k odebrání
     */
    fun remove(key: String) {
        sharedPreferences.edit().remove(key).apply()
    }

    /**
     * Vymaže všechny uložené preference.
     */
    fun clear() {
        sharedPreferences.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "gundfos_prefs"
    }
}

