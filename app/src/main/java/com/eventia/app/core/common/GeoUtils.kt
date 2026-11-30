package com.eventia.app.core.common

import android.location.Location

object GeoUtils {
    /** Coordenadas válidas: no nulas, dentro de rango y distintas de (0,0) (valor típico de "sin dato"). */
    fun isValid(lat: Double?, lng: Double?): Boolean {
        if (lat == null || lng == null) return false
        if (lat.isNaN() || lng.isNaN()) return false
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return false
        return !(lat == 0.0 && lng == 0.0)
    }

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, out)
        return out[0]
    }

    fun formatDistance(meters: Float): String =
        if (meters < 1000) "a ${meters.toInt()} m" else "a %.1f km".format(meters / 1000f).replace('.', ',')
}
