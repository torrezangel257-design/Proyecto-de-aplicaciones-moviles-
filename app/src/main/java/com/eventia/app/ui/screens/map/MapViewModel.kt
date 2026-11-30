package com.eventia.app.ui.screens.map

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppResult
import com.eventia.app.core.common.GeoUtils
import com.eventia.app.data.connectivity.LocationProvider
import com.eventia.app.domain.model.Category
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val staleSince: Long? = null,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val query: String = "",
    /** Todos los eventos de la categoría elegida (con y sin coordenadas). */
    val events: List<Event> = emptyList(),
    val selectedEventId: Long? = null,
    val myLat: Double? = null,
    val myLng: Double? = null,
    val locationDenied: Boolean = false,
) {
    /** RF-07: solo eventos con coordenadas válidas generan marcador. */
    val mappable: List<Event>
        get() = events.filter { it.hasValidLocation }
            .filter { query.isBlank() || it.title.contains(query, true) }
    val withoutLocationCount: Int get() = events.count { !it.hasValidLocation }
    val selectedEvent: Event? get() = events.firstOrNull { it.id == selectedEventId }

    fun distanceTo(e: Event): String? {
        val la = myLat ?: return null
        val lo = myLng ?: return null
        val v = e.venue ?: return null
        if (!v.hasValidLocation) return null
        return GeoUtils.formatDistance(GeoUtils.distanceMeters(la, lo, v.lat!!, v.lng!!))
    }
}

@HiltViewModel
class MapViewModel @Inject constructor(
    private val repo: EventRepository,
    private val location: LocationProvider,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(
        MapUiState(selectedCategoryId = savedState.get<Long>(KEY_CAT), selectedEventId = savedState.get<Long>(KEY_SEL))
    )
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            (repo.getCategories() as? AppResult.Success)?.let { r -> _state.update { it.copy(categories = r.data) } }
        }
        load()
        if (location.hasPermission()) locate()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = it.events.isEmpty(), errorMessage = null) }
            when (val r = repo.getEvents(null, _state.value.selectedCategoryId)) {
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, events = r.data.events, staleSince = r.data.staleSince)
                }
                is AppResult.Failure -> _state.update {
                    if (it.events.isNotEmpty()) it.copy(isLoading = false)
                    else it.copy(isLoading = false, errorMessage = r.error.message)
                }
            }
        }
    }

    /** El mapa respeta el filtro de categoría (RF-07). */
    fun onCategorySelected(id: Long?) {
        savedState[KEY_CAT] = id
        _state.update { it.copy(selectedCategoryId = id, selectedEventId = null, events = emptyList()) }
        load()
    }

    fun onQueryChange(q: String) = _state.update { it.copy(query = q) }

    fun onMarkerClick(id: Long) {
        savedState[KEY_SEL] = id
        _state.update { it.copy(selectedEventId = id) }
    }

    fun dismissSelection() {
        savedState[KEY_SEL] = null
        _state.update { it.copy(selectedEventId = null) }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) locate() else _state.update { it.copy(locationDenied = true) }
    }

    private fun locate() {
        viewModelScope.launch {
            val loc = location.currentLocation() ?: return@launch
            _state.update { it.copy(myLat = loc.latitude, myLng = loc.longitude, locationDenied = false) }
        }
    }

    private companion object {
        const val KEY_CAT = "map_category"
        const val KEY_SEL = "map_selected"
    }
}
