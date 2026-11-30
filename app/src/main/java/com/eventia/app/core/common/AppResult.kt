package com.eventia.app.core.common

/**
 * Resultado de una operación del repositorio. La UI nunca ve excepciones de Retrofit
 * ni códigos HTTP: solo [AppResult.Success] o [AppResult.Failure] con un [AppError] de dominio.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

/** Errores de dominio, mapeados desde la tabla 8.3 del enunciado. */
sealed class AppError(open val message: String) {
    /** Sin Internet o timeout. */
    data class Network(override val message: String = "Sin conexión. Revisa tu Internet e inténtalo de nuevo.") : AppError(message)

    /** 400 / 422: datos inválidos; [fields] relaciona nombre de campo -> mensaje. */
    data class Validation(override val message: String, val fields: Map<String, String> = emptyMap()) : AppError(message)

    /** 401: token ausente, inválido o expirado. */
    data class Unauthorized(override val message: String = "Tu sesión expiró. Inicia sesión de nuevo.") : AppError(message)

    /** 404: recurso inexistente. */
    data class NotFound(override val message: String = "Este evento ya no está disponible.") : AppError(message)

    /** 409: sin cupos o ya inscrito. */
    data class Conflict(override val message: String, val code: String? = null) : AppError(message)

    /** 5xx u otro error inesperado. */
    data class Server(override val message: String = "El servidor tuvo un problema. Inténtalo más tarde.") : AppError(message)
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}
