package com.unsa.busunsa.domain.grafo

import java.util.PriorityQueue

object Dijkstra {

    private data class Entrada(val nodo: Int, val costo: Double)

    fun caminoMinimo(g: Grafo, origen: Int, destino: Int, peso: Peso = Peso.DISTANCIA): ResultadoRuta? {
        if (!g.contiene(origen) || !g.contiene(destino)) return null

        val costo = HashMap<Int, Double>()
        val metros = HashMap<Int, Double>()
        val segundos = HashMap<Int, Double>()
        val previo = HashMap<Int, Int>()
        val visitado = HashSet<Int>()
        val cola = PriorityQueue<Entrada>(compareBy<Entrada> { it.costo })

        costo[origen] = 0.0; metros[origen] = 0.0; segundos[origen] = 0.0
        cola.add(Entrada(origen, 0.0))
        var explorados = 0

        while (cola.isNotEmpty()) {
            val (u, c) = cola.poll()!!
            if (!visitado.add(u)) continue        // entrada vieja de la cola: se ignora
            explorados++
            if (u == destino) break               // el destino ya tiene su costo definitivo

            for (a in g.vecinos(u)) {
                if (a.destino in visitado) continue
                val nuevo = c + if (peso == Peso.DISTANCIA) a.metros else a.segundos
                if (nuevo < (costo[a.destino] ?: Double.POSITIVE_INFINITY)) {
                    costo[a.destino] = nuevo
                    metros[a.destino] = metros.getValue(u) + a.metros
                    segundos[a.destino] = segundos.getValue(u) + a.segundos
                    previo[a.destino] = u
                    cola.add(Entrada(a.destino, nuevo))
                }
            }
        }

        if (destino !in visitado) return null
        return ResultadoRuta(reconstruirCamino(previo, origen, destino), metros.getValue(destino),
            segundos.getValue(destino), explorados)
    }

    fun desdeOrigen(g: Grafo, origen: Int, peso: Peso = Peso.DISTANCIA): Map<Int, Double> {
        val costo = HashMap<Int, Double>()
        val visitado = HashSet<Int>()
        val cola = PriorityQueue<Entrada>(compareBy<Entrada> { it.costo })
        if (!g.contiene(origen)) return costo
        costo[origen] = 0.0
        cola.add(Entrada(origen, 0.0))
        while (cola.isNotEmpty()) {
            val (u, c) = cola.poll()!!
            if (!visitado.add(u)) continue
            for (a in g.vecinos(u)) {
                val nuevo = c + if (peso == Peso.DISTANCIA) a.metros else a.segundos
                if (nuevo < (costo[a.destino] ?: Double.POSITIVE_INFINITY)) {
                    costo[a.destino] = nuevo
                    cola.add(Entrada(a.destino, nuevo))
                }
            }
        }
        return costo
    }
}

data class TramoOptimizado(
    val desde: String,
    val hasta: String,
    val actualM: Double,           // recorrido que hace hoy el bus
    val optimo: ResultadoRuta?     // null si Dijkstra no encontró camino
) {
    val ahorroM: Double get() = optimo?.let { actualM - it.metros } ?: 0.0
}

data class RutaOptimizada(val recorrido: RecorridoGrafo, val tramos: List<TramoOptimizado>) {
    val actualM: Double get() = tramos.sumOf { it.actualM }
    val optimoM: Double get() = tramos.sumOf { it.optimo?.metros ?: it.actualM }
    val optimoSegundos: Double get() = tramos.sumOf { it.optimo?.segundos ?: 0.0 }
    val ahorroM: Double get() = actualM - optimoM
    val ahorroPorcentaje: Double get() = if (actualM > 0) 100 * ahorroM / actualM else 0.0
    val nodosExplorados: Int get() = tramos.sumOf { it.optimo?.nodosExplorados ?: 0 }
    val tramosSinCamino: Int get() = tramos.count { it.optimo == null }
    /** Nodos de toda la ruta optimizada, para dibujarla en el mapa. */
    val camino: List<Int>
        get() {
            val out = ArrayList<Int>()
            for (t in tramos) {
                val c = t.optimo?.camino ?: continue
                if (out.isNotEmpty() && out.last() == c.first()) out.addAll(c.drop(1)) else out.addAll(c)
            }
            return out
        }
}

/**
 * Ruta optimizada de un recorrido. Dijkstra se aplica entre cada par de
 * paraderos consecutivos y se suman los tramos
 */
fun rutaOptimizada(g: Grafo, r: RecorridoGrafo, peso: Peso = Peso.DISTANCIA): RutaOptimizada {
    val tramos = r.paraderos.zipWithNext().mapIndexed { i, (a, b) ->
        TramoOptimizado(a.nombre, b.nombre, r.actualM.getOrElse(i) { 0.0 },
            Dijkstra.caminoMinimo(g, a.nodo, b.nodo, peso))
    }
    return RutaOptimizada(r, tramos)
}
