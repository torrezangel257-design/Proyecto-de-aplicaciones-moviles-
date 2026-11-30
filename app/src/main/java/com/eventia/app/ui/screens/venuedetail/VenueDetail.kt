package com.eventia.app.ui.screens.venuedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventia.app.core.common.AppError
import com.eventia.app.core.common.AppResult
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.model.Venue
import com.eventia.app.domain.repository.FavoritesRepository
import com.eventia.app.domain.repository.VenueRepository
import com.eventia.app.ui.components.EmptyState
import com.eventia.app.ui.components.ErrorState
import com.eventia.app.ui.components.EventCard
import com.eventia.app.ui.components.EventImage
import com.eventia.app.ui.components.LoadingList
import com.eventia.app.ui.components.openExternalMaps
import com.eventia.app.ui.screens.eventdetail.InfoRow
import com.eventia.app.ui.screens.eventdetail.LocationPreview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VenueDetailUiState(
    val isLoading: Boolean = true,
    val venue: Venue? = null,
    val errorMessage: String? = null,
    val notFound: Boolean = false,
    val events: List<Event> = emptyList(),
    val eventsLoading: Boolean = true,
    val eventsError: String? = null,
    val favoriteIds: Set<Long> = emptySet(),
)

@HiltViewModel
class VenueDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: VenueRepository,
    private val favorites: FavoritesRepository,
) : ViewModel() {
    private val venueId: Long = checkNotNull(savedState["venueId"])
    private val _state = MutableStateFlow(VenueDetailUiState())
    val state: StateFlow<VenueDetailUiState> = combine(_state, favorites.observeFavoriteIds()) { s, f -> s.copy(favoriteIds = f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _state.value)

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = it.venue == null, errorMessage = null, eventsLoading = true, eventsError = null) }
            // Detalle y próximos eventos en paralelo.
            val venueCall = async { repo.getVenue(venueId) }
            val eventsCall = async { repo.getVenueEvents(venueId) }
            when (val v = venueCall.await()) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, venue = v.data) }
                is AppResult.Failure -> _state.update {
                    if (v.error is AppError.NotFound) it.copy(isLoading = false, notFound = true)
                    else it.copy(isLoading = false, errorMessage = v.error.message)
                }
            }
            when (val e = eventsCall.await()) {
                is AppResult.Success -> _state.update { it.copy(eventsLoading = false, events = e.data) }
                is AppResult.Failure -> _state.update { it.copy(eventsLoading = false, eventsError = e.error.message) }
            }
        }
    }

    fun toggleFavorite(event: Event) {
        viewModelScope.launch { favorites.toggle(event) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueDetailScreen(
    onBack: () -> Unit,
    onEventClick: (Long) -> Unit,
    viewModel: VenueDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.venue?.name ?: "Lugar", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val venue = state.venue
            when {
                state.notFound -> EmptyState(
                    title = "Este lugar ya no está disponible",
                    message = "Puede que haya sido eliminado.",
                    actionLabel = "Volver", onAction = onBack,
                )
                state.isLoading && venue == null -> LoadingList(count = 2)
                venue == null -> ErrorState(
                    title = "No pudimos cargar el lugar",
                    message = state.errorMessage ?: "",
                    onRetry = viewModel::load,
                )
                else -> {
                    val onDirections = {
                        if (!openExternalMaps(context, venue.lat, venue.lng, venue.name, venue.address)) {
                            scope.launch { snackbar.showSnackbar("No hay ninguna aplicación de mapas disponible.") }
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item {
                            Column(Modifier.widthIn(max = 720.dp)) {
                                EventImage(venue.imageUrl, "Imagen de ${venue.name}", Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(venue.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    venue.address?.takeIf { it.isNotBlank() }?.let { InfoRow(Icons.Outlined.Place, it) }
                                    venue.openingHours?.takeIf { it.isNotBlank() }?.let { InfoRow(Icons.Outlined.Schedule, it) }
                                    venue.description?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    LocationPreview(venue.lat, venue.lng, venue.hasValidLocation, venue.name, null, onDirections)
                                    OutlinedButton(onClick = onDirections, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                        Text("Cómo llegar")
                                    }
                                    Text("Próximos eventos aquí", style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                                }
                            }
                        }
                        when {
                            state.eventsLoading -> item { CircularProgressIndicator(Modifier.padding(16.dp)) }
                            state.eventsError != null -> item {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(state.eventsError ?: "", color = MaterialTheme.colorScheme.error)
                                    TextButton(onClick = viewModel::load) { Text("Reintentar") }
                                }
                            }
                            state.events.isEmpty() -> item {
                                Text("No hay eventos próximos en este lugar.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp))
                            }
                            else -> items(state.events, key = { it.id }) { event ->
                                // Misma tarjeta que en el catálogo y favoritos (RF-13).
                                EventCard(
                                    event = event,
                                    onClick = { onEventClick(event.id) },
                                    isFavorite = event.id in state.favoriteIds,
                                    onToggleFavorite = { viewModel.toggleFavorite(event) },
                                    showVenue = false,
                                    modifier = Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
