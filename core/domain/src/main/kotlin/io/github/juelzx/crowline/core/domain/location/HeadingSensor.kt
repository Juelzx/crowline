package io.github.juelzx.crowline.core.domain.location

import kotlinx.coroutines.flow.Flow

/** Which way the phone's top edge points. Implemented in :core:location. */
interface HeadingSensor {
    /**
     * Cold flow of headings in degrees clockwise from **magnetic** north (0..360). Converting to
     * true north needs the local declination, which the caller can derive from its position.
     * Empty if the device has no suitable sensor.
     */
    fun magneticHeadings(): Flow<Double>
}
