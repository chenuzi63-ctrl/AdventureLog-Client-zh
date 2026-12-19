/*
 * Pure-Kotlin WGS-84 <-> GCJ-02 coordinate transformation utility.
 *
 * Adapted from wandergis/coordTransform_py (https://github.com/wandergis/coordTransform_py)
 * Copyright (c) 2015 wandergis — Licensed under the MIT License.
 */

package com.desarrollodroide.adventurelog.core.common.coord

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin WGS-84 <-> GCJ-02 coordinate converter for Amap / China basemap boundary rendering.
 *
 * Storage and API transport across AdventureLog remain strictly WGS-84; convert to GCJ-02 only at
 * the Amap raster/overlay boundary and convert back to WGS-84 when capturing map taps on Amap.
 * Coordinates outside China's bounding box pass through untouched.
 */
object ChinaCoordTransform {

    private const val PI = 3.1415926535897932384626
    private const val A = 6378245.0
    private const val EE = 0.00669342162296594323

    /**
     * Returns `true` if `([lng], [lat])` lies outside China's rough bounding box (or is non-finite),
     * in which case no GCJ-02 offset should be applied.
     */
    fun outOfChina(lng: Double, lat: Double): Boolean =
        !(lng > 73.66 && lng < 135.05 && lat > 3.86 && lat < 53.55)

    /**
     * Converts WGS-84 `([lng], [lat])` to GCJ-02 `(gcjLng, gcjLat)`.
     * Coordinates outside China are returned unchanged.
     */
    fun wgs84ToGcj02(lng: Double, lat: Double): Pair<Double, Double> {
        if (outOfChina(lng, lat)) return lng to lat
        val (dLng, dLat) = delta(lng, lat)
        return (lng + dLng) to (lat + dLat)
    }

    /**
     * Converts GCJ-02 `([lng], [lat])` back to WGS-84 `(wgsLng, wgsLat)`.
     * Coordinates outside China are returned unchanged.
     */
    fun gcj02ToWgs84(lng: Double, lat: Double): Pair<Double, Double> {
        if (outOfChina(lng, lat)) return lng to lat
        val (dLng, dLat) = delta(lng, lat)
        val mgLng = lng + dLng
        val mgLat = lat + dLat
        return (lng * 2.0 - mgLng) to (lat * 2.0 - mgLat)
    }

    private fun delta(lng: Double, lat: Double): Pair<Double, Double> {
        var dLat = transformLat(lng - 105.0, lat - 35.0)
        var dLng = transformLng(lng - 105.0, lat - 35.0)
        val radLat = lat / 180.0 * PI
        var magic = sin(radLat)
        magic = 1.0 - EE * magic * magic
        val sqrtMagic = sqrt(magic)
        dLat = (dLat * 180.0) / ((A * (1.0 - EE)) / (magic * sqrtMagic) * PI)
        dLng = (dLng * 180.0) / (A / sqrtMagic * cos(radLat) * PI)
        return dLng to dLat
    }

    private fun transformLat(lng: Double, lat: Double): Double {
        var ret = -100.0 + 2.0 * lng + 3.0 * lat + 0.2 * lat * lat +
            0.1 * lng * lat + 0.2 * sqrt(abs(lng))
        ret += (20.0 * sin(6.0 * lng * PI) + 20.0 * sin(2.0 * lng * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(lat * PI) + 40.0 * sin(lat / 3.0 * PI)) * 2.0 / 3.0
        ret += (160.0 * sin(lat / 12.0 * PI) + 320.0 * sin(lat * PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLng(lng: Double, lat: Double): Double {
        var ret = 300.0 + lng + 2.0 * lat + 0.1 * lng * lng +
            0.1 * lng * lat + 0.1 * sqrt(abs(lng))
        ret += (20.0 * sin(6.0 * lng * PI) + 20.0 * sin(2.0 * lng * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(lng * PI) + 40.0 * sin(lng / 3.0 * PI)) * 2.0 / 3.0
        ret += (150.0 * sin(lng / 12.0 * PI) + 300.0 * sin(lng / 30.0 * PI)) * 2.0 / 3.0
        return ret
    }
}
