package com.eventia.app.data.remote.dto

import com.google.gson.annotations.SerializedName

/*
 * DTOs de red. Reflejan el JSON del backend (sección 8.2). Todos los campos son anulables:
 * los datos de prueba incluyen eventos sin imagen, sin coordenadas, etc.
 * Los DTOs NUNCA llegan a la UI: se transforman a modelos de dominio en data/mapper.
 */

data class CategoryDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
)

data class VenueDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
    @SerializedName("address") val address: String?,
    @SerializedName("lat", alternate = ["latitude"]) val lat: Double?,
    @SerializedName("lng", alternate = ["lon", "longitude"]) val lng: Double?,
    @SerializedName("imageUrl", alternate = ["image_url", "image"]) val imageUrl: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("openingHours", alternate = ["hours", "schedule", "opening_hours"]) val openingHours: String?,
    @SerializedName("upcomingEventsCount", alternate = ["eventsCount", "upcomingEvents", "events_count"])
    val upcomingEventsCount: Int?,
)

data class EventDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("title", alternate = ["name"]) val title: String?,
    @SerializedName("summary") val summary: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("startsAt", alternate = ["starts_at"]) val startsAt: String?,
    @SerializedName("endsAt", alternate = ["ends_at"]) val endsAt: String?,
    @SerializedName("category") val category: CategoryDto?,
    @SerializedName("imageUrl", alternate = ["image_url"]) val imageUrl: String?,
    @SerializedName("venue") val venue: VenueDto?,
    @SerializedName("capacity") val capacity: Int?,
    @SerializedName("availableSpots", alternate = ["available_spots"]) val availableSpots: Int?,
    @SerializedName("isAttending", alternate = ["is_attending"]) val isAttending: Boolean?,
)

data class UserDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
    @SerializedName("email") val email: String?,
)

data class AuthResponseDto(
    @SerializedName("token", alternate = ["accessToken", "access_token"]) val token: String?,
    @SerializedName("user") val user: UserDto?,
)

data class LoginRequestDto(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
)

data class RegisterRequestDto(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
)

/** Formato de error del backend: { "code": "...", "message": "...", "fields": { ... } } */
data class ApiErrorDto(
    @SerializedName("code") val code: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("fields") val fields: com.google.gson.JsonElement?,
)
