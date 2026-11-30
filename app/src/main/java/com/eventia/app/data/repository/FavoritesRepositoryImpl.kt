package com.eventia.app.data.repository

import com.eventia.app.data.local.db.FavoriteDao
import com.eventia.app.data.local.db.FavoriteEventEntity
import com.eventia.app.data.mapper.toColumns
import com.eventia.app.data.mapper.toDomain
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Favoritos 100 % locales: marcar/desmarcar no requiere conexión (RF-05). */
@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val dao: FavoriteDao,
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<Event>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeFavoriteIds(): Flow<Set<Long>> = dao.observeIds().map { it.toSet() }

    override suspend fun add(event: Event) {
        dao.upsert(FavoriteEventEntity(event.id, event.toColumns(), System.currentTimeMillis()))
    }

    override suspend fun remove(eventId: Long) = dao.delete(eventId)

    override suspend fun toggle(event: Event) {
        if (dao.getById(event.id) != null) remove(event.id) else add(event)
    }
}
