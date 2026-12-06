package com.unsa.busunsa.domain.grafo

const val INF = Double.POSITIVE_INFINITY

class ResultadoFW(val dist: Array<DoubleArray>, val sig: Array<IntArray>) {

    /** Reconstruye el camino i -> j como indices de la matriz. Lista vacia si no hay camino. */
    fun camino(i: Int, j: Int): List<Int> {
        if (sig[i][j] == -1) return emptyList()
        val ruta = mutableListOf(i)
        var u = i
        while (u != j) {
            u = sig[u][j]
            ruta.add(u)
        }
        return ruta
    }
}

object FloydWarshall {
    fun resolver(matriz: Array<DoubleArray>): ResultadoFW {
        val n = matriz.size
        val d = Array(n) { matriz[it].copyOf() }
        for (i in 0 until n) d[i][i] = 0.0
        val s = Array(n) { i -> IntArray(n) { j -> if (i == j) i else if (d[i][j] < INF) j else -1 } }

        for (k in 0 until n) {
            for (i in 0 until n) {
                val dik = d[i][k]
                if (dik == INF) continue
                for (j in 0 until n) {
                    val nuevo = dik + d[k][j]
                    if (nuevo < d[i][j]) {
                        d[i][j] = nuevo
                        s[i][j] = s[i][k]
                    }
                }
            }
        }
        return ResultadoFW(d, s)
    }
}