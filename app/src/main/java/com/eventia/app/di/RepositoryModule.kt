package com.eventia.app.di

import com.eventia.app.data.connectivity.NetworkMonitor
import com.eventia.app.data.repository.AttendanceRepositoryImpl
import com.eventia.app.data.repository.AuthRepositoryImpl
import com.eventia.app.data.repository.EventRepositoryImpl
import com.eventia.app.data.repository.FavoritesRepositoryImpl
import com.eventia.app.data.repository.VenueRepositoryImpl
import com.eventia.app.domain.repository.AttendanceRepository
import com.eventia.app.domain.repository.AuthRepository
import com.eventia.app.domain.repository.ConnectivityRepository
import com.eventia.app.domain.repository.EventRepository
import com.eventia.app.domain.repository.FavoritesRepository
import com.eventia.app.domain.repository.VenueRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Enlaza cada interfaz de repositorio con su implementación. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository
    @Binds @Singleton abstract fun bindVenueRepository(impl: VenueRepositoryImpl): VenueRepository
    @Binds @Singleton abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindAttendanceRepository(impl: AttendanceRepositoryImpl): AttendanceRepository
    @Binds @Singleton abstract fun bindConnectivity(impl: NetworkMonitor): ConnectivityRepository
}
