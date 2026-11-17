package io.github.juelzx.crowline.core.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.juelzx.crowline.core.model.GeoPoint
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * North-up OpenStreetMap showing the challenge line from [start] to [end].
 *
 * MapLibre draws line segments straight in Web Mercator, so the rendered line is exactly the
 * rhumb line the app scores against.
 *
 * @param cameraFocus animates the camera whenever a new value arrives.
 * @param contentPadding space covered by overlays; keeps the OSM attribution visible.
 * @param onMapClick called with the tapped coordinate; `null` disables tap handling.
 */
@Composable
fun CrowlineMap(
    start: GeoPoint?,
    end: GeoPoint?,
    modifier: Modifier = Modifier,
    userLocation: GeoPoint? = null,
    cameraFocus: CameraFocus? = null,
    contentPadding: PaddingValues = PaddingValues(),
    onMapClick: ((GeoPoint) -> Unit)? = null,
) {
    if (LocalInspectionMode.current) {
        // MapLibre needs a real device; previews get a plain map-colored surface.
        Box(modifier = modifier.background(PreviewBackground))
        return
    }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val currentOnMapClick by rememberUpdatedState(onMapClick)

    MapLifecycle(mapView, lifecycle)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { loadedMap ->
            loadedMap.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isCompassEnabled = false
                isLogoEnabled = false
            }
            loadedMap.addOnMapClickListener { latLng ->
                val onClick = currentOnMapClick ?: return@addOnMapClickListener false
                val wrapped = latLng.wrap()
                onClick(GeoPoint(wrapped.latitude, wrapped.longitude))
                true
            }
            loadedMap.setStyle(Style.Builder().fromUri(MapStyleUrl)) { loadedStyle ->
                loadedStyle.addCrowlineLayers()
                style = loadedStyle
            }
            map = loadedMap
        }
    }

    LaunchedEffect(style, start, end, userLocation) {
        style?.updateCrowlineLayers(start, end, userLocation)
    }

    LaunchedEffect(map, cameraFocus) {
        val focus = cameraFocus ?: return@LaunchedEffect
        map?.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(focus.target.latitude, focus.target.longitude), focus.zoom),
        )
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    LaunchedEffect(map, contentPadding, density, layoutDirection) {
        with(density) {
            map?.uiSettings?.setAttributionMargins(
                (contentPadding.calculateStartPadding(layoutDirection) + AttributionInset).roundToPx(),
                (contentPadding.calculateTopPadding() + AttributionInset).roundToPx(),
                (contentPadding.calculateEndPadding(layoutDirection) + AttributionInset).roundToPx(),
                (contentPadding.calculateBottomPadding() + AttributionInset).roundToPx(),
            )
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private val AttributionInset = 8.dp
private val PreviewBackground = Color(0xFFE8EBE3)

/** Forwards the host lifecycle to the MapView, which needs explicit start/stop/destroy calls. */
@Composable
private fun MapLifecycle(mapView: MapView, lifecycle: Lifecycle) {
    DisposableEffect(mapView, lifecycle) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart().also { started = true }
                Lifecycle.Event.ON_RESUME -> mapView.onResume().also { resumed = true }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause().also { resumed = false }
                Lifecycle.Event.ON_STOP -> mapView.onStop().also { started = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }
}
