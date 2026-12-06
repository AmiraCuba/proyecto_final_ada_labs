package com.unsa.busunsa.domain.grafo

import com.unsa.busunsa.domain.Geo

/** Tramo de calle dirigido: de un nodo hacia [destino]. */
data class Arista(val destino: Int, val metros: Double, val segundos: Double)

/** Punto del grafo (cruce de calles o paradero). */
data class Nodo(val id: Int, val lat: Double, val lon: Double)

/**
 * Resultado común de Dijkstra, A* y Floyd-Warshall, para poder compararlos.
 * Los algoritmos devuelven null cuando no hay camino entre origen y destino.
 */
data class ResultadoRuta(
    val camino: List<Int>,      // ids de nodos, de origen a destino
    val metros: Double,
    val segundos: Double,
    val nodosExplorados: Int    // nodos sacados de la cola (Floyd-Warshall: 0)
)

/** Criterio que se minimiza. */
enum class Peso { DISTANCIA, TIEMPO }

/**
 * Grafo dirigido y ponderado guardado como lista de adyacencia.
 *
 * Se eligió lista de adyacencia y no matriz porque la red de calles es dispersa:
 * cada cruce tiene 2 a 4 calles, así que la matriz desperdiciaría memoria (V²)
 * y recorrer los vecinos de un nodo costaría O(V) en vez de O(grado).
 */
class Grafo {
    private val nodos = HashMap<Int, Nodo>()
    private val adyacencia = HashMap<Int, MutableList<Arista>>()

    val cantidadNodos: Int get() = nodos.size
    val cantidadAristas: Int get() = adyacencia.values.sumOf { it.size }

    fun agregarNodo(id: Int, lat: Double, lon: Double) {
        nodos[id] = Nodo(id, lat, lon)
        adyacencia.getOrPut(id) { mutableListOf() }
    }

    /** Agrega el tramo a → b. Si la calle es de doble sentido, llamar también con b → a. */
    fun agregarArista(a: Int, b: Int, metros: Double, segundos: Double) {
        require(metros >= 0 && segundos >= 0) { "Los pesos no pueden ser negativos" }
        adyacencia.getOrPut(a) { mutableListOf() }.add(Arista(b, metros, segundos))
        adyacencia.getOrPut(b) { mutableListOf() }
    }

    /** Quita el tramo a → b (por ejemplo, para simular el cierre de una calle). */
    fun quitarArista(a: Int, b: Int): Boolean =
        adyacencia[a]?.removeAll { it.destino == b } ?: false

    fun vecinos(id: Int): List<Arista> = adyacencia[id] ?: emptyList()

    fun nodo(id: Int): Nodo? = nodos[id]

    fun contiene(id: Int): Boolean = id in adyacencia

    fun ids(): Set<Int> = adyacencia.keys

    /** Nodo más cercano a una coordenada (búsqueda lineal, O(V)). */
    fun nodoMasCercano(lat: Double, lon: Double): Int? =
        nodos.values.minByOrNull { Geo.distanciaM(lat, lon, it.lat, it.lon) }?.id

    /** Copia independiente, para cerrar calles sin tocar el grafo original. */
    fun copia(): Grafo {
        val g = Grafo()
        nodos.values.forEach { g.agregarNodo(it.id, it.lat, it.lon) }
        adyacencia.forEach { (a, lista) -> lista.forEach { g.agregarArista(a, it.destino, it.metros, it.segundos) } }
        return g
    }
}

/** Paradero de un recorrido, ya anclado a un nodo del grafo. */
data class ParaderoGrafo(val nombre: String, val lat: Double, val lon: Double, val nodo: Int)

/** Uno de los 4 recorridos: Cono Norte o Cono Sur, ida (hacia_unsa) o vuelta (desde_unsa). */
data class RecorridoGrafo(
    val rutaId: Int,
    val nombre: String,
    val sentido: String,
    val salidas: List<String>,
    val paraderos: List<ParaderoGrafo>,
    val actualM: List<Double>     // metros del recorrido actual entre paraderos consecutivos
) {
    val esIda: Boolean get() = sentido == "hacia_unsa"
}

/** Todo lo que trae grafo.json. */
data class DatosRutas(val modo: String, val grafo: Grafo, val recorridos: List<RecorridoGrafo>) {
    fun recorrido(rutaId: Int, ida: Boolean): RecorridoGrafo? =
        recorridos.firstOrNull { it.rutaId == rutaId && it.esIda == ida }
}
