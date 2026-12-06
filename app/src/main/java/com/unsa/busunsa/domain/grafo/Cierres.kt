package com.unsa.busunsa.domain.grafo

fun matrizEntre(g: Grafo, paraderos: List<Int>): Array<DoubleArray> {
    val m = Array(paraderos.size) { DoubleArray(paraderos.size) { INF } }
    for (i in paraderos.indices) {
        val d = Dijkstra.desdeOrigen(g, paraderos[i], Peso.TIEMPO)
        for (j in paraderos.indices) m[i][j] = d[paraderos[j]] ?: INF
    }
    return m
}

/** Par de paraderos cuyo tiempo cambio por el cierre. INF = sin ruta. */
data class Cambio(val desde: Int, val hasta: Int, val antesSeg: Double, val despuesSeg: Double) {
    val sinRuta: Boolean get() = despuesSeg == INF
    val antesMin: Double? get() = if (antesSeg == INF) null else antesSeg / 60.0
    val despuesMin: Double? get() = if (despuesSeg == INF) null else despuesSeg / 60.0
    val incrementoSeg: Double get() = despuesSeg - antesSeg
}

class ResultadoCierre(
    val paraderos: List<Int>,
    val cerrada: Pair<Int, Int>,
    val antes: ResultadoFW,
    val despues: ResultadoFW,
    val cambios: List<Cambio>
)

private fun distinto(a: Double, b: Double): Boolean =
    if (a == INF || b == INF) a != b else Math.abs(a - b) > 1e-6

fun simularCierre(g: Grafo, paraderos: List<Int>, a: Int, b: Int): ResultadoCierre {
    val antes = FloydWarshall.resolver(matrizEntre(g, paraderos))

    val cerrado = g.copia()
    cerrado.quitarArista(a, b)
    cerrado.quitarArista(b, a)
    val despues = FloydWarshall.resolver(matrizEntre(cerrado, paraderos))

    val cambios = mutableListOf<Cambio>()
    for (i in paraderos.indices) {
        for (j in paraderos.indices) {
            if (i != j && distinto(antes.dist[i][j], despues.dist[i][j])) {
                cambios.add(Cambio(paraderos[i], paraderos[j], antes.dist[i][j], despues.dist[i][j]))
            }
        }
    }
    return ResultadoCierre(paraderos, a to b, antes, despues, cambios)
}

fun aristaACerrar(g: Grafo, origen: Int, destino: Int): Pair<Int, Int>? {
    val c = Dijkstra.caminoMinimo(g, origen, destino, Peso.TIEMPO)?.camino ?: return null
    if (c.size < 2) return null
    val k = (c.size - 1) / 2
    return c[k] to c[k + 1]
}

class EscenarioCierre(val grafo: Grafo, val paraderos: List<ParaderoGrafo>) {
    val nodos: List<Int> get() = paraderos.map { it.nodo }
    val tramos: List<Pair<ParaderoGrafo, ParaderoGrafo>> get() = paraderos.zipWithNext()

    fun nombreDeNodo(id: Int): String = paraderos.firstOrNull { it.nodo == id }?.nombre ?: "Nodo $id"

    fun indiceTramoHacia(nombre: String): Int =
        tramos.indexOfFirst { it.second.nombre == nombre }.coerceAtLeast(0)
    fun simular(i: Int): ResultadoCierre? {
        val (p, q) = tramos[i]
        val calle = aristaACerrar(grafo, p.nodo, q.nodo) ?: return null
        return simularCierre(grafo, nodos, calle.first, calle.second)
    }
}