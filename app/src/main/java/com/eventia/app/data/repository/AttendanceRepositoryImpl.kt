package com.eventia.app.data.repository

import com.eventia.app.core.common.AppResult
import com.eventia.app.data.mapper.toDomain
import com.eventia.app.data.remote.EventiaApi
import com.eventia.app.data.remote.dto.EventDto
import com.eventia.app.data.remote.safeApiCall
import com.eventia.app.data.remote.safeApiCallUnit
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.model.MyAttendances
import com.eventia.app.domain.repository.AttendanceRepository
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceRepositoryImpl @Inject constructor(
    private val api: EventiaApi,
    private val gson: Gson,
) : AttendanceRepository {

    override suspend fun attend(eventId: Long): AppResult<Unit> = safeApiCallUnit { api.attend(eventId) }

    override suspend fun cancel(eventId: Long): AppResult<Unit> = safeApiCallUnit { api.cancelAttendance(eventId) }

    override suspend fun myAttendances(): AppResult<MyAttendances> =
        when (val r = safeApiCall { api.myAttendances() }) {
            is AppResult.Failure -> r
            is AppResult.Success -> {
                val now = Instant.now()
                val events = parseEvents(r.data).map { it.copy(isAttending = true) }
                AppResult.Success(
                    MyAttendances(
                        upcoming = events.filterNot { it.isPast(now) }.sortedBy { it.startsAt ?: Instant.MAX },
                        past = events.filter { it.isPast(now) }.sortedByDescending { it.startsAt },
                    )
                )
            }
        }

    /** Acepta [evento, ...], {data:[...]} o [{event:{...}}, ...]. */
    private fun parseEvents(json: JsonElement): List<Event> {
        val array: JsonArray = when {
            json.isJsonArray -> json.asJsonArray
            json.isJsonObject && json.asJsonObject.get("data")?.isJsonArray == true -> json.asJsonObject.getAsJsonArray("data")
            else -> return emptyList()
        }
        return array.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val obj = el.asJsonObject
            val eventJson = obj.get("event")?.takeIf { it.isJsonObject } ?: obj
            runCatching { gson.fromJson(eventJson, EventDto::class.java)?.toDomain() }.getOrNull()
        }
    }
}
