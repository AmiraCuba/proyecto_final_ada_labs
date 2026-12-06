package com.unsa.busunsa.domain.grafo

import com.unsa.busunsa.domain.Geo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

class RendimientoTest {
    private val tamanios = listOf(100, 500, 1000, 5000)
    private val LIMITE_FW = 2000

    private var sink: Any? = null

    private fun grafoSintetico(n: Int, seed: Long = 42): Grafo {
        val rnd = Random(seed)
        val lado = ceil(sqrt(n.toDouble())).toInt()
        val g = Grafo()
        for (i in 0 until n) g.agregarNodo(i, -16.40 + (i / lado) * 0.001, -71.54 + (i % lado) * 0.001)

        fun calle(a: Int, b: Int) {
            val na = g.nodo(a)!!; val nb = g.nodo(b)!!
            // metros >= linea recta y velocidad <= 10 m/s: la heuristica de A* es admisible
            val m = Geo.distanciaM(na.lat, na.lon, nb.lat, nb.lon) * (1.0 + 0.3 * rnd.nextDouble())
            g.agregarArista(a, b, m, m / (4.0 + 6.0 * rnd.nextDouble()))
            g.agregarArista(b, a, m, m / (4.0 + 6.0 * rnd.nextDouble()))
        }
        for (i in 0 until n) {
            if (i % lado < lado - 1 && i + 1 < n) calle(i, i + 1)
            if (i + lado < n) calle(i, i + lado)
        }
        return g
    }

    private fun matrizDe(g: Grafo, n: Int): Array<DoubleArray> {
        val m = Array(n) { DoubleArray(n) { INF } }
        for (u in 0 until n) for (e in g.vecinos(u)) if (e.segundos < m[u][e.destino]) m[u][e.destino] = e.segundos
        return m
    }

    private fun usadoMB(): Double {
        val r = Runtime.getRuntime()
        return (r.totalMemory() - r.freeMemory()) / 1_048_576.0
    }

    private class Medida(val ms: Double, val mb: Double)

    private fun medir(rep: Int, calentar: Boolean, accion: () -> Any?): Medida {
        if (calentar) sink = accion()
        val tiempos = DoubleArray(rep)
        var mb = 0.0
        for (r in 0 until rep) {
            System.gc(); Thread.sleep(30)
            val antes = usadoMB()
            val t0 = System.nanoTime()
            sink = accion()
            tiempos[r] = (System.nanoTime() - t0) / 1e6
            if (r == 0) mb = max(0.0, usadoMB() - antes)
        }
        tiempos.sort()
        return Medida(tiempos[rep / 2], mb)
    }

    @Test fun medir_rendimiento() {
        val filas = mutableListOf("algoritmo,nodos,aristas,tiempo_ms,memoria_mb,nodos_explorados,nota")
        for (n in tamanios) {
            val g = grafoSintetico(n)
            val aristas = g.cantidadAristas
            val destino = n - 1

            val rd = Dijkstra.caminoMinimo(g, 0, destino, Peso.TIEMPO)!!
            val ra = AStar.caminoMinimo(g, 0, destino)!!
            assertEquals("A* debe dar el mismo tiempo optimo que Dijkstra", rd.segundos, ra.segundos, 1e-6)

            val mD = medir(7, true) { Dijkstra.caminoMinimo(g, 0, destino, Peso.TIEMPO) }
            filas.add("Dijkstra,%d,%d,%.3f,%.2f,%d,".format(Locale_US, n, aristas, mD.ms, mD.mb, rd.nodosExplorados))

            val mA = medir(7, true) { AStar.caminoMinimo(g, 0, destino) }
            filas.add("A*,%d,%d,%.3f,%.2f,%d,".format(Locale_US, n, aristas, mA.ms, mA.mb, ra.nodosExplorados))

            if (n <= LIMITE_FW) {
                val m = matrizDe(g, n)
                val reps = if (n <= 500) 3 else 1
                val mF = medir(reps, reps > 1) { FloydWarshall.resolver(m) }
                val fw = FloydWarshall.resolver(m)
                assertEquals("Floyd-Warshall debe coincidir con Dijkstra", rd.segundos, fw.dist[0][destino], 1e-6)
                filas.add("FloydWarshall,%d,%d,%.3f,%.2f,0,todos los pares".format(Locale_US, n, aristas, mF.ms, mF.mb))
            } else {
                val teoricoMB = n.toDouble() * n * (8 + 4) / 1_048_576.0   // dist (Double) + sig (Int)
                filas.add("FloydWarshall,%d,%d,,%.2f,0,omitido (O(n^3)); memoria teorica".format(Locale_US, n, aristas, teoricoMB))
            }
        }
        val csv = File("build/reports/rendimiento.csv")
        csv.parentFile.mkdirs()
        csv.writeText(filas.joinToString("\n") + "\n")
        println(filas.joinToString("\n"))
    }

    private companion object { val Locale_US: java.util.Locale = java.util.Locale.US }
}