package com.example.gundfos_summer.data.network

/**
 * DOKUMENTACE: Jednotný API Error Handling
 *
 * Aplikace používá ApiResult sealed class pro standardizované zpracování API operací.
 *
 * ## Struktura ApiResult
 *
 * - ApiResult.Success<T> — Úspěšná odpověď s daty
 * - ApiResult.Error — Chybový stav (5 konkrétních typů)
 *
 * ## Typy chyb:
 *
 * 1. **ApiResult.Error.Timeout**
 *    - Vypršel čas čekání na odpověď ze serveru
 *    - Příčina: SocketTimeoutException
 *    - Uživatelská zpráva: "Timeout: Vypršel čas čekání..."
 *
 * 2. **ApiResult.Error.Network**
 *    - Chyba síťové komunikace (bez internetu, DNS apod.)
 *    - Příčina: IOException
 *    - Uživatelská zpráva: "Chyba sítě: ..."
 *
 * 3. **ApiResult.Error.JsonParse**
 *    - Serverová odpověď není platný JSON
 *    - Příčina: JsonSyntaxException (Gson)
 *    - Uživatelská zpráva: "Chyba formátu odpovědi: ..."
 *
 * 4. **ApiResult.Error.Http**
 *    - HTTP chyba (4xx, 5xx)
 *    - Příčina: HttpException (Retrofit)
 *    - Uživatelská zpráva: "Server chyba (404): ..."
 *
 * 5. **ApiResult.Error.Unknown**
 *    - Neznámá chyba
 *    - Příčina: Jakákoliv jiná Exception
 *    - Uživatelská zpráva: "Neznámá chyba: ..."
 *
 * ## Použití v kódu:
 *
 * ```kotlin
 * // V Repository
 * suspend fun getStatus(): ApiResult<DeviceStatus> {
 *     return ErrorHandler.safeCall {
 *         apiService.getStatus()
 *     }
 * }
 *
 * // V ViewModel
 * when (val result = apiRepository.getStatus()) {
 *     is ApiResult.Success -> {
 *         // Máme data
 *         _deviceStatus.value = result.data
 *     }
 *     is ApiResult.Error -> {
 *         // Zpracovat konkrétní typ chyby
 *         when (result) {
 *             is ApiResult.Error.Timeout -> // ...
 *             is ApiResult.Error.Network -> // ...
 *             is ApiResult.Error.JsonParse -> // ...
 *             is ApiResult.Error.Http -> // ...
 *             is ApiResult.Error.Unknown -> // ...
 *         }
 *     }
 * }
 * ```
 *
 * ## ErrorHandler utility:
 *
 * - ErrorHandler.mapException(Exception) — Mapuje výjimku na konkrétní ApiResult.Error
 * - ErrorHandler.safeCall { } — Bezpečně provede operaci a vrátí ApiResult
 *
 * ## Výhody:
 *
 * ✓ Jednotný error handling v celé aplikaci
 * ✓ Typ-bezpečné zpracování chyb (sealed class)
 * ✓ Konkrétní informace o typu selhání
 * ✓ Snadné mapování na uživatelské zprávy
 * ✓ Možnost propagace do UI bez try/catch
 */

