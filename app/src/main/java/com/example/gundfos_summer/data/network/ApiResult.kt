package com.example.gundfos_summer.data.network

/**
 * Sealed class pro reprezentaci výsledků API operací.
 * Poskytuje detailní error handling pro různé typy selhání.
 */
sealed class ApiResult<out T> {
    /**
     * Úspěšná odpověď s daty
     */
    data class Success<T>(val data: T) : ApiResult<T>()

    /**
     * Chyba při API operaci
     */
    sealed class Error : ApiResult<Nothing>() {
        /**
         * Timeout při komunikaci s serverem
         * @param message Popis chyby
         */
        data class Timeout(val message: String = "Vypršel čas čekání na odpověď") : Error()

        /**
         * Chyba síťové komunikace (bez internetu, DNS apod.)
         * @param message Popis chyby
         * @param cause Původní výjimka
         */
        data class Network(
            val message: String = "Chyba síťové komunikace",
            val cause: Exception? = null
        ) : Error()

        /**
         * Chyba při parsování JSON odpovědi
         * @param message Popis chyby
         * @param cause Původní výjimka
         */
        data class JsonParse(
            val message: String = "Chyba při parsování odpovědi",
            val cause: Exception? = null
        ) : Error()

        /**
         * HTTP chyba (4xx, 5xx)
         * @param code HTTP status kód (např. 404, 500)
         * @param message Text chyby ze serveru
         */
        data class Http(
            val code: Int,
            val message: String = "HTTP chyba $code"
        ) : Error()

        /**
         * Neznámá chyba
         * @param message Popis chyby
         * @param cause Původní výjimka
         */
        data class Unknown(
            val message: String = "Neznámá chyba",
            val cause: Exception? = null
        ) : Error()
    }

    /**
     * Vrátí data pokud je to Success, jinak null
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    /**
     * Vrátí error pokud je to Error, jinak null
     */
    fun errorOrNull(): Error? = when (this) {
        is Error -> this
        else -> null
    }

    /**
     * Vrátí true pokud je Success
     */
    fun isSuccess(): Boolean = this is Success

    /**
     * Vrátí true pokud je Error
     */
    fun isError(): Boolean = this is Error

    /**
     * Mapuje Success hodnotu na nový typ
     */
    inline fun <R> map(transform: (T) -> R): ApiResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> this
    }

    /**
     * Provede akci na Success nebo Error
     */
    inline fun fold(
        onSuccess: (T) -> Unit,
        onError: (Error) -> Unit
    ) {
        when (this) {
            is Success -> onSuccess(data)
            is Error -> onError(this)
        }
    }
}

