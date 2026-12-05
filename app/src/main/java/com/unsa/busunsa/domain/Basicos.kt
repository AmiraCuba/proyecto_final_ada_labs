package com.unsa.busunsa.domain

class Basicos {
    package com.unsa.busunsa.domain

    import com.unsa.busunsa.data.Occupancy
    import kotlin.math.asin
    import kotlin.math.cos
    import kotlin.math.pow
    import kotlin.math.sin
    import kotlin.math.sqrt

    enum class Sentido { IDA, VUELTA }

    data class Posicion(
        val lat: Double,
        val lon: Double,
        val timestampMs: Long,
        val precisionM: Float
    )

    data class EtaResultado(
        val minutos: Int?,           // null = sin datos o el bus ya paso
        val paraderosFaltantes: Int,
        val distanciaRestanteM: Double,
        val yaPaso: Boolean = false
    )

    /** Distancia entre dos coordenadas (fórmula de Haversine), en metros */
    object Geo {
        private const val RADIO_TIERRA_M = 6_371_000.0

        fun distanciaM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return 2 * RADIO_TIERRA_M * asin(sqrt(a))
        }
    }

    /** Descarta lecturas con precisión peor a 50 m */
    object FiltroUbicacion {
        const val PRECISION_MAXIMA_M = 50f
        fun esValida(p: Posicion): Boolean = p.precisionM <= PRECISION_MAXIMA_M
    }

    /** Aforo a partir de los ingresos */
    object Aforo {
        fun porcentaje(ingresos: Int, capacidad: Int): Int {
            if (capacidad <= 0) return 0
            return (ingresos * 100 / capacidad).coerceIn(0, 100)
        }

        fun nivel(porcentaje: Int): Occupancy = when {
            porcentaje < 50 -> Occupancy.SEATS
            porcentaje < 90 -> Occupancy.ALMOST
            else -> Occupancy.FULL
        }
    }
}