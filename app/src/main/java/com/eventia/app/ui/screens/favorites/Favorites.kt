package com.eventia.app.ui.screens.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventia.app.domain.model.Event
import com.eventia.app.domain.repository.ConnectivityRepository
import com.eventia.app.domain.repository.FavoritesRepository
import com.eventia.app.ui.components.EmptyState
import com.eventia.app.ui.components.EventCard
import com.eventia.app.ui.components.LoadingList
import com.eventia.app.ui.components.OfflineBanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(
    val isLoading: Boolean = true,
    val favorites: List<Event> = emptyList(),
    val isOnline: Boolean = true,
)

/** RF-04/05: favoritos desde Room, funcionan sin Internet. */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repo: FavoritesRepository,
    connectivity: ConnectivityRepository,
) : ViewModel() {

    val state: StateFlow<FavoritesUiState> =
        combine(repo.observeFavorites(), connectivity.isOnline) { favs, online ->
            FavoritesUiState(isLoading = false, favorites = favs, isOnline = online)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    fun remove(event: Event) {
        viewModelScope.launch { repo.remove(event.id) }
    }

    /** "Deshacer": se reinserta la copia guardada del evento. */
    fun undoRemove(event: Event) {
        viewModelScope.launch { repo.add(event) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onEventClick: (Long) -> Unit,
    onExplore: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Favoritos", fontWeight = FontWeight.Bold) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (!state.isOnline) {
                OfflineBanner("Sin conexión · mostrando datos guardados", Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
            when {
                state.isLoading -> LoadingList()
                state.favorites.isEmpty() -> EmptyState(
                    title = "Aún no tienes favoritos",
                    message = "Toca el corazón de un evento para guardarlo y verlo incluso sin conexión.",
                    icon = Icons.Outlined.FavoriteBorder,
                    actionLabel = "Explorar eventos",
                    onAction = onExplore,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.favorites, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            onClick = { onEventClick(event.id) },
                            isFavorite = true,
                            onToggleFavorite = {
                                viewModel.remove(event)
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    val r = snackbar.showSnackbar(
                                        message = "Quitado de favoritos",
                                        actionLabel = "Deshacer",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (r == SnackbarResult.ActionPerformed) viewModel.undoRemove(event)
                                }
                            },
                            modifier = Modifier.widthIn(max = 720.dp).animateItem(),
                        )
                    }
                }
            }
        }
    }
}
