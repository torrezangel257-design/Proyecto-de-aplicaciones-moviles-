package com.eventia.app.domain.repository

import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.Catalog
import com.eventia.app.domain.model.Category
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.model.EventDetail
import com.eventia.app.domain.model.MyAttendances
import com.eventia.app.domain.model.User
import com.eventia.app.domain.model.Venue
import kotlinx.coroutines.flow.Flow

/*
 * Abstracciones que usan los ViewModels. Ningún ViewModel toca Retrofit, Room ni DataStore
 * directamente (requisito técnico "Repository").
 */

interface EventRepository {
    /** Catálogo de próximos eventos. Si la red falla, devuelve la caché marcada como antigua. */
    suspend fun getEvents(query: String?, categoryId: Long?): AppResult<Catalog>
    suspend fun getEvent(id: Long): AppResult<EventDetail>
    suspend fun getCategories(): AppResult<List<Category>>
}

interface VenueRepository {
    suspend fun getVenues(): AppResult<List<Venue>>
    suspend fun getVenue(id: Long): AppResult<Venue>
    suspend fun getVenueEvents(id: Long): AppResult<List<Event>>
}

interface FavoritesRepository {
    fun observeFavorites(): Flow<List<Event>>
    fun observeFavoriteIds(): Flow<Set<Long>>
    suspend fun add(event: Event)
    suspend fun remove(eventId: Long)
    suspend fun toggle(event: Event)
}

interface AuthRepository {
    val currentUser: Flow<User?>
    /** Emite cuando el servidor invalida la sesión (401). */
    val sessionExpired: Flow<Unit>
    suspend fun isLoggedIn(): Boolean
    suspend fun login(email: String, password: String): AppResult<User>
    suspend fun register(name: String, email: String, password: String): AppResult<User>
    suspend fun refreshProfile(): AppResult<User>
    suspend fun logout()
}

interface AttendanceRepository {
    suspend fun attend(eventId: Long): AppResult<Unit>
    suspend fun cancel(eventId: Long): AppResult<Unit>
    suspend fun myAttendances(): AppResult<MyAttendances>
}

interface ConnectivityRepository {
    val isOnline: Flow<Boolean>
}
