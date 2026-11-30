package com.eventia.app.ui.screens.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventia.app.core.common.DateFormatter
import com.eventia.app.domain.model.Event
import com.eventia.app.ui.components.ErrorState
import com.eventia.app.ui.components.EventImage
import com.eventia.app.ui.components.MapMarker
import com.eventia.app.ui.components.OfflineBanner
import com.eventia.app.ui.components.OsmMap
import com.eventia.app.ui.components.Pill
import com.eventia.app.ui.screens.explore.CategoryChips
import com.eventia.app.ui.screens.explore.SearchField
import org.osmdroid.util.GeoPoint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    onEventClick: (Long) -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var centerRequest by remember { mutableStateOf<GeoPoint?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> viewModel.onLocationPermissionResult(result.values.any { it }) }

    val markers = state.mappable.map { e -> MapMarker(e.id, e.venue!!.lat!!, e.venue.lng!!, e.title) }
    val myLocation = if (state.myLat != null && state.myLng != null) GeoPoint(state.myLat!!, state.myLng!!) else null
    val initialCenter = remember(markers.isNotEmpty()) {
        markers.firstOrNull()?.let { GeoPoint(it.lat, it.lng) }
    }

    Box(Modifier.fillMaxSize()) {
        OsmMap(
            markers = markers,
            selectedId = state.selectedEventId,
            center = centerRequest ?: initialCenter,
            zoom = 13.0,
            myLocation = myLocation,
            onMarkerClick = viewModel::onMarkerClick,
            modifier = Modifier.fillMaxSize(),
        )

        // Controles superiores: búsqueda + categorías + avisos.
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                Column(Modifier.padding(bottom = 8.dp)) {
                    SearchField(state.query, viewModel::onQueryChange, "Buscar en el mapa…")
                    CategoryChips(state.categories, state.selectedCategoryId, viewModel::onCategorySelected)
                }
            }
            state.staleSince?.let {
                OfflineBanner("Sin conexión · datos de ${DateFormatter.relative(it)}", Modifier.padding(8.dp))
            }
            if (!state.isLoading && state.errorMessage == null && state.events.isNotEmpty() && markers.isEmpty()) {
                OfflineBanner("Ningún evento de este filtro tiene ubicación en el mapa.", Modifier.padding(8.dp))
            }
            if (state.locationDenied) {
                OfflineBanner("Permiso de ubicación denegado: el mapa sigue funcionando sin distancias.", Modifier.padding(8.dp))
            }
        }

        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            state.errorMessage != null -> Surface(
                Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(16.dp), shadowElevation = 4.dp,
            ) {
                Box(Modifier.heightIn(max = 360.dp)) {
                    ErrorState("No pudimos cargar el mapa", state.errorMessage ?: "", onRetry = viewModel::load)
                }
            }
        }

        // RF-10 (opcional): centrar en mi ubicación.
        SmallFloatingActionButton(
            onClick = {
                if (myLocation != null) centerRequest = myLocation
                else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(48.dp),
        ) {
            Icon(Icons.Filled.MyLocation, contentDescription = "Centrar en mi ubicación")
        }
    }

    // RF-08: hoja inferior con el resumen del evento seleccionado.
    state.selectedEvent?.let { event ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = viewModel::dismissSelection, sheetState = sheetState) {
            EventSummary(
                event = event,
                distance = state.distanceTo(event),
                onDetail = {
                    viewModel.dismissSelection()
                    onEventClick(event.id)
                },
            )
        }
    }
}

@Composable
private fun EventSummary(event: Event, distance: String?, onDetail: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            EventImage(event.imageUrl, "Imagen de ${event.title}", Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                event.category?.let { Pill(it.name) }
                Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(DateFormatter.short(event.startsAt), distance).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                event.venue?.let {
                    Text(it.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Button(onClick = onDetail, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Ver detalle") }
    }
}
