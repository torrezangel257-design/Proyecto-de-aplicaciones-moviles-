package com.eventia.app

import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.DateFormatter
import com.eventia.app.core.common.GeoUtils
import com.eventia.app.data.remote.mapHttpError
import com.eventia.app.data.repository.upcomingSorted
import com.eventia.app.domain.model.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CoreLogicTest {

    @Test
    fun `coordenadas invalidas no generan marcador`() {
        assertFalse(GeoUtils.isValid(-17.39, null))
        assertFalse(GeoUtils.isValid(null, null))
        assertFalse(GeoUtils.isValid(0.0, 0.0))
        assertFalse(GeoUtils.isValid(120.0, 10.0))
        assertTrue(GeoUtils.isValid(-17.3935, -66.157))
    }

    @Test
    fun `fecha ISO con zona horaria se interpreta correctamente`() {
        val instant = DateFormatter.parse("2026-11-14T20:00:00-04:00")
        assertEquals(Instant.parse("2026-11-15T00:00:00Z"), instant)
        assertNull(DateFormatter.parse("no-es-fecha"))
        assertNull(DateFormatter.parse(null))
    }

    @Test
    fun `eventos pasados se excluyen y se ordenan por fecha`() {
        val now = Instant.parse("2026-11-20T00:00:00Z")
        val events = listOf(
            event(1, "2026-11-25T00:00:00Z"),
            event(2, "2026-11-10T00:00:00Z"), // pasado
            event(3, "2026-11-21T00:00:00Z"),
            event(4, null),                    // sin fecha: al final
        )
        assertEquals(listOf(3L, 1L, 4L), events.upcomingSorted(now).map { it.id })
    }

    @Test
    fun `errores http se mapean segun la tabla 8_3`() {
        val validation = mapHttpError(422, """{"code":"invalid","message":"Datos inválidos","fields":{"email":["ya existe"]}}""", "x")
        assertTrue(validation is AppError.Validation)
        assertEquals("ya existe", (validation as AppError.Validation).fields["email"])

        assertTrue(mapHttpError(401, null, "x") is AppError.Unauthorized)
        assertEquals("No disponible", mapHttpError(404, "<html>", "No disponible").message)
        val conflict = mapHttpError(409, """{"code":"no_spots","message":"Sin cupos"}""", "x")
        assertTrue(conflict is AppError.Conflict)
        assertEquals("Sin cupos", conflict.message)
        assertTrue(mapHttpError(503, null, "x") is AppError.Server)
    }

    private fun event(id: Long, iso: String?) = Event(
        id = id, title = "E$id", summary = null, description = null,
        startsAt = iso?.let(Instant::parse), category = null, imageUrl = null, venue = null,
        capacity = null, availableSpots = null,
    ).also { assertNotNull(it) }
}
