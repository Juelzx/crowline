package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.model.LocationSample
import kotlinx.coroutines.flow.Flow

/** Recorded GPS track of a mission, split into segments (one per tracking session). */
interface TrackRepository {
    /** Segments in recording order, each with its samples in time order. */
    fun observeTrack(missionId: Long): Flow<List<List<LocationSample>>>

    /** Index for the next tracking session of [missionId]: 0 for the first, then last + 1. */
    suspend fun nextSegmentIndex(missionId: Long): Int

    suspend fun appendSample(missionId: Long, segment: Int, sample: LocationSample)
}
