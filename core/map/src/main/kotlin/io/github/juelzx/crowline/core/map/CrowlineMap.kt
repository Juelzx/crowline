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
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdate
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * North-up OpenStreetMap showing the challenge line from [start] to [end].
 *
 * MapLibre draws line segments straight in Web Mercator, so the rendered line is exactly the
 * rhumb line the app scores against.
 *
 * @param track walked track, one list per tracking segment.
 * @param cameraFocus animates the camera whenever a new value arrives.
 * @param contentPadding space covered by overlays; keeps the OSM attribution visible.
 * @param interactive `false` turns off all gestures, for static map previews.
 * @param onMapClick called with the tapped coordinate; `null` disables tap handling.
 */
@Composable
fun CrowlineMap(
    start: GeoPoint?,
    end: GeoPoint?,
    modifier: Modifier = Modifier,
    userLocation: GeoPoint? = null,
    track: List<List<GeoPoint>> = emptyList(),
    cameraFocus: CameraFocus? = null,
    contentPadding: PaddingValues = PaddingValues(),
    interactive: Boolean = true,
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
        // TextureView instead of the default SurfaceView: it is part of the normal view hierarchy,
        // so the map slides and fades with Compose screen transitions instead of flickering.
        val options = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        MapView(context, options).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var cameraPlaced by remember { mutableStateOf(false) }
    val currentOnMapClick by rememberUpdatedState(onMapClick)

    MapLifecycle(mapView, lifecycle)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { loadedMap ->
            loadedMap.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isCompassEnabled = false
                isLogoEnabled = false
                // Static previews (e.g. inside a scrolling result screen) must not steal gestures.
                if (!interactive) setAllGesturesEnabled(false)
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

    LaunchedEffect(style, track) {
        style?.updateTrack(track)
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val currentPadding by rememberUpdatedState(contentPadding)
    LaunchedEffect(map, cameraFocus) {
        val focus = cameraFocus ?: return@LaunchedEffect
        val insets = with(density) {
            Insets(
                left = currentPadding.calculateStartPadding(layoutDirection).roundToPx(),
                top = currentPadding.calculateTopPadding().roundToPx(),
                right = currentPadding.calculateEndPadding(layoutDirection).roundToPx(),
                bottom = currentPadding.calculateBottomPadding().roundToPx(),
            )
        }
        val loadedMap = map ?: return@LaunchedEffect
        val update = focus.toCameraUpdate(insets, with(density) { BoundsPadding.roundToPx() })
        // The first position after (re)creating the map jumps, so returning to a screen doesn't
        // replay a zoom from the default camera; later requests animate.
        if (cameraPlaced) {
            loadedMap.animateCamera(update)
        } else {
            loadedMap.moveCamera(update)
            cameraPlaced = true
        }
    }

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
private val BoundsPadding = 56.dp
private val PreviewBackground = Color(0xFFE8EBE3)

/** Screen area covered by overlays, in pixels. */
private data class Insets(val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Centers or fits within the part of the map that is not covered by [insets]. */
private fun CameraFocus.toCameraUpdate(insets: Insets, boundsMarginPx: Int): CameraUpdate = when (this) {
    is CameraFocus.Point -> CameraUpdateFactory.newCameraPosition(
        CameraPosition.Builder()
            .target(target.toLatLng())
            .zoom(zoom)
            .padding(
                insets.left.toDouble(),
                insets.top.toDouble(),
                insets.right.toDouble(),
                insets.bottom.toDouble(),
            )
            .build(),
    )
    is CameraFocus.Bounds -> CameraUpdateFactory.newLatLngBounds(
        LatLngBounds.fromLatLngs(points.map { it.toLatLng() }),
        insets.left + boundsMarginPx,
        insets.top + boundsMarginPx,
        insets.right + boundsMarginPx,
        insets.bottom + boundsMarginPx,
    )
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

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
