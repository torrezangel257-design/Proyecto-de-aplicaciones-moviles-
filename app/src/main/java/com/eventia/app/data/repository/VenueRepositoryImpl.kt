package com.eventia.app.data.repository

import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.core.common.map
import com.eventia.app.data.mapper.toDomain
import com.eventia.app.data.remote.EventiaApi
import com.eventia.app.data.remote.safeApiCall
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.model.Venue
import com.eventia.app.domain.repository.VenueRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VenueRepositoryImpl @Inject constructor(
    private val api: EventiaApi,
) : VenueRepository {

    private val venueNotFound = "Este lugar ya no está disponible."

    override suspend fun getVenues(): AppResult<List<Venue>> =
        safeApiCall { api.venues() }.map { list -> list.mapNotNull { it.toDomain() } }

    override suspend fun getVenue(id: Long): AppResult<Venue> =
        when (val r = safeApiCall(venueNotFound) { api.venue(id) }) {
            is AppResult.Failure -> r
            is AppResult.Success -> r.data.toDomain()?.let { AppResult.Success(it) }
                ?: AppResult.Failure(AppError.NotFound(venueNotFound))
        }

    override suspend fun getVenueEvents(id: Long): AppResult<List<Event>> =
        safeApiCall(venueNotFound) { api.venueEvents(id) }
            .map { list -> list.mapNotNull { it.toDomain() }.upcomingSorted() }
}
