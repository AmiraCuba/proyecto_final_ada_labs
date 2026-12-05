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

enum class Sentido { IDA, VUELTA;
    companion object {
        fun desde(valor: String?): Sentido = if (valor == "vuelta") VUELTA else IDA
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
