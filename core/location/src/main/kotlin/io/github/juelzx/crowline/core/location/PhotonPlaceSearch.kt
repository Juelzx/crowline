package io.github.juelzx.crowline.core.location

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.location.PlaceSearch
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject

/**
 * Searches OpenStreetMap places with the public Photon API (photon.komoot.io): free, no key,
 * and built for search-as-you-type, unlike Nominatim, whose usage policy forbids autocomplete.
 * Fair use applies, so callers debounce typing and only search from a few letters on.
 */
internal class PhotonPlaceSearch @Inject constructor(
    @ApplicationContext private val context: Context,
) : PlaceSearch {

    /**
     * Photon ranks exact name matches first, so "bre" yields hamlets and bank branches named "Bre"
     * and no Bremen. A second query restricted to cities finds those, and they go on top.
     */
    override suspend fun search(query: String, near: GeoPoint?): Result<List<PlaceSuggestion>> =
        withContext(Dispatchers.IO) {
            val language = language()
            val cities = async { request(photonUrl(query, near, language, citiesOnly = true)) }
            val general = async { request(photonUrl(query, near, language, citiesOnly = false)) }
            val citiesResult = cities.await()
            val generalResult = general.await()
            if (citiesResult.isFailure && generalResult.isFailure) {
                generalResult
            } else {
                Result.success(
                    mergeSuggestions(
                        query = query,
                        cities = citiesResult.getOrDefault(emptyList()),
                        general = generalResult.getOrDefault(emptyList()),
                        max = MAX_RESULTS,
                    ),
                )
            }
        }

    private fun request(url: String): Result<List<PlaceSuggestion>> = try {
        Result.success(parsePhotonResponse(fetch(url)))
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: IllegalArgumentException) {
        // Malformed or unexpected JSON: treat like an unreachable service.
        Result.failure(e)
    }

    /** Photon localizes names into German, English or French; anything else gets local names. */
    private fun language(): String {
        val language = context.resources.configuration.locales[0].language
        return language.takeIf { it in PhotonLanguages } ?: "default"
    }

    private fun fetch(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Photon answered ${connection.responseCode}")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        val PhotonLanguages = setOf("de", "en", "fr")
        const val MAX_RESULTS = 6
        const val TIMEOUT_MILLIS = 8_000
        const val USER_AGENT = "Crowline (Android)"
    }
}

/** Request URL; [near] biases results only slightly, so "bre" still finds Bremen from far away. */
internal fun photonUrl(query: String, near: GeoPoint?, language: String, citiesOnly: Boolean): String = buildString {
    append("https://photon.komoot.io/api/?q=")
    append(URLEncoder.encode(query.trim(), Charsets.UTF_8.name()))
    // A few extra results make up for duplicates removed while parsing and merging.
    if (citiesOnly) append("&osm_tag=place:city&limit=$CityResults") else append("&limit=10")
    append("&lang=").append(language)
    if (near != null) {
        append("&lat=").append(near.latitude).append("&lon=").append(near.longitude)
        append("&zoom=8&location_bias_scale=0.2")
    }
}

/**
 * Cities whose name starts with [query] come first; Photon's fuzzy matching would otherwise add
 * unrelated cities. The general results follow, without places already listed.
 */
internal fun mergeSuggestions(
    query: String,
    cities: List<PlaceSuggestion>,
    general: List<PlaceSuggestion>,
    max: Int,
): List<PlaceSuggestion> {
    val prefix = query.trim()
    val matchingCities = cities.filter { it.name.startsWith(prefix, ignoreCase = true) }.take(MaxCitiesOnTop)
    return (matchingCities + general)
        .distinctBy { listOf(it.name, it.locality, it.region, it.country) }
        .take(max)
}

private const val CityResults = 5

/** Leaves room for villages, streets and landmarks below the cities. */
private const val MaxCitiesOnTop = 3
