package com.eventia.app.data.mapper

import com.eventia.app.core.common.DateFormatter
import com.eventia.app.data.local.db.CachedEventEntity
import com.eventia.app.data.local.db.EventColumns
import com.eventia.app.data.local.db.FavoriteEventEntity
import com.eventia.app.data.remote.dto.CategoryDto
import com.eventia.app.data.remote.dto.EventDto
import com.eventia.app.data.remote.dto.UserDto
import com.eventia.app.data.remote.dto.VenueDto
import com.eventia.app.domain.model.Category
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.model.User
import com.eventia.app.domain.model.Venue
import com.eventia.app.domain.model.VenueSummary
import java.time.Instant

/* DTO -> dominio. Se descartan elementos sin id (no se pueden abrir ni guardar). */

private fun String?.cleanUrl(): String? = this?.trim()?.takeIf { it.isNotEmpty() && it != "null" }

fun CategoryDto.toDomain(): Category? {
    val id = id ?: return null
    return Category(id, name?.takeIf { it.isNotBlank() } ?: "Sin categoría")
}

fun VenueDto.toSummary(): VenueSummary = VenueSummary(
    id = id,
    name = name?.takeIf { it.isNotBlank() } ?: "Lugar por confirmar",
    address = address,
    lat = lat,
    lng = lng,
)

fun VenueDto.toDomain(): Venue? {
    val id = id ?: return null
    return Venue(
        id = id,
        name = name?.takeIf { it.isNotBlank() } ?: "Lugar sin nombre",
        address = address,
        lat = lat,
        lng = lng,
        imageUrl = imageUrl.cleanUrl(),
        description = description,
        openingHours = openingHours,
        upcomingEventsCount = upcomingEventsCount,
    )
}

fun EventDto.toDomain(): Event? {
    val id = id ?: return null
    return Event(
        id = id,
        title = title?.takeIf { it.isNotBlank() } ?: "Evento sin título",
        summary = summary,
        description = description,
        startsAt = DateFormatter.parse(startsAt),
        category = category?.toDomain(),
        imageUrl = imageUrl.cleanUrl(),
        venue = venue?.toSummary(),
        capacity = capacity,
        availableSpots = availableSpots,
        isAttending = isAttending ?: false,
    )
}

fun UserDto.toDomain(): User = User(id = id ?: 0L, name = name.orEmpty(), email = email.orEmpty())

/* Dominio <-> Room */

fun Event.toColumns(): EventColumns = EventColumns(
    title = title,
    summary = summary,
    description = description,
    startsAtMillis = startsAt?.toEpochMilli(),
    categoryId = category?.id,
    categoryName = category?.name,
    imageUrl = imageUrl,
    venueId = venue?.id,
    venueName = venue?.name,
    venueAddress = venue?.address,
    venueLat = venue?.lat,
    venueLng = venue?.lng,
    capacity = capacity,
    availableSpots = availableSpots,
)

fun EventColumns.toDomain(id: Long): Event = Event(
    id = id,
    title = title,
    summary = summary,
    description = description,
    startsAt = startsAtMillis?.let(Instant::ofEpochMilli),
    category = if (categoryId != null) Category(categoryId, categoryName ?: "Sin categoría") else null,
    imageUrl = imageUrl,
    venue = if (venueName != null || venueId != null) VenueSummary(venueId, venueName ?: "Lugar por confirmar", venueAddress, venueLat, venueLng) else null,
    capacity = capacity,
    availableSpots = availableSpots,
)

fun CachedEventEntity.toDomain(): Event = data.toDomain(id)
fun FavoriteEventEntity.toDomain(): Event = data.toDomain(id)
