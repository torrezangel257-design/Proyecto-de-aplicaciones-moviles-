package com.eventia.app.ui.components

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.eventia.app.R
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

data class MapMarker(
    val id: Long,
    val lat: Double,
    val lng: Double,
    val title: String,
)

@SuppressLint("ClickableViewAccessibility")
@Composable
fun OsmMap(
    markers: List<MapMarker>,
    modifier: Modifier = Modifier,
    selectedId: Long? = null,
    center: GeoPoint? = null,
    zoom: Double = 14.0,
    interactive: Boolean = true,
    myLocation: GeoPoint? = null,
    onMarkerClick: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnClick = rememberUpdatedState(onMarkerClick)

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(interactive)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(zoom)
            controller.setCenter(center ?: GeoPoint(-17.3935, -66.1570)) // Cochabamba por defecto
            if (!interactive) setOnTouchListener { _, _ -> true }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(center) {
        center?.let { mapView.controller.animateTo(it) }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()
            val normalIcon = ContextCompat.getDrawable(context, R.drawable.marker_event)
            val selectedIcon = ContextCompat.getDrawable(context, R.drawable.marker_selected)
            markers.forEach { m ->
                val marker = Marker(map).apply {
                    position = GeoPoint(m.lat, m.lng)
                    title = m.title
                    icon = if (m.id == selectedId) selectedIcon else normalIcon
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ ->
                        currentOnClick.value(m.id)
                        true
                    }
                }
                map.overlays.add(marker)
            }
            myLocation?.let { loc ->
                map.overlays.add(Marker(map).apply {
                    position = loc
                    title = "Tu ubicación"
                    icon = ContextCompat.getDrawable(context, R.drawable.marker_me)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    setOnMarkerClickListener { _, _ -> true }
                })
            }
            map.invalidate()
        },
    )
}
