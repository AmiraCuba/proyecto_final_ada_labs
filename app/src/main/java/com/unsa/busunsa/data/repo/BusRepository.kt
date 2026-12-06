package com.unsa.busunsa.data.repo

import kotlinx.coroutines.flow.Flow

/**
 * Lectura de un bus tal como llega por el contrato JSON (docs/CONTRATO_JSON.md).
 * Son datos "crudos": el ETA, el tramo actual y el aforo los calcula la capa de dominio
 * (clases Paradero / Ruta / Bus), no el repositorio.
 */
data class BusPosicion(
    val busId: String,
    val rutaId: Int,
    val lat: Double,
    val lng: Double,
    val accuracy: Double,      // metros
    val velocidad: Double,     // km/h
    val sentido: Sentido,
    val ingresos: Int,
    val capacidad: Int,
    val enServicio: Boolean,
    val timestamp: Long        // ms epoch
)

/**
 * HACIA_UNSA: salida de la mañana, de la terminal hacia la UNSA.
 * DESDE_UNSA: el resto del día, de la UNSA hacia la terminal.
 * Cada sentido es otro recorrido (otro GeoJSON, otra lista): en ambos se avanza con `siguiente`.
 */
enum class Sentido { HACIA_UNSA, DESDE_UNSA;
    companion object {
        fun desde(valor: String?): Sentido = if (valor == "desde_unsa") DESDE_UNSA else HACIA_UNSA
    }
}

/**
 * Único punto por donde las pantallas obtienen la posición de los buses.
 * Implementaciones:
 *  - [FirebaseBusRepository]: datos del simulador en Python vía Firebase.
 *  - [MockBusRepository]: simulación local sin internet (plan B para la feria).
 */
interface BusRepository {
    /** Emite la lista completa de buses en servicio cada vez que cambia alguno. */
    fun observarBuses(): Flow<List<BusPosicion>>
}
