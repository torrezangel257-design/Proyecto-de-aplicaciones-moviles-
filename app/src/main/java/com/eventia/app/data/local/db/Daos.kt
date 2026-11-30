package com.eventia.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CachedEventDao {
    @Query("SELECT * FROM cached_events ORDER BY position ASC")
    abstract suspend fun getAll(): List<CachedEventEntity>

    @Query("SELECT * FROM cached_events WHERE id = :id")
    abstract suspend fun getById(id: Long): CachedEventEntity?

    @Query("DELETE FROM cached_events")
    abstract suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<CachedEventEntity>)

    /** Reemplazo atómico: nunca queda la caché vacía a medias. */
    @Transaction
    open suspend fun replaceAll(items: List<CachedEventEntity>) {
        clear()
        insertAll(items)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_events ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEventEntity>>

    @Query("SELECT id FROM favorite_events")
    fun observeIds(): Flow<List<Long>>

    @Query("SELECT * FROM favorite_events WHERE id = :id")
    suspend fun getById(id: Long): FavoriteEventEntity?

    @Upsert
    suspend fun upsert(item: FavoriteEventEntity)

    @Query("DELETE FROM favorite_events WHERE id = :id")
    suspend fun delete(id: Long)
}
