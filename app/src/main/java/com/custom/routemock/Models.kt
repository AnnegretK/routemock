package com.custom.routemock

data class LatLngPoint(
    val lat: Double,
    val lon: Double
)

data class SavedRoute(
    val name: String,
    val points: List<LatLngPoint>,
    val isLoop: Boolean = true
)

data class FavoritePlace(
    val name: String,
    val lat: Double,
    val lon: Double
)

