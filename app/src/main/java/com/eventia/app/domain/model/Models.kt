package com.eventia.app.domain.model

import com.eventia.app.core.common.GeoUtils
import java.time.Instant

/* Modelos de dominio: lo único que conocen ViewModels y UI. */

data class Category(val id: Long, val name: String)

data class VenueSummary(
    val id: Long?,
    val name: String,
    val address: String?,
    val lat: Double?,
    val lng: Double?,
) {
    val hasValidLocation: Boolean get() = GeoUtils.isValid(lat, lng)
}

data class Event(
    val id: Long,
    val title: String,
    val summary: String?,
    val description: String?,
    val startsAt: Instant?,
    val category: Category?,
    val imageUrl: String?,
    val venue: VenueSummary?,
    val capacity: Int?,
    val availableSpots: Int?,
    val isAttending: Boolean = false,
) {
    val hasValidLocation: Boolean get() = venue?.hasValidLocation == true
    val isSoldOut: Boolean get() = availableSpots != null && availableSpots <= 0
    fun isPast(now: Instant = Instant.now()): Boolean = startsAt?.isBefore(now) == true
}

data class Venue(
    val id: Long,
    val name: String,
    val address: String?,
    val lat: Double?,
    val lng: Double?,
    val imageUrl: String?,
    val description: String?,
    val openingHours: String?,
    val upcomingEventsCount: Int?,
) {
    val hasValidLocation: Boolean get() = GeoUtils.isValid(lat, lng)
}

data class User(val id: Long, val name: String, val email: String)

/** Resultado del catálogo: la UI solo sabe si los datos son "antiguos", no de dónde vienen (RF-14). */
data class Catalog(
    val events: List<Event>,
    /** Si no es null, los datos no se pudieron actualizar y son de este instante (epoch ms). */
    val staleSince: Long? = null,
)

/** Evento con un aviso opcional de que se muestra la copia local (detalle sin conexión). */
data class EventDetail(
    val event: Event,
    val isOfflineCopy: Boolean = false,
)

data class MyAttendances(val upcoming: List<Event>, val past: List<Event>)
