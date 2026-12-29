package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "NearbyPlacesRepo"
private const val USER_AGENT = "ExploreIndiaApp/1.0 (youth-tourism-android)"

enum class PlaceType(val label: String, val mapsQuery: String) {
    HOTEL("Hotels", "hotels"),
    RESTAURANT("Restaurants", "restaurants"),
    HOSPITAL("Hospitals", "hospitals")
}

data class NearbyPlace(
    val id: String,
    val name: String,
    val type: PlaceType,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Float,
    val address: String,
    val phone: String = "",
    val detail: String = ""
)

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val label: String
)

class NearbyPlacesRepository {

    @SuppressLint("MissingPermission")
    fun getLastKnownDeviceLocation(context: Context): GeoPoint? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var best: Location? = null
            for (provider in providers) {
                val enabled = runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
                if (!enabled) continue
                val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                if (best == null || loc.accuracy < best.accuracy) {
                    best = loc
                }
            }
            best?.let {
                GeoPoint(it.latitude, it.longitude, "Your current location")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read last known location", e)
            null
        }
    }

    suspend fun geocodeCity(query: String): Result<GeoPoint> = withContext(Dispatchers.IO) {
        try {
            val clean = query.trim()
            require(clean.isNotBlank()) { "Enter a city or area name in India." }
            val encoded = URLEncoder.encode("$clean, India", "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Location lookup failed (HTTP $code)."))
                }
                val body = readStream(conn)
                val arr = JSONArray(body)
                if (arr.length() == 0) {
                    return@withContext Result.failure(IllegalStateException("Could not find \"$clean\". Try another city."))
                }
                val first = arr.getJSONObject(0)
                Result.success(
                    GeoPoint(
                        latitude = first.getString("lat").toDouble(),
                        longitude = first.getString("lon").toDouble(),
                        label = first.optString("display_name", clean).split(",").take(2).joinToString(", ")
                    )
                )
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Geocoding failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchNearbyPlaces(
        point: GeoPoint,
        type: PlaceType,
        radiusMeters: Int = 5000
    ): Result<List<NearbyPlace>> = withContext(Dispatchers.IO) {
        try {
            val filterClause = when (type) {
                PlaceType.HOTEL -> """
                    node["tourism"~"^(hotel|hostel|guest_house)$"](around:$radiusMeters,${point.latitude},${point.longitude});
                    way["tourism"~"^(hotel|hostel|guest_house)$"](around:$radiusMeters,${point.latitude},${point.longitude});
                """.trimIndent()

                PlaceType.RESTAURANT -> """
                    node["amenity"~"^(restaurant|cafe|fast_food)$"](around:$radiusMeters,${point.latitude},${point.longitude});
                    way["amenity"~"^(restaurant|cafe|fast_food)$"](around:$radiusMeters,${point.latitude},${point.longitude});
                """.trimIndent()

                PlaceType.HOSPITAL -> """
                    node["amenity"~"^(hospital|clinic|doctors)$"](around:$radiusMeters,${point.latitude},${point.longitude});
                    way["amenity"~"^(hospital|clinic|doctors)$"](around:$radiusMeters,${point.latitude},${point.longitude});
                """.trimIndent()
            }

            val overpassQuery = "[out:json][timeout:12];($filterClause);out center 25;"
            val encoded = URLEncoder.encode(overpassQuery, "UTF-8")
            val url = URL("https://overpass-api.de/api/interpreter?data=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Nearby lookup temporarily unavailable (HTTP $code).")
                    )
                }
                val body = readStream(conn)
                val elements = JSONObject(body).optJSONArray("elements") ?: JSONArray()
                val places = buildList {
                    for (i in 0 until elements.length()) {
                        val el = elements.optJSONObject(i) ?: continue
                        val tags = el.optJSONObject("tags") ?: continue
                        val name = tags.optString("name").trim()
                        if (name.isBlank()) continue

                        val lat = when {
                            el.has("lat") -> el.optDouble("lat", Double.NaN)
                            el.has("center") -> el.optJSONObject("center")?.optDouble("lat", Double.NaN) ?: Double.NaN
                            else -> Double.NaN
                        }
                        val lon = when {
                            el.has("lon") -> el.optDouble("lon", Double.NaN)
                            el.has("center") -> el.optJSONObject("center")?.optDouble("lon", Double.NaN) ?: Double.NaN
                            else -> Double.NaN
                        }
                        if (lat.isNaN() || lon.isNaN()) continue

                        val distArray = FloatArray(1)
                        Location.distanceBetween(point.latitude, point.longitude, lat, lon, distArray)

                        val addressParts = listOfNotNull(
                            tags.optString("addr:street").takeIf { it.isNotBlank() },
                            tags.optString("addr:suburb").takeIf { it.isNotBlank() },
                            tags.optString("addr:city").takeIf { it.isNotBlank() }
                        )
                        val detail = when (type) {
                            PlaceType.HOTEL -> tags.optString("tourism").replace("_", " ").replaceFirstChar { it.uppercase() }
                            PlaceType.RESTAURANT -> tags.optString("cuisine").ifBlank { tags.optString("amenity") }
                                .replace(";", ", ").replace("_", " ").replaceFirstChar { it.uppercase() }
                            PlaceType.HOSPITAL -> {
                                val emergency = if (tags.optString("emergency") == "yes") "24×7 Emergency" else ""
                                val kind = tags.optString("amenity").replaceFirstChar { it.uppercase() }
                                listOf(kind, emergency).filter { it.isNotBlank() }.joinToString(" • ")
                            }
                        }

                        add(
                            NearbyPlace(
                                id = "${el.optString("type")}_${el.optLong("id")}",
                                name = name,
                                type = type,
                                latitude = lat,
                                longitude = lon,
                                distanceMeters = distArray[0],
                                address = addressParts.joinToString(", "),
                                phone = tags.optString("phone").ifBlank { tags.optString("contact:phone") },
                                detail = detail
                            )
                        )
                    }
                }.sortedBy { it.distanceMeters }

                Result.success(places)
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Overpass query failed", e)
            Result.failure(e)
        }
    }

    private fun readStream(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}
