package io.github.juelzx.crowline.core.testing

import io.github.juelzx.crowline.core.domain.location.LocationSettings
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.location.PlaceSearch
import io.github.juelzx.crowline.core.domain.location.ReverseGeocoder
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import java.io.IOException

/**
 * Replays [samples] as location updates, or [updates] when set (e.g. a flow with delays to
 * simulate signal loss); [current] answers one-shot requests.
 */
class FakeLocationTracker(
    var samples: List<LocationSample> = emptyList(),
    var current: LocationSample? = null,
    var updates: Flow<LocationSample>? = null,
) : LocationTracker {
    override fun locationUpdates(intervalMillis: Long): Flow<LocationSample> = updates ?: samples.asFlow()

    override suspend fun currentLocation(): LocationSample? = current
}

/**
 * Resolves names from [names]. Set [gate] to hold lookups until it completes, e.g. to observe a
 * loading state.
 */
class FakeReverseGeocoder(
    private val names: Map<GeoPoint, String> = emptyMap(),
) : ReverseGeocoder {
    var gate: CompletableDeferred<Unit>? = null
    val requests = mutableListOf<GeoPoint>()

    override suspend fun placeName(point: GeoPoint): String? {
        requests += point
        gate?.await()
        return names[point]
    }
}

/** Location switch the test can flip. */
class FakeLocationSettings(enabled: Boolean = true) : LocationSettings {
    private val state = MutableStateFlow(enabled)

    override val isLocationEnabled: StateFlow<Boolean> = state

    fun setEnabled(enabled: Boolean) {
        state.value = enabled
    }
}

/** [PlaceSearch] answering from a fixed list by name prefix; [failing] simulates being offline. */
class FakePlaceSearch(
    private val places: List<PlaceSuggestion> = emptyList(),
    var failing: Boolean = false,
) : PlaceSearch {
    val queries = mutableListOf<String>()

    override suspend fun search(query: String, near: GeoPoint?): Result<List<PlaceSuggestion>> {
        queries += query
        if (failing) return Result.failure(IOException("offline"))
        return Result.success(places.filter { it.name.startsWith(query, ignoreCase = true) })
    }
}
