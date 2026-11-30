package com.eventia.app.data.repository

import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.data.local.db.CachedEventDao
import com.eventia.app.data.local.db.CachedEventEntity
import com.eventia.app.data.local.db.FavoriteDao
import com.eventia.app.data.local.session.SessionDataSource
import com.eventia.app.data.mapper.toColumns
import com.eventia.app.data.mapper.toDomain
import com.eventia.app.data.remote.EventiaApi
import com.eventia.app.data.remote.safeApiCall
import com.eventia.app.domain.model.Catalog
import com.eventia.app.domain.model.Category
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.model.EventDetail
import com.eventia.app.domain.repository.EventRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decide la fuente de datos (red o caché Room). La UI no sabe de dónde vienen (RF-14):
 * solo recibe [Catalog.staleSince] para mostrar "Sin conexión · datos de hace X".
 */
@Singleton
class EventRepositoryImpl @Inject constructor(
    private val api: EventiaApi,
    private val cacheDao: CachedEventDao,
    private val favoriteDao: FavoriteDao,
    private val session: SessionDataSource,
) : EventRepository {

    override suspend fun getEvents(query: String?, categoryId: Long?): AppResult<Catalog> {
        val q = query?.trim()?.takeIf { it.isNotEmpty() }
        val result = retryOnceIfUnauthorized { safeApiCall { api.events(q, categoryId) } }

        return when (result) {
            is AppResult.Success -> {
                val events = result.data.mapNotNull { it.toDomain() }.upcomingSorted()
                // Solo el catálogo completo (sin filtros) reemplaza la caché.
                if (q == null && categoryId == null) {
                    cacheDao.replaceAll(events.mapIndexed { i, e -> CachedEventEntity(e.id, e.toColumns(), i) })
                    session.setCatalogLastSync(System.currentTimeMillis())
                }
                AppResult.Success(Catalog(events))
            }
            is AppResult.Failure -> {
                if (result.error !is AppError.Network && result.error !is AppError.Server) return result
                val cached = cacheDao.getAll().map { it.toDomain() }
                if (cached.isEmpty()) return result
                val filtered = cached
                    .filter { q == null || it.title.contains(q, ignoreCase = true) }
                    .filter { categoryId == null || it.category?.id == categoryId }
                    .upcomingSorted()
                AppResult.Success(Catalog(filtered, staleSince = session.getCatalogLastSync() ?: 0L))
            }
        }
    }

    override suspend fun getEvent(id: Long): AppResult<EventDetail> {
        val result = retryOnceIfUnauthorized { safeApiCall { api.event(id) } }
        return when (result) {
            is AppResult.Success -> {
                val event = result.data.toDomain()
                    ?: return AppResult.Failure(AppError.NotFound())
                // Mantener actualizada la copia local del favorito (cupos, fecha...).
                favoriteDao.getById(id)?.let { fav -> favoriteDao.upsert(fav.copy(data = event.toColumns())) }
                AppResult.Success(EventDetail(event))
            }
            is AppResult.Failure -> {
                if (result.error is AppError.Network || result.error is AppError.Server) {
                    val local = favoriteDao.getById(id)?.toDomain() ?: cacheDao.getById(id)?.toDomain()
                    if (local != null) return AppResult.Success(EventDetail(local, isOfflineCopy = true))
                }
                result
            }
        }
    }

    override suspend fun getCategories(): AppResult<List<Category>> {
        return when (val r = safeApiCall { api.categories() }) {
            is AppResult.Success -> AppResult.Success(r.data.mapNotNull { it.toDomain() })
            is AppResult.Failure -> {
                // Sin conexión: categorías deducidas de la caché para que el filtro siga funcionando.
                val fromCache = cacheDao.getAll().mapNotNull { it.toDomain().category }.distinctBy { it.id }
                if (fromCache.isNotEmpty()) AppResult.Success(fromCache.sortedBy { it.name }) else r
            }
        }
    }

    /**
     * Endpoints públicos: si el token guardado expiró, el interceptor borra la sesión al recibir 401
     * y aquí se reintenta una vez ya sin token.
     */
    private suspend fun <T> retryOnceIfUnauthorized(call: suspend () -> AppResult<T>): AppResult<T> {
        val first = call()
        return if (first is AppResult.Failure && first.error is AppError.Unauthorized) call() else first
    }
}

/** Los eventos pasados no se muestran (RF-01). Sin fecha se mantienen al final. */
internal fun List<Event>.upcomingSorted(now: Instant = Instant.now()): List<Event> =
    filterNot { it.isPast(now) }.sortedWith(compareBy<Event, Instant?>(nullsLast()) { it.startsAt })
