package com.eventia.app.data.remote

import com.eventia.app.data.remote.dto.AuthResponseDto
import com.eventia.app.data.remote.dto.CategoryDto
import com.eventia.app.data.remote.dto.EventDto
import com.eventia.app.data.remote.dto.LoginRequestDto
import com.eventia.app.data.remote.dto.RegisterRequestDto
import com.eventia.app.data.remote.dto.UserDto
import com.eventia.app.data.remote.dto.VenueDto
import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints de la sección 8.1 del enunciado. */
interface EventiaApi {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @GET("me")
    suspend fun me(): UserDto

    @GET("categories")
    suspend fun categories(): List<CategoryDto>

    @GET("events")
    suspend fun events(
        @Query("q") query: String? = null,
        @Query("category") categoryId: Long? = null,
    ): List<EventDto>

    /** Con token (opcional) incluye isAttending. */
    @GET("events/{id}")
    suspend fun event(@Path("id") id: Long): EventDto

    @GET("venues")
    suspend fun venues(): List<VenueDto>

    @GET("venues/{id}")
    suspend fun venue(@Path("id") id: Long): VenueDto

    @GET("venues/{id}/events")
    suspend fun venueEvents(@Path("id") id: Long): List<EventDto>

    @POST("events/{id}/attendance")
    suspend fun attend(@Path("id") id: Long): Response<Unit>

    @DELETE("events/{id}/attendance")
    suspend fun cancelAttendance(@Path("id") id: Long): Response<Unit>

    /**
     * Se recibe como JsonElement porque el enunciado no fija la forma exacta:
     * puede ser una lista de eventos o una lista de { event: {...} }. El repositorio lo normaliza.
     */
    @GET("me/attendances")
    suspend fun myAttendances(): JsonElement
}
