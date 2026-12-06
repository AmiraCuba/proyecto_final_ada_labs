package com.unsa.busunsa.domain

/** Lista doblemente enlazada de paraderos  */
class Ruta(val id: Int, val nombre: String) {
    var cabeza: Paradero? = null
        private set
    var cola: Paradero? = null
        private set
    var tamanio: Int = 0
        private set

    fun agregar(p: Paradero) {
        val ultimo = cola
        if (ultimo == null) {
            cabeza = p
        } else {
            ultimo.siguiente = p
            p.anterior = ultimo
        }
        cola = p
        tamanio++
    }

    fun buscar(nombre: String): Paradero? {
        var actual = cabeza
        while (actual != null) {
            if (actual.nombre == nombre) return actual
            actual = actual.siguiente
        }
        return null
    }

    fun primero(sentido: Sentido): Paradero? =
        if (sentido == Sentido.IDA) cabeza else cola

    fun avanzar(p: Paradero, sentido: Sentido): Paradero? =
        if (sentido == Sentido.IDA) p.siguiente else p.anterior

    fun recorrerIda(): List<Paradero> = recorrer(Sentido.IDA)
    fun recorrerVuelta(): List<Paradero> = recorrer(Sentido.VUELTA)

    private fun recorrer(sentido: Sentido): List<Paradero> {
        val lista = mutableListOf<Paradero>()
        var actual = primero(sentido)
        while (actual != null) {
            lista.add(actual)
            actual = avanzar(actual, sentido)
        }
        return lista
    }

    /** Suma los tramos de desde a hasta. Devuelve null si hasta no está adelante en ese sentido */
    fun distanciaEntre(desde: Paradero, hasta: Paradero, sentido: Sentido): Double? {
        var total = 0.0
        var actual = desde
        while (actual !== hasta) {
            val sig = avanzar(actual, sentido) ?: return null
            total += actual.distanciaHasta(sig)
            actual = sig
        }
        return total
    }

    /** Paraderos de desde a hasta, ambos incluidos. Null si hasta no está adelante en ese sentido */
    fun tramo(desde: Paradero, hasta: Paradero, sentido: Sentido): List<Paradero>? {
        val lista = mutableListOf(desde)
        var actual = desde
        while (actual !== hasta) {
            actual = avanzar(actual, sentido) ?: return null
            lista.add(actual)
        }
        return lista
    }

    /** Cuántos pasos hay de desde a hasta, Null si no se llega en ese sentido */
    fun paraderosEntre(desde: Paradero, hasta: Paradero, sentido: Sentido): Int? {
        var pasos = 0
        var actual = desde
        while (actual !== hasta) {
            actual = avanzar(actual, sentido) ?: return null
            pasos++
        }
        return pasos
    }
}