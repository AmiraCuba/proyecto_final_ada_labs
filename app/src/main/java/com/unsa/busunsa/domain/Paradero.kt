package com.unsa.busunsa.domain

/** Nodo de la lista doblemente enlazada. [nodo] es el nodo del grafo donde está anclado (si se conoce). */
class Paradero(val id: Int, val nombre: String, val lat: Double, val lon: Double, val nodo: Int? = null) {
    var siguiente: Paradero? = null
    var anterior: Paradero? = null

    fun distanciaHasta(otro: Paradero): Double = Geo.distanciaM(lat, lon, otro.lat, otro.lon)
    fun distanciaHasta(p: Posicion): Double = Geo.distanciaM(lat, lon, p.lat, p.lon)
}
