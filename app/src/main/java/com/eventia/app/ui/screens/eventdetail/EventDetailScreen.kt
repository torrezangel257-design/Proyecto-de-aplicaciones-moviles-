package com.eventia.app.ui.screens.eventdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventia.app.core.common.DateFormatter
import com.eventia.app.domain.model.Event
import com.eventia.app.ui.components.EmptyState
import com.eventia.app.ui.components.ErrorState
import com.eventia.app.ui.components.EventImage
import com.eventia.app.ui.components.LoadingList
import com.eventia.app.ui.components.MapMarker
import com.eventia.app.ui.components.OfflineBanner
import com.eventia.app.ui.components.OsmMap
import com.eventia.app.ui.components.Pill
import com.eventia.app.ui.components.openExternalMaps
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    onBack: () -> Unit,
    onVenueClick: (Long) -> Unit,
    onLoginRequired: () -> Unit,
    onSeeOtherEvents: () -> Unit,
    viewModel: EventDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is EventDetailEffect.Message -> snackbar.showSnackbar(effect.text)
                EventDetailEffect.LoginRequired -> onLoginRequired()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    if (state.event != null) {
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (state.isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val event = state.event
            when {
                state.notFound -> EmptyState(
                    title = "Este evento ya no está disponible",
                    message = "Es posible que haya sido eliminado o reprogramado.",
                    icon = Icons.Outlined.EventBusy,
                    actionLabel = "Volver",
                    onAction = onBack,
                )
                state.isLoading && event == null -> LoadingList(count = 2)
                event == null -> ErrorState(
                    title = "No pudimos cargar el evento",
                    message = state.errorMessage ?: "",
                    onRetry = { viewModel.load() },
                )
                else -> EventContent(
                    event = event,
                    isOfflineCopy = state.isOfflineCopy,
                    isLoggedIn = state.isLoggedIn,
                    attendanceInProgress = state.attendanceInProgress,
                    onVenueClick = onVenueClick,
                    onAttendance = viewModel::onAttendanceClick,
                    onDirections = {
                        val ok = openExternalMaps(context, event.venue?.lat, event.venue?.lng,
                            event.venue?.name ?: event.title, event.venue?.address)
                        if (!ok) scope.launch { snackbar.showSnackbar("No hay ninguna aplicación de mapas disponible.") }
                    },
                )
            }
        }
    }

    state.conflictMessage?.let { msg ->
        SoldOutDialog(
            message = msg,
            event = state.event,
            onDismiss = viewModel::dismissConflict,
            onSeeOthers = { viewModel.dismissConflict(); onSeeOtherEvents() },
        )
    }
}

@Composable
private fun EventContent(
    event: Event,
    isOfflineCopy: Boolean,
    isLoggedIn: Boolean,
    attendanceInProgress: Boolean,
    onVenueClick: (Long) -> Unit,
    onAttendance: () -> Unit,
    onDirections: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 720.dp)) {
            EventImage(event.imageUrl, "Imagen de ${event.title}", Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isOfflineCopy) OfflineBanner("Sin conexión · mostrando información guardada")
                event.category?.let { Pill(it.name) }
                Text(event.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                InfoRow(Icons.Outlined.CalendarMonth, DateFormatter.long(event.startsAt))
                event.venue?.let { v ->
                    val venueId = v.id
                    InfoRow(
                        icon = Icons.Outlined.Place,
                        text = if (venueId != null) "${v.name} ›" else v.name,
                        highlight = venueId != null,
                        onClick = venueId?.let { id -> { onVenueClick(id) } },
                    )
                }

                SpotsInfo(event)

                val description = event.description?.takeIf { it.isNotBlank() } ?: event.summary
                if (!description.isNullOrBlank()) {
                    Text("Descripción", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        description,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (expanded) Int.MAX_VALUE else 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (description.length > 240) {
                        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ver menos" else "Ver más") }
                    }
                }

                Text("Ubicación", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LocationPreview(
                    lat = event.venue?.lat, lng = event.venue?.lng,
                    hasValid = event.hasValidLocation,
                    title = event.venue?.name ?: event.title,
                    address = event.venue?.address,
                    onClick = onDirections,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = onDirections, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Cómo llegar")
                    }
                    AttendanceButton(event, isLoggedIn, attendanceInProgress, onAttendance, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AttendanceButton(
    event: Event,
    isLoggedIn: Boolean,
    inProgress: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val label = when {
        !isLoggedIn -> "Inicia sesión para inscribirte"
        event.isAttending -> "Cancelar inscripción"
        event.isSoldOut -> "Sin cupos"
        else -> "Asistiré"
    }
    val colors = if (event.isAttending) ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.error,
    ) else ButtonDefaults.buttonColors()
    Button(
        onClick = onClick,
        enabled = !inProgress && (event.isAttending || !event.isSoldOut || !isLoggedIn),
        colors = colors,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (inProgress) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SpotsInfo(event: Event) {
    val capacity = event.capacity
    val available = event.availableSpots
    if (available == null) return
    val text = if (capacity != null && capacity > 0) "Cupos: $available de $capacity disponibles" else "Cupos disponibles: $available"
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (available <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (capacity != null && capacity > 0) {
        LinearProgressIndicator(
            progress = { ((capacity - available).toFloat() / capacity).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** Mapa pequeño no interactivo; si no hay coordenadas válidas muestra la dirección (RF-09). */
@Composable
fun LocationPreview(lat: Double?, lng: Double?, hasValid: Boolean, title: String, address: String?, onClick: () -> Unit) {
    if (hasValid && lat != null && lng != null) {
        Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp))) {
            OsmMap(
                markers = listOf(MapMarker(0, lat, lng, title)),
                center = GeoPoint(lat, lng),
                zoom = 15.0,
                interactive = false,
                modifier = Modifier.matchParentSize(),
            )
            // Capa transparente: el toque abre la app de mapas y no interfiere con el scroll.
            Box(Modifier.matchParentSize().clickable(onClickLabel = "Abrir en mapas", onClick = onClick))
        }
        address?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        Text(
            buildString {
                append(address?.takeIf { it.isNotBlank() } ?: "Dirección no disponible")
                append("\nUbicación exacta no disponible en el mapa.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SoldOutDialog(message: String, event: Event?, onDismiss: () -> Unit, onSeeOthers: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Sin cupos disponibles") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(message)
                Text("Actualizamos la información del detalle.", style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp))
                val capacity = event?.capacity
                if (capacity != null) {
                    Text("Cupos: ${event?.availableSpots ?: 0} de $capacity", fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Entendido") } },
        dismissButton = { TextButton(onClick = onSeeOthers) { Text("Ver otros eventos") } },
    )
}
