package com.eventia.app.data.remote

import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.data.remote.dto.ApiErrorDto
import com.google.gson.Gson
import com.google.gson.JsonElement
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

private val gson = Gson()

/** Ejecuta una llamada de Retrofit y traduce cualquier fallo a [AppError] (tabla 8.3). */
suspend fun <T> safeApiCall(
    notFoundMessage: String = "Este evento ya no está disponible.",
    block: suspend () -> T,
): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    AppResult.Failure(mapHttpError(e.code(), e.response()?.errorBody()?.string(), notFoundMessage))
} catch (e: IOException) {
    // Sin red, DNS, timeout...
    AppResult.Failure(AppError.Network())
} catch (e: Exception) {
    AppResult.Failure(AppError.Server("Ocurrió un error inesperado."))
}

/** Para endpoints que devuelven Response<T> (POST/DELETE sin cuerpo útil). */
suspend fun safeApiCallUnit(block: suspend () -> Response<Unit>): AppResult<Unit> =
    when (val r = safeApiCall { block() }) {
        is AppResult.Failure -> r
        is AppResult.Success -> {
            val resp = r.data
            if (resp.isSuccessful) AppResult.Success(Unit)
            else AppResult.Failure(mapHttpError(resp.code(), resp.errorBody()?.string(), "Este evento ya no está disponible."))
        }
    }

fun mapHttpError(code: Int, rawBody: String?, notFoundMessage: String): AppError {
    val body = try {
        rawBody?.let { gson.fromJson(it, ApiErrorDto::class.java) }
    } catch (e: Exception) { null }
    val msg = body?.message?.takeIf { it.isNotBlank() }
    return when (code) {
        400, 422 -> AppError.Validation(msg ?: "Revisa los datos ingresados.", parseFields(body?.fields))
        401 -> AppError.Unauthorized(msg ?: "Credenciales inválidas o sesión expirada.")
        404 -> AppError.NotFound(notFoundMessage)
        409 -> AppError.Conflict(msg ?: "No hay cupos disponibles o ya estás inscrito.", body?.code)
        in 500..599 -> AppError.Server()
        else -> AppError.Server(msg ?: "Error inesperado ($code).")
    }
}

/** "fields" puede venir como { "email": "msg" } o { "email": ["msg1", "msg2"] }. */
private fun parseFields(el: JsonElement?): Map<String, String> {
    if (el == null || !el.isJsonObject) return emptyMap()
    return el.asJsonObject.entrySet().associate { (k, v) ->
        val text = when {
            v.isJsonArray -> v.asJsonArray.joinToString(" ") { it.asStringOrEmpty() }
            else -> v.asStringOrEmpty()
        }
        k to text
    }
}

private fun JsonElement.asStringOrEmpty(): String =
    if (isJsonPrimitive) asString else toString()
