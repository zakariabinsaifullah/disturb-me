package com.devzakaria.disturbme.core.model

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class PlaceKind { DISTRICT, UPAZILA, WORLD }

/** A place to calculate prayer times for, when the user doesn't share location. */
data class City(
    val id: String,
    val english: String,
    val bangla: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val kind: PlaceKind = PlaceKind.WORLD,
    /** For an upazila, its district. */
    val parentEnglish: String? = null,
    val parentBangla: String? = null,
) {
    fun name(bangla: Boolean) = if (bangla) this.bangla else english

    fun parent(bangla: Boolean) = if (bangla) parentBangla else parentEnglish

    fun toLocation(useBangla: Boolean) = PrayerLocation(latitude, longitude, name(useBangla), countryCode)
}

/** Search and nearest-place lookup over the offline place list (all BD districts and upazilas + world cities). */
class CityIndex(val all: List<City>) {
    /**
     * Matches in either language. Names that start with the query come first, then names that contain it;
     * within each group districts and world cities come before upazilas.
     */
    fun search(query: String, limit: Int = DEFAULT_LIMIT): List<City> {
        val q = query.trim()
        if (q.isEmpty()) return all.filter { it.kind != PlaceKind.UPAZILA }.take(limit)
        fun starts(c: City) = c.english.startsWith(q, ignoreCase = true) || c.bangla.startsWith(q)
        fun contains(c: City) = c.english.contains(q, ignoreCase = true) || c.bangla.contains(q)
        return all.asSequence()
            .filter(::contains)
            .sortedWith(compareBy<City>({ !starts(it) }, { it.kind == PlaceKind.UPAZILA }, { it.english }))
            .take(limit)
            .toList()
    }

    /** The nearest place and its distance in km. */
    fun nearest(latitude: Double, longitude: Double): Pair<City, Double> =
        all.map { it to Cities.distanceKm(latitude, longitude, it.latitude, it.longitude) }.minBy { it.second }

    fun byId(id: String): City? = all.firstOrNull { it.id == id }

    private companion object {
        const val DEFAULT_LIMIT = 60
    }
}

object Cities {
    private const val EARTH_RADIUS_KM = 6_371.0

    /** Great-circle distance (haversine). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }
}
