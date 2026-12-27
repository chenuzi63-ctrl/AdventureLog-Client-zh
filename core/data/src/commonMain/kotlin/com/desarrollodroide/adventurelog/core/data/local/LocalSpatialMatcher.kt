package com.desarrollodroide.adventurelog.core.data.local

import kotlin.math.abs

data class ProvinceMatch(val adcode: String, val name: String)

data class Wgs84Point(val lng: Double, val lat: Double)

/** A single Polygon, including one component of a MultiPolygon. */
class ProvincePolygon(
    val province: ProvinceMatch,
    val outer: List<Wgs84Point>,
    val holes: List<List<Wgs84Point>>,
) {
    private val west = outer.minOf { it.lng }
    private val east = outer.maxOf { it.lng }
    private val south = outer.minOf { it.lat }
    private val north = outer.maxOf { it.lat }

    internal fun covers(lat: Double, lng: Double): Boolean {
        if (lng < west || lng > east || lat < south || lat > north) return false
        return when (outer.locate(lat, lng)) {
            Position.OUTSIDE -> false
            Position.BOUNDARY -> true
            Position.INSIDE -> holes.none { it.locate(lat, lng) == Position.INSIDE }
        }
    }
}

private enum class Position { OUTSIDE, BOUNDARY, INSIDE }

// Coordinate tolerance in degrees for round-off on a segment.
private const val EPSILON = 1e-10

private fun List<Wgs84Point>.locate(lat: Double, lng: Double): Position {
    var inside = false
    var a = last()
    for (b in this) {
        val dx = b.lng - a.lng
        val dy = b.lat - a.lat
        val cross = dx * (lat - a.lat) - dy * (lng - a.lng)
        if (abs(cross) <= EPSILON * (abs(dx) + abs(dy)) &&
            lng >= minOf(a.lng, b.lng) && lng <= maxOf(a.lng, b.lng) &&
            lat >= minOf(a.lat, b.lat) && lat <= maxOf(a.lat, b.lat)
        ) return Position.BOUNDARY

        // Half-open latitude intervals count a shared vertex once. cross / dy is
        // the distance to the intersection along the eastward ray.
        if ((a.lat > lat) != (b.lat > lat) && (cross > 0) == (dy > 0)) inside = !inside
        a = b
    }
    return if (inside) Position.INSIDE else Position.OUTSIDE
}

/** Both outer and hole edges are covered. Shared borders use GeoJSON order. */
class LocalSpatialMatcher(loadPolygons: () -> List<ProvincePolygon>) {
    private val polygons by lazy(loadPolygons)

    fun matchProvince(lat: Double, lng: Double): ProvinceMatch? {
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return polygons.firstOrNull { it.covers(lat, lng) }?.province
    }
}
