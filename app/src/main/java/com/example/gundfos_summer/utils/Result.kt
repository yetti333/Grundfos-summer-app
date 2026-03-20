package com.example.gundfos_summer.utils

/**
 * Sealed class pro reprezentaci výsledku operace.
 * Umožňuje bezpečnou práci s úspěchem a chybou.
 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val exception: Exception) : Result<Nothing>()
    data object Loading : Result<Nothing>()

    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    fun exceptionOrNull(): Exception? = when (this) {
        is Error -> exception
        else -> null
    }
}

