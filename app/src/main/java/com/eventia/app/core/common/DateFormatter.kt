package com.eventia.app.core.common

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Utilidades de fecha. La API envía ISO-8601 con zona horaria ("2026-11-14T20:00:00-04:00");
 * se guarda como [Instant] y se muestra siempre en la zona horaria local del dispositivo.
 */
object DateFormatter {
    private val locale = Locale("es")
    private val shortFmt = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", locale)
    private val longFmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM · HH:mm", locale)

    fun parse(iso: String?): Instant? {
        if (iso.isNullOrBlank()) return null
        return try {
            OffsetDateTime.parse(iso).toInstant()
        } catch (e: DateTimeParseException) {
            try { Instant.parse(iso) } catch (e2: DateTimeParseException) { null }
        }
    }

    fun short(instant: Instant?): String =
        instant?.atZone(ZoneId.systemDefault())?.format(shortFmt)?.replaceFirstChar { it.uppercase() } ?: "Fecha por confirmar"

    fun long(instant: Instant?): String =
        instant?.atZone(ZoneId.systemDefault())?.format(longFmt)?.replaceFirstChar { it.uppercase() } ?: "Fecha por confirmar"

    /** "hace 5 min", "hace 2 h", "hace 3 d" — para el aviso de caché (RF-14). */
    fun relative(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        val d = Duration.ofMillis((now - epochMillis).coerceAtLeast(0))
        return when {
            d.toMinutes() < 1 -> "hace un momento"
            d.toHours() < 1 -> "hace ${d.toMinutes()} min"
            d.toDays() < 1 -> "hace ${d.toHours()} h"
            else -> "hace ${d.toDays()} d"
        }
    }
}
