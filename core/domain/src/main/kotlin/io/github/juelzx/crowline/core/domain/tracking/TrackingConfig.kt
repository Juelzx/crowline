package io.github.juelzx.crowline.core.domain.tracking

/** Tunables for live tracking. Defaults are chosen for walking. */
data class TrackingConfig(
    /** Requested GPS update interval. */
    val updateIntervalMillis: Long = 2_000,
    /** Fixes less accurate than this are ignored completely. */
    val maxAccuracyMeters: Float = 30f,
    /** A fix closer than this to the last recorded one is not stored (GPS jitter while standing). */
    val minRecordDistanceMeters: Double = 3.0,
    /** Scoring starts once the walker is this close to the start point. */
    val startRadiusMeters: Double = 25.0,
    /** The mission finishes once the walker is this close to the end point. */
    val finishRadiusMeters: Double = 25.0,
    /** Fixes at least this accurate count as a good signal. */
    val goodAccuracyMeters: Float = 10f,
    /** Fixes at least this accurate count as a fair signal; worse is poor. */
    val fairAccuracyMeters: Float = 20f,
    /** Without any fix for this long the signal counts as lost. */
    val signalLostAfterMillis: Long = 15_000,
)
