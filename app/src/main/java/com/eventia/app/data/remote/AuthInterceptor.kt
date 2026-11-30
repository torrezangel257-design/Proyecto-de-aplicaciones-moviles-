package com.eventia.app.data.remote

import com.eventia.app.data.local.session.SessionDataSource
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adjunta "Authorization: Bearer <token>" si hay sesión.
 * Si una petición que llevaba token recibe 401, borra la sesión local (sección 8.3);
 * el resto de la app reacciona observando el flujo de sesión.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val session: SessionDataSource,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        // Corre en un hilo de OkHttp (no en el principal), por eso runBlocking es aceptable aquí.
        val token = runBlocking { session.currentToken() }
        val original = chain.request()
        val request = if (token != null) {
            original.newBuilder().header("Authorization", "Bearer $token").build()
        } else original

        val response = chain.proceed(request)
        if (response.code == 401 && token != null) {
            runBlocking { session.expireSession() }
        }
        return response
    }
}
