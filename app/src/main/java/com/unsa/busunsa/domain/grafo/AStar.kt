package com.unsa.busunsa.domain.grafo

import com.unsa.busunsa.domain.Geo
import java.util.PriorityQueue

object AStar {

    private data class Entrada(val nodo: Int, val f: Double)

    /**
     * Camino de menor tiempo de [origen] a [destino].
     * [vMax] en m/s debe ser al menos la velocidad del tramo más rápido; si es menor,
     * la heurística sobreestima y el camino puede no ser el óptimo.
     * Devuelve null si alguno no existe en el grafo o no hay camino.
     */
    fun caminoMinimo(g: Grafo, origen: Int, destino: Int, vMax: Double = g.velocidadMaximaMps()): ResultadoRuta? {
        require(vMax > 0) { "vMax debe ser positiva" }
        if (!g.contiene(origen) || !g.contiene(destino)) return null
        val meta = g.nodo(destino)

        fun h(id: Int): Double {
            val n = g.nodo(id) ?: return 0.0
            if (meta == null) return 0.0
            return Geo.distanciaM(n.lat, n.lon, meta.lat, meta.lon) / vMax
        }

        val segundos = HashMap<Int, Double>()     // g(n)
        val metros = HashMap<Int, Double>()
        val previo = HashMap<Int, Int>()
        val cerrado = HashSet<Int>()
        val cola = PriorityQueue<Entrada>(compareBy<Entrada> { it.f })

        segundos[origen] = 0.0; metros[origen] = 0.0
        cola.add(Entrada(origen, h(origen)))
        var explorados = 0

        while (cola.isNotEmpty()) {
            val u = cola.poll()!!.nodo
            if (!cerrado.add(u)) continue         // entrada vieja de la cola: se ignora
            explorados++
            if (u == destino) break               // heurística consistente: ya es óptimo

            for (a in g.vecinos(u)) {
                if (a.destino in cerrado) continue
                val nuevo = segundos.getValue(u) + a.segundos
                if (nuevo < (segundos[a.destino] ?: Double.POSITIVE_INFINITY)) {
                    segundos[a.destino] = nuevo
                    metros[a.destino] = metros.getValue(u) + a.metros
                    previo[a.destino] = u
                    cola.add(Entrada(a.destino, nuevo + h(a.destino)))
                }
            }
        }

        if (destino !in cerrado) return null
        return ResultadoRuta(reconstruirCamino(previo, origen, destino), metros.getValue(destino),
            segundos.getValue(destino), explorados)
    }
}
