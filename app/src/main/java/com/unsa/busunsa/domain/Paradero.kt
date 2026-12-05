package com.unsa.busunsa.domain

/** Nodo de la lista doblemente enlazada */
class Paradero(val id: Int, val nombre: String, val lat: Double, val lon: Double) {
    var siguiente: Paradero? = null
    var anterior: Paradero? = null

    fun distanciaHasta(otro: Paradero): Double = Geo.distanciaM(lat, lon, otro.lat, otro.lon)
    fun distanciaHasta(p: Posicion): Double = Geo.distanciaM(lat, lon, p.lat, p.lon)
}