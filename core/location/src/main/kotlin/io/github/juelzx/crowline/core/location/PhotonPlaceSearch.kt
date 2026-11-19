package io.github.juelzx.crowline.core.location

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.location.PlaceSearch
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import kotlinx.coroutines.Dispatchers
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

    override suspend fun search(query: String, near: GeoPoint?): Result<List<PlaceSuggestion>> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(parsePhotonResponse(fetch(photonUrl(query, near, language()))).take(MAX_RESULTS))
            } catch (e: IOException) {
                Result.failure(e)
            } catch (e: IllegalArgumentException) {
                // Malformed or unexpected JSON: treat like an unreachable service.
                Result.failure(e)
            }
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
internal fun photonUrl(query: String, near: GeoPoint?, language: String): String = buildString {
    append("https://photon.komoot.io/api/?q=")
    append(URLEncoder.encode(query.trim(), Charsets.UTF_8.name()))
    // A few extra results make up for duplicates removed while parsing.
    append("&limit=10&lang=").append(language)
    if (near != null) {
        append("&lat=").append(near.latitude).append("&lon=").append(near.longitude)
        append("&zoom=8&location_bias_scale=0.2")
    }
}
