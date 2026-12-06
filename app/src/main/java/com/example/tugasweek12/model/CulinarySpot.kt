package com.example.tugasweek12.model

data class CulinaryMenuItem(
    val name: String,
    val price: String
)

data class CulinarySpot(
    val name: String,
    val category: String,
    val priceRange: String,
    val description: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val menuList: List<CulinaryMenuItem> = emptyList(),
    val isRealtimeOsm: Boolean = false,
    var distanceMeters: Float = -1f
)
