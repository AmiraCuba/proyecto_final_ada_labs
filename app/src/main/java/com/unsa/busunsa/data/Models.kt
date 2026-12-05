package com.unsa.busunsa.data

import androidx.compose.ui.graphics.Color

enum class Occupancy(val label: String) {
    SEATS("Hay asientos"),
    ALMOST("Casi lleno"),
    FULL("Lleno")
}

data class RouteStop(val name: String, val time: String)

data class BusRoute(
    val id: Int,
    val name: String,
    val color: Color,
    val dashed: Boolean,
    val departures: String,
    val frequency: String,
    val status: String,
    val stops: List<RouteStop>
)

data class BusUi(
    val code: String,
    val routeId: Int,
    val minutes: Int,
    val occupancy: Occupancy,
    val stopsAway: Int,
    val occupancyPct: Int
)

enum class AlertType { BUS, UNIVERSITY }

data class AlertItem(
    val id: Int,
    val type: AlertType,
    val title: String,
    val body: String,
    val time: String,
    val vibration: String,
    val isDelay: Boolean = false
)
