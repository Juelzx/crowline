package io.github.juelzx.crowline.core.map

import io.github.juelzx.crowline.core.model.GeoPoint
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/**
 * OpenFreeMap "Liberty": free OpenStreetMap vector tiles without an API key.
 * The style carries the required OSM attribution, which MapLibre shows via its attribution button.
 */
internal const val MapStyleUrl = "https://tiles.openfreemap.org/styles/liberty"

private const val LineSourceId = "crowline-line"
private const val PointsSourceId = "crowline-points"
private const val UserSourceId = "crowline-user"
private const val TrackSourceId = "crowline-track"

private const val PropertyLabel = "label"
private const val PropertyFill = "fill"
private const val PropertyText = "text"

// Matches the approved design prototype (ink / line orange / location blue).
private const val InkColor = "#14181B"
private const val LineColor = "#F2622E"
private const val UserColor = "#2B6CB0"
private const val White = "#FFFFFF"

// Layer dimensions in density-independent pixels, matching the design prototype.
private const val LineCasingWidth = 9f
private const val LineStrokeWidth = 4.5f
private const val UserHaloRadius = 16f
private const val UserHaloOpacity = 0.2f
private const val UserDotRadius = 6f
private const val UserDotStroke = 2.5f
private const val MarkerRadius = 15f
private const val MarkerStroke = 3f
private const val MarkerTextSize = 14f
private const val TrackWidth = 3.5f
private const val TrackOpacity = 0.85f

/** Glyph font that ships with the Liberty style. */
private val LabelFont = arrayOf("Noto Sans Bold")

/** Adds the empty Crowline sources and layers on top of the base style. */
internal fun Style.addCrowlineLayers() {
    addSource(GeoJsonSource(LineSourceId))
    addSource(GeoJsonSource(PointsSourceId))
    addSource(GeoJsonSource(UserSourceId))
    addSource(GeoJsonSource(TrackSourceId))

    // Bottom to top: line, walked track, user position, A/B markers.
    addLineLayers()
    addPositionLayers()
}

private fun Style.addLineLayers() {
    addLayer(
        LineLayer("crowline-line-casing", LineSourceId).withProperties(
            PropertyFactory.lineColor(White),
            PropertyFactory.lineWidth(LineCasingWidth),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        ),
    )
    addLayer(
        LineLayer("crowline-line-stroke", LineSourceId).withProperties(
            PropertyFactory.lineColor(LineColor),
            PropertyFactory.lineWidth(LineStrokeWidth),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        ),
    )
    addLayer(
        LineLayer("crowline-track", TrackSourceId).withProperties(
            PropertyFactory.lineColor(InkColor),
            PropertyFactory.lineWidth(TrackWidth),
            PropertyFactory.lineOpacity(TrackOpacity),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
}

private fun Style.addPositionLayers() {
    addLayer(
        CircleLayer("crowline-user-halo", UserSourceId).withProperties(
            PropertyFactory.circleRadius(UserHaloRadius),
            PropertyFactory.circleColor(UserColor),
            PropertyFactory.circleOpacity(UserHaloOpacity),
        ),
    )
    addLayer(
        CircleLayer("crowline-user-dot", UserSourceId).withProperties(
            PropertyFactory.circleRadius(UserDotRadius),
            PropertyFactory.circleColor(UserColor),
            PropertyFactory.circleStrokeColor(White),
            PropertyFactory.circleStrokeWidth(UserDotStroke),
        ),
    )
    addLayer(
        CircleLayer("crowline-point-markers", PointsSourceId).withProperties(
            PropertyFactory.circleRadius(MarkerRadius),
            PropertyFactory.circleColor(Expression.toColor(Expression.get(PropertyFill))),
            PropertyFactory.circleStrokeColor(White),
            PropertyFactory.circleStrokeWidth(MarkerStroke),
        ),
    )
    addLayer(
        SymbolLayer("crowline-point-labels", PointsSourceId).withProperties(
            PropertyFactory.textField(Expression.get(PropertyLabel)),
            PropertyFactory.textFont(LabelFont),
            PropertyFactory.textSize(MarkerTextSize),
            PropertyFactory.textColor(Expression.toColor(Expression.get(PropertyText))),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true),
        ),
    )
}

/** Replaces the line, its A/B markers and the user position. `null` hides the respective feature. */
internal fun Style.updateCrowlineLayers(start: GeoPoint?, end: GeoPoint?, userLocation: GeoPoint?) {
    val line = if (start != null && end != null) {
        listOf(Feature.fromGeometry(LineString.fromLngLats(listOf(start.toPoint(), end.toPoint()))))
    } else {
        emptyList()
    }
    val markers = listOfNotNull(
        start?.let { marker(it, label = "A", fill = InkColor, text = White) },
        end?.let { marker(it, label = "B", fill = LineColor, text = InkColor) },
    )
    val user = listOfNotNull(userLocation?.let { Feature.fromGeometry(it.toPoint()) })

    getSourceAs<GeoJsonSource>(LineSourceId)?.setGeoJson(FeatureCollection.fromFeatures(line))
    getSourceAs<GeoJsonSource>(PointsSourceId)?.setGeoJson(FeatureCollection.fromFeatures(markers))
    getSourceAs<GeoJsonSource>(UserSourceId)?.setGeoJson(FeatureCollection.fromFeatures(user))
}

/** Replaces the walked track; one line per segment so pauses leave a gap instead of a jump. */
internal fun Style.updateTrack(track: List<List<GeoPoint>>) {
    val lines = track
        .filter { segment -> segment.size >= 2 }
        .map { segment -> Feature.fromGeometry(LineString.fromLngLats(segment.map { it.toPoint() })) }
    getSourceAs<GeoJsonSource>(TrackSourceId)?.setGeoJson(FeatureCollection.fromFeatures(lines))
}

private fun marker(point: GeoPoint, label: String, fill: String, text: String): Feature =
    Feature.fromGeometry(point.toPoint()).apply {
        addStringProperty(PropertyLabel, label)
        addStringProperty(PropertyFill, fill)
        addStringProperty(PropertyText, text)
    }

private fun GeoPoint.toPoint(): Point = Point.fromLngLat(longitude, latitude)
