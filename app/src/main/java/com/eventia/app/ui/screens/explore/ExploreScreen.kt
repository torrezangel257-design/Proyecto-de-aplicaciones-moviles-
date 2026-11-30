package com.eventia.app.ui.screens.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventia.app.core.common.DateFormatter
import com.eventia.app.domain.model.Category
import com.eventia.app.domain.model.Venue
import com.eventia.app.ui.components.EmptyState
import com.eventia.app.ui.components.ErrorState
import com.eventia.app.ui.components.EventCard
import com.eventia.app.ui.components.EventImage
import com.eventia.app.ui.components.LoadingList
import com.eventia.app.ui.components.OfflineBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onEventClick: (Long) -> Unit,
    onVenueClick: (Long) -> Unit,
    onGoToFavorites: () -> Unit,
    eventsViewModel: EventsViewModel = hiltViewModel(),
    venuesViewModel: VenuesViewModel = hiltViewModel(),
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Estados de lista elevados aquí: se conservan al cambiar de pestaña y al volver del detalle (RF-02).
    val eventsListState = rememberLazyListState()
    val venuesListState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        eventsViewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Explorar", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { if (tab == 0) eventsViewModel.refresh() else venuesViewModel.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Eventos") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Lugares") })
            }
            when (tab) {
                0 -> EventsTab(eventsViewModel, eventsListState, onEventClick, onGoToFavorites)
                else -> VenuesTab(venuesViewModel, venuesListState, onVenueClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventsTab(
    viewModel: EventsViewModel,
    listState: LazyListState,
    onEventClick: (Long) -> Unit,
    onGoToFavorites: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SearchField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = "Buscar eventos…",
        )
        CategoryChips(state.categories, state.selectedCategoryId, viewModel::onCategorySelected)
        state.staleSince?.let {
            OfflineBanner(
                "Sin conexión · datos de ${DateFormatter.relative(it)}",
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.isLoading && state.events.isEmpty() -> LoadingList()
                state.errorMessage != null && state.events.isEmpty() -> RefreshableState { ErrorState(
                    title = "No pudimos cargar los eventos",
                    message = state.errorMessage ?: "",
                    onRetry = viewModel::retry,
                    secondaryLabel = "Ver mis favoritos",
                    onSecondary = onGoToFavorites,
                ) }
                state.events.isEmpty() && state.hasFilters -> RefreshableState { EmptyState(
                    title = "Sin coincidencias",
                    message = buildString {
                        append("No hay eventos")
                        state.selectedCategoryName?.let { append(" de \"$it\"") }
                        if (state.query.isNotBlank()) append(" que coincidan con \"${state.query.trim()}\"")
                        append(".")
                    },
                    actionLabel = "Limpiar filtros",
                    onAction = viewModel::clearFilters,
                ) }
                state.events.isEmpty() -> RefreshableState { EmptyState(
                    title = "No hay eventos próximos",
                    message = "Vuelve más tarde o desliza hacia abajo para actualizar.",
                ) }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items(state.events, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            onClick = { onEventClick(event.id) },
                            isFavorite = event.id in state.favoriteIds,
                            onToggleFavorite = { viewModel.toggleFavorite(event) },
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VenuesTab(
    viewModel: VenuesViewModel,
    listState: LazyListState,
    onVenueClick: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SearchField(state.query, viewModel::onQueryChange, "Buscar lugares…")
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.isLoading && state.venues.isEmpty() -> LoadingList()
                state.errorMessage != null && state.venues.isEmpty() -> RefreshableState { ErrorState(
                    title = "No pudimos cargar los lugares",
                    message = state.errorMessage ?: "",
                    onRetry = viewModel::retry,
                ) }
                state.filtered.isEmpty() -> RefreshableState { EmptyState(
                    title = if (state.query.isBlank()) "No hay lugares" else "Sin coincidencias",
                    message = if (state.query.isBlank()) "Aún no hay lugares registrados." else "Ningún lugar coincide con \"${state.query}\".",
                    actionLabel = if (state.query.isBlank()) null else "Limpiar búsqueda",
                    onAction = { viewModel.onQueryChange("") },
                ) }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.filtered, key = { it.id }) { venue ->
                        VenueCard(venue, onClick = { onVenueClick(venue.id) }, modifier = Modifier.widthIn(max = 720.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun VenueCard(venue: Venue, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClickLabel = "Ver lugar ${venue.name}", onClick = onClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        EventImage(
            url = venue.imageUrl,
            contentDescription = "Imagen de ${venue.name}",
            modifier = Modifier.fillMaxWidth().aspectRatio(2.4f),
        )
        Column(Modifier.padding(12.dp)) {
            Text(venue.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            val subtitle = listOfNotNull(
                venue.address?.takeIf { it.isNotBlank() },
                venue.upcomingEventsCount?.let { if (it == 1) "1 evento próximo" else "$it eventos próximos" },
            ).joinToString(" · ")
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onValueChange("") }) {
                Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
fun CategoryChips(categories: List<Category>, selectedId: Long?, onSelect: (Long?) -> Unit) {
    if (categories.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(selected = selectedId == null, onClick = { onSelect(null) }, label = { Text("Todas") })
        }
        items(categories, key = { it.id }) { c ->
            val selected = c.id == selectedId
            FilterChip(
                selected = selected,
                onClick = { onSelect(if (selected) null else c.id) },
                label = { Text(c.name) },
                leadingIcon = if (selected) { { Icon(Icons.Filled.Check, contentDescription = null) } } else null,
            )
        }
    }
}

/**
 * Envuelve un estado vacío/error en un contenedor desplazable con la altura de la pantalla,
 * para que el gesto de deslizar hacia abajo siga funcionando.
 */
@Composable
private fun RefreshableState(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(height)) { content() }
        }
    }
}
