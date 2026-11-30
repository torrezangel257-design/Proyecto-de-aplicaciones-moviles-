package com.eventia.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CachedEventEntity::class, FavoriteEventEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cachedEventDao(): CachedEventDao
    abstract fun favoriteDao(): FavoriteDao
}
