package com.eventia.app.ui.screens.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.Category
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.repository.EventRepository
import com.eventia.app.domain.repository.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado del catálogo (RF-01, 03, 06, 14). */
data class EventsUiState(
    val query: String = "",
    val selectedCategoryId: Long? = null,
    val categories: List<Category> = emptyList(),
    val events: List<Event> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    /** epoch ms de los datos mostrados si no se pudieron actualizar (caché). */
    val staleSince: Long? = null,
) {
    val hasFilters: Boolean get() = query.isNotBlank() || selectedCategoryId != null
    val selectedCategoryName: String? get() = categories.firstOrNull { it.id == selectedCategoryId }?.name
}

@OptIn(FlowPreview::class)
@HiltViewModel
class EventsViewModel @Inject constructor(
    private val events: EventRepository,
    private val favorites: FavoritesRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    // Filtros en SavedStateHandle: sobreviven a rotación y a muerte del proceso.
    private val query = savedState.getStateFlow(KEY_QUERY, "")
    private val category = savedState.getStateFlow<Long?>(KEY_CATEGORY, null)

    private val _state = MutableStateFlow(EventsUiState(query = query.value, selectedCategoryId = category.value))

    val state: StateFlow<EventsUiState> = combine(_state, favorites.observeFavoriteIds()) { s, favs ->
        s.copy(favoriteIds = favs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _state.value)

    /** Mensajes no bloqueantes (snackbar). */
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        loadCategories()
        load(refresh = false)
        // La búsqueda espera ~300 ms a que el usuario deje de escribir (RF-03).
        viewModelScope.launch {
            combine(query.debounce(300), category) { q, c -> q.trim() to c }
                .distinctUntilChanged()
                .drop(1) // la carga inicial ya se lanzó arriba
                .collect { load(refresh = false) }
        }
    }

    fun onQueryChange(value: String) {
        savedState[KEY_QUERY] = value
        _state.update { it.copy(query = value) }
    }

    fun onCategorySelected(id: Long?) {
        savedState[KEY_CATEGORY] = id
        _state.update { it.copy(selectedCategoryId = id) }
    }

    fun clearFilters() {
        onQueryChange("")
        onCategorySelected(null)
    }

    fun refresh() {
        if (_state.value.categories.isEmpty()) loadCategories()
        load(refresh = true)
    }

    fun retry() = load(refresh = false)

    fun toggleFavorite(event: Event) {
        viewModelScope.launch { favorites.toggle(event) }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            val r = events.getCategories()
            if (r is AppResult.Success) _state.update { it.copy(categories = r.data) }
        }
    }

    private fun load(refresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update {
                if (refresh) it.copy(isRefreshing = true)
                else it.copy(isLoading = it.events.isEmpty(), errorMessage = null)
            }
            val q = query.value.trim().ifEmpty { null }
            when (val r = events.getEvents(q, category.value)) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            events = r.data.events,
                            staleSince = r.data.staleSince,
                            isLoading = false, isRefreshing = false, errorMessage = null,
                        )
                    }
                    if (refresh && r.data.staleSince != null) {
                        _messages.send("No se pudo actualizar. Se muestran los datos guardados.")
                    }
                }
                is AppResult.Failure -> {
                    val hadData = _state.value.events.isNotEmpty()
                    if (refresh && hadData) {
                        // RF-06: si ya había datos se mantienen y se avisa sin bloquear.
                        _state.update { it.copy(isRefreshing = false, isLoading = false) }
                        _messages.send(r.error.message)
                    } else {
                        _state.update {
                            it.copy(events = emptyList(), isLoading = false, isRefreshing = false, errorMessage = r.error.message)
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_CATEGORY = "category"
    }
}
