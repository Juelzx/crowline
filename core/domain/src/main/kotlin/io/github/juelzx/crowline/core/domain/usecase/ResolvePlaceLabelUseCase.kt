package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.location.ReverseGeocoder
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * Describes where a line runs, e.g. "Stadtpark → Alte Brücke", so routes stay recognizable next to
 * the user's own name. Returns `null` in open terrain where neither end has a name.
 */
class ResolvePlaceLabelUseCase @Inject constructor(
    private val reverseGeocoder: ReverseGeocoder,
) {
    suspend operator fun invoke(start: GeoPoint, end: GeoPoint): String? = coroutineScope {
        val startName = async { reverseGeocoder.placeName(start) }
        val endName = async { reverseGeocoder.placeName(end) }
        placeLabel(startName.await(), endName.await())
    }

    internal companion object {
        fun placeLabel(startName: String?, endName: String?): String? = when {
            startName != null && endName != null && startName != endName -> "$startName → $endName"
            else -> startName ?: endName
        }
    }
}
