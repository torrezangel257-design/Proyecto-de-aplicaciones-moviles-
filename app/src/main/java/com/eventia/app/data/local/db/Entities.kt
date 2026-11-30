package com.eventia.app.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Columnas comunes de un evento guardado localmente (caché y favoritos). */
data class EventColumns(
    val title: String,
    val summary: String?,
    val description: String?,
    val startsAtMillis: Long?,
    val categoryId: Long?,
    val categoryName: String?,
    val imageUrl: String?,
    val venueId: Long?,
    val venueName: String?,
    val venueAddress: String?,
    val venueLat: Double?,
    val venueLng: Double?,
    val capacity: Int?,
    val availableSpots: Int?,
)

/** Último catálogo descargado (RF-14). Se reemplaza completo en cada actualización exitosa. */
@Entity(tableName = "cached_events")
data class CachedEventEntity(
    @PrimaryKey val id: Long,
    @Embedded val data: EventColumns,
    /** Orden en el que llegó del servidor, para mostrar la caché igual que el catálogo. */
    val position: Int,
)

/** Favoritos (RF-04/05). Guardan una copia del evento para verse sin conexión. */
@Entity(tableName = "favorite_events")
data class FavoriteEventEntity(
    @PrimaryKey val id: Long,
    @Embedded val data: EventColumns,
    val addedAt: Long,
)
