package io.github.juelzx.crowline.core.data.repository

import javax.inject.Inject

/** Injectable time source so repositories stay testable. */
internal fun interface Clock {
    fun nowMillis(): Long
}

internal class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
