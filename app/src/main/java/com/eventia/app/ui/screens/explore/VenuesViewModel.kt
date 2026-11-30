package com.eventia.app.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.Venue
import com.eventia.app.domain.repository.VenueRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VenuesUiState(
    val venues: List<Venue> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
) {
    /** Búsqueda local por nombre o dirección. */
    val filtered: List<Venue>
        get() = if (query.isBlank()) venues else venues.filter {
            it.name.contains(query, true) || it.address?.contains(query, true) == true
        }
}

@HiltViewModel
class VenuesViewModel @Inject constructor(
    private val repo: VenueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(VenuesUiState())
    val state: StateFlow<VenuesUiState> = _state.asStateFlow()

    init { load(false) }

    fun onQueryChange(v: String) = _state.update { it.copy(query = v) }

    fun refresh() = load(true)
    fun retry() = load(false)

    private fun load(refresh: Boolean) {
        viewModelScope.launch {
            _state.update { if (refresh) it.copy(isRefreshing = true) else it.copy(isLoading = it.venues.isEmpty(), errorMessage = null) }
            when (val r = repo.getVenues()) {
                is AppResult.Success -> _state.update {
                    it.copy(venues = r.data, isLoading = false, isRefreshing = false, errorMessage = null)
                }
                is AppResult.Failure -> _state.update {
                    // Si ya había lugares visibles se conservan.
                    if (it.venues.isNotEmpty()) it.copy(isLoading = false, isRefreshing = false)
                    else it.copy(isLoading = false, isRefreshing = false, errorMessage = r.error.message)
                }
            }
        }
    }
}
