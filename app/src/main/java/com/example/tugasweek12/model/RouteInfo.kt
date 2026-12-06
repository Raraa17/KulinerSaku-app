package com.example.tugasweek12.model

import org.osmdroid.util.GeoPoint

data class RouteInfo(
    val distanceMeters: Double,
    val durationSeconds: Double,
    val points: List<GeoPoint>,
    val stepsSummary: String
)
