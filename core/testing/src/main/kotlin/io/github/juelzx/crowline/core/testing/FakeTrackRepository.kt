package io.github.juelzx.crowline.core.testing

import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.model.LocationSample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [TrackRepository]. */
class FakeTrackRepository : TrackRepository {

    private data class Entry(val missionId: Long, val segment: Int, val sample: LocationSample)

    private val entries = MutableStateFlow<List<Entry>>(emptyList())

    /** `(segment, sample)` pairs of [missionId] in insertion order. */
    fun samples(missionId: Long): List<Pair<Int, LocationSample>> =
        entries.value.filter { it.missionId == missionId }.map { it.segment to it.sample }

    fun add(missionId: Long, segment: Int, sample: LocationSample) {
        entries.value += Entry(missionId, segment, sample)
    }

    override fun observeTrack(missionId: Long): Flow<List<List<LocationSample>>> = entries.map { all ->
        all.filter { it.missionId == missionId }
            .groupBy(Entry::segment)
            .toSortedMap()
            .values
            .map { segment -> segment.map(Entry::sample) }
    }

    override suspend fun nextSegmentIndex(missionId: Long): Int =
        (samples(missionId).maxOfOrNull { it.first } ?: -1) + 1

    override suspend fun appendSample(missionId: Long, segment: Int, sample: LocationSample) =
        add(missionId, segment, sample)
}
