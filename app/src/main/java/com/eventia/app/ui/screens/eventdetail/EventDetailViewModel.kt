package com.eventia.app.ui.screens.eventdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.repository.AttendanceRepository
import com.eventia.app.domain.repository.AuthRepository
import com.eventia.app.domain.repository.EventRepository
import com.eventia.app.domain.repository.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EventDetailUiState(
    val isLoading: Boolean = true,
    val event: Event? = null,
    val isOfflineCopy: Boolean = false,
    val errorMessage: String? = null,
    val notFound: Boolean = false,
    val isFavorite: Boolean = false,
    val isLoggedIn: Boolean = false,
    val attendanceInProgress: Boolean = false,

    val conflictMessage: String? = null,
)

sealed interface EventDetailEffect {
    data class Message(val text: String) : EventDetailEffect
    data object LoginRequired : EventDetailEffect
}

@HiltViewModel
class EventDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val events: EventRepository,
    private val favorites: FavoritesRepository,
    private val attendance: AttendanceRepository,
    private val auth: AuthRepository,
) : ViewModel() {

    private val eventId: Long = checkNotNull(savedState["eventId"])

    private val _state = MutableStateFlow(EventDetailUiState())
    val state: StateFlow<EventDetailUiState> = combine(
        _state,
        favorites.observeFavoriteIds().map { eventId in it },
        auth.currentUser.map { it != null },
    ) { s, fav, logged -> s.copy(isFavorite = fav, isLoggedIn = logged) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _state.value)

    private val _effects = Channel<EventDetailEffect>(Channel.BUFFERED)
    val effects: Flow<EventDetailEffect> = _effects.receiveAsFlow()

    init {
        load()
        viewModelScope.launch {
            auth.currentUser.map { it?.id }.distinctUntilChanged().drop(1).collect { load(silent = true) }
        }
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(isLoading = it.event == null, errorMessage = null) }
            when (val r = events.getEvent(eventId)) {
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, event = r.data.event, isOfflineCopy = r.data.isOfflineCopy,
                        errorMessage = null, notFound = false)
                }
                is AppResult.Failure -> _state.update {
                    when {
                        r.error is AppError.NotFound -> it.copy(isLoading = false, notFound = true, event = null)
                        it.event != null -> it.copy(isLoading = false) // se conservan los datos visibles
                        else -> it.copy(isLoading = false, errorMessage = r.error.message)
                    }
                }
            }
        }
    }

    fun toggleFavorite() {
        val event = _state.value.event ?: return
        viewModelScope.launch { favorites.toggle(event) }
    }

    fun onAttendanceClick() {
        val s = state.value
        val event = s.event ?: return
        if (!s.isLoggedIn) {
            viewModelScope.launch { _effects.send(EventDetailEffect.LoginRequired) }
            return
        }
        if (s.attendanceInProgress) return
        val cancelling = event.isAttending
        if (!cancelling && event.isSoldOut) {
            _state.update { it.copy(conflictMessage = "Este evento ya no tiene cupos disponibles.") }
            return
        }
        _state.update { it.copy(attendanceInProgress = true) }
        viewModelScope.launch {
            val result = if (cancelling) attendance.cancel(eventId) else attendance.attend(eventId)
            when (result) {
                is AppResult.Success -> {

                    _state.update {
                        it.copy(attendanceInProgress = false, event = it.event?.let { e ->
                            e.copy(
                                isAttending = !cancelling,
                                availableSpots = e.availableSpots?.let { n -> if (cancelling) n + 1 else (n - 1).coerceAtLeast(0) },
                            )
                        })
                    }
                    _effects.send(EventDetailEffect.Message(if (cancelling) "Inscripción cancelada" else "¡Inscripción confirmada!"))
                    load(silent = true)
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(attendanceInProgress = false) }
                    when (val e = result.error) {
                        is AppError.Conflict -> {
                            _state.update { it.copy(conflictMessage = e.message) }
                            load(silent = true) // refrescar cupos (sección 8.3)
                        }
                        is AppError.Unauthorized -> Unit // la raíz navega al login (sesión expirada)
                        is AppError.NotFound -> _state.update { it.copy(notFound = true, event = null) }
                        else -> _effects.send(EventDetailEffect.Message(e.message))
                    }
                }
            }
        }
    }

    fun dismissConflict() = _state.update { it.copy(conflictMessage = null) }
}
