package com.unsa.busunsa.data

import com.unsa.busunsa.ui.theme.Maroon
import com.unsa.busunsa.ui.theme.OrangeRoute

/** Datos de ejemplo. Reemplazar luego por una API / Firebase. */
object MockData {
    val routes = listOf(
        BusRoute(
            id = 1, name = "Cono Norte", color = Maroon, dashed = false,
            departures = "6:30, 7:00, 7:30, 8:00...", frequency = "cada 30 minutos", status = "En ruta",
            stops = listOf(
                RouteStop("Terminal Norte", "6:30"),
                RouteStop("Av. Aviación", "6:38"),
                RouteStop("Av. Ejército", "6:52"),
                RouteStop("Av. Venezuela", "7:05"),
                RouteStop("Área de Ingenierías", "7:09"),
                RouteStop("Terminal UNSA", "7:13")
            )
        ),
        BusRoute(
            id = 2, name = "Cono Sur", color = OrangeRoute, dashed = true,
            departures = "6:45, 7:15, 7:45, 8:15...", frequency = "cada 30 minutos", status = "En paradero",
            stops = listOf(
                RouteStop("Terminal Sur", "6:45"),
                RouteStop("Av. Dolores", "6:53"),
                RouteStop("Av. Jesús", "7:02"),
                RouteStop("Av. Venezuela", "7:10"),
                RouteStop("Área de Sociales", "7:16"),
                RouteStop("Terminal UNSA", "7:22")
            )
        )
    )

    val buses = listOf(
        BusUi("Bus 08", 1, 7, Occupancy.ALMOST, 2, 76),
        BusUi("Bus 12", 2, 12, Occupancy.SEATS, 2, 40)
    )

    val alerts = listOf(
        AlertItem(
            1, AlertType.BUS, "Tu bus está a 5 min de tu paradero",
            "La Ruta 1 llegará a Av. Venezuela aproximadamente a las 7:35.",
            "Ahora", "2 pulsos cortos"
        ),
        AlertItem(
            2, AlertType.BUS, "Ruta 2 con retraso de 10 min",
            "El tráfico está lento en la Av. Dolores.",
            "Hace 8 min", "1 pulso largo", isDelay = true
        ),
        AlertItem(
            3, AlertType.UNIVERSITY, "Servicio especial por feriado",
            "El sábado el servicio funcionará con horario reducido de 7:00 a 14:00.",
            "Ayer", "1 pulso corto"
        ),
        AlertItem(
            4, AlertType.UNIVERSITY, "Nuevo paradero en Área de Ingenierías",
            "Desde la próxima semana la Ruta 1 tendrá parada frente a Ingenierías.",
            "Hace 2 días", "1 pulso corto"
        )
    )

    fun route(id: Int) = routes.first { it.id == id }
    fun alert(id: Int) = alerts.first { it.id == id }
    fun busOfRoute(routeId: Int) = buses.first { it.routeId == routeId }
}
