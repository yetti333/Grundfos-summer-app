package com.example.gundfos_summer.data.network

import com.google.gson.JsonSyntaxException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Utility třída pro mapování Kotlin/Java výjimek na ApiResult.Error
 */
object ErrorHandler {

    /**
     * Mapuje výjimku na odpovídající ApiResult.Error typ
     */
    fun mapException(exception: Exception): ApiResult.Error {
        return when (exception) {
            is SocketTimeoutException -> {
                ApiResult.Error.Timeout(
                    message = "Vypršel čas čekání na odpověď ze serveru (${exception.message})"
                )
            }
            is JsonSyntaxException -> {
                ApiResult.Error.JsonParse(
                    message = "Serverová odpověď není platný JSON: ${exception.message}",
                    cause = exception
                )
            }
            is HttpException -> {
                val code = exception.code()
                val message = exception.response()?.errorBody()?.string()
                    ?: exception.message()
                    ?: "HTTP chyba $code"

                ApiResult.Error.Http(
                    code = code,
                    message = message
                )
            }
            is IOException -> {
                ApiResult.Error.Network(
                    message = "Chyba síťové komunikace: ${exception.message}",
                    cause = exception
                )
            }
            else -> {
                ApiResult.Error.Unknown(
                    message = "Neznámá chyba: ${exception.message}",
                    cause = exception
                )
            }
        }
    }

    /**
     * Pokusí se provést API operaci a vrátí ApiResult
     */
    suspend inline fun <T> safeCall(operation: suspend () -> T): ApiResult<T> {
        return try {
            ApiResult.Success(operation())
        } catch (e: Exception) {
            mapException(e)
        }
    }
}

