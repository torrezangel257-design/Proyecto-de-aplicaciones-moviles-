package com.eventia.app.data.repository

import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.data.local.session.SessionDataSource
import com.eventia.app.data.local.session.StoredSession
import com.eventia.app.data.mapper.toDomain
import com.eventia.app.data.remote.EventiaApi
import com.eventia.app.data.remote.dto.AuthResponseDto
import com.eventia.app.data.remote.dto.LoginRequestDto
import com.eventia.app.data.remote.dto.RegisterRequestDto
import com.eventia.app.data.remote.safeApiCall
import com.eventia.app.domain.model.User
import com.eventia.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: EventiaApi,
    private val session: SessionDataSource,
) : AuthRepository {

    override val currentUser: Flow<User?> =
        session.session.map { s -> s?.let { User(it.userId, it.name, it.email) } }

    override val sessionExpired: Flow<Unit> = session.expired

    override suspend fun isLoggedIn(): Boolean = session.currentToken() != null

    override suspend fun login(email: String, password: String): AppResult<User> =
        handleAuth(safeApiCall { api.login(LoginRequestDto(email.trim(), password)) })

    override suspend fun register(name: String, email: String, password: String): AppResult<User> =
        handleAuth(safeApiCall { api.register(RegisterRequestDto(name.trim(), email.trim(), password)) })

    private suspend fun handleAuth(result: AppResult<AuthResponseDto>): AppResult<User> {
        val dto = when (result) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.data
        }
        val token = dto.token ?: return AppResult.Failure(AppError.Server("Respuesta inválida del servidor."))
        // Se guarda primero el token para que /me (si hace falta) vaya autenticado.
        session.save(StoredSession(token, dto.user?.id ?: 0L, dto.user?.name.orEmpty(), dto.user?.email.orEmpty()))
        val user = dto.user?.toDomain() ?: when (val me = refreshProfile()) {
            is AppResult.Success -> me.data
            is AppResult.Failure -> User(0, "", "")
        }
        return AppResult.Success(user)
    }

    override suspend fun refreshProfile(): AppResult<User> =
        when (val r = safeApiCall { api.me() }) {
            is AppResult.Failure -> r
            is AppResult.Success -> {
                val user = r.data.toDomain()
                session.updateUser(user.name, user.email)
                AppResult.Success(user)
            }
        }

    override suspend fun logout() = session.clear()
}
