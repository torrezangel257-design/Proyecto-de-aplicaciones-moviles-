package com.eventia.app.data.local.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "eventia_session")

/** Datos de sesión persistidos con DataStore (RF-11). */
data class StoredSession(
    val token: String,
    val userId: Long,
    val name: String,
    val email: String,
)

@Singleton
class SessionDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = longPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val CATALOG_SYNC = longPreferencesKey("catalog_last_sync")
    }

    val session: Flow<StoredSession?> = context.dataStore.data.map { p ->
        val token = p[Keys.TOKEN] ?: return@map null
        StoredSession(
            token = token,
            userId = p[Keys.USER_ID] ?: 0L,
            name = p[Keys.USER_NAME].orEmpty(),
            email = p[Keys.USER_EMAIL].orEmpty(),
        )
    }

    /** Se emite cuando el servidor responde 401 con un token guardado. */
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    suspend fun currentToken(): String? = context.dataStore.data.first()[Keys.TOKEN]

    suspend fun save(session: StoredSession) {
        context.dataStore.edit { p ->
            p[Keys.TOKEN] = session.token
            p[Keys.USER_ID] = session.userId
            p[Keys.USER_NAME] = session.name
            p[Keys.USER_EMAIL] = session.email
        }
    }

    suspend fun updateUser(name: String, email: String) {
        context.dataStore.edit { p ->
            p[Keys.USER_NAME] = name
            p[Keys.USER_EMAIL] = email
        }
    }

    suspend fun clear() {
        context.dataStore.edit { p ->
            p.remove(Keys.TOKEN); p.remove(Keys.USER_ID); p.remove(Keys.USER_NAME); p.remove(Keys.USER_EMAIL)
        }
    }

    suspend fun expireSession() {
        clear()
        _expired.tryEmit(Unit)
    }

    // ---- Preferencias: momento de la última descarga del catálogo (RF-14) ----
    val catalogLastSync: Flow<Long?> = context.dataStore.data.map { it[Keys.CATALOG_SYNC] }

    suspend fun setCatalogLastSync(millis: Long) {
        context.dataStore.edit { it[Keys.CATALOG_SYNC] = millis }
    }

    suspend fun getCatalogLastSync(): Long? = catalogLastSync.first()
}
