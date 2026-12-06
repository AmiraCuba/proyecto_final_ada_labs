package com.unsa.busunsa.domain.grafo

import com.unsa.busunsa.data.CargadorGrafo
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class DijkstraTest {

    /**
     * Grafo de prueba (metros):
     *
     *   0 --4--> 1 --1--> 3 --3--> 4
     *   |        ^        ^
     *   1        2        5
     *   v        |        |
     *   2 -------+--------+
     *
     * 0→2 (1), 2→1 (2), 0→1 (4), 1→3 (1), 2→3 (5), 3→4 (3).
     * Camino más corto 0→4: 0-2-1-3-4 = 1 + 2 + 1 + 3 = 7.
     * El nodo 5 está aislado.
     */
    private fun grafoPequeno(): Grafo {
        val g = Grafo()
        for (i in 0..5) g.agregarNodo(i, 0.0, i * 0.001)
        g.agregarArista(0, 2, 1.0, 1.0)
        g.agregarArista(2, 1, 2.0, 2.0)
        g.agregarArista(0, 1, 4.0, 4.0)
        g.agregarArista(1, 3, 1.0, 1.0)
        g.agregarArista(2, 3, 5.0, 5.0)
        g.agregarArista(3, 4, 3.0, 3.0)
        return g
    }

    @Test fun camino_mas_corto_conocido() {
        val r = Dijkstra.caminoMinimo(grafoPequeno(), 0, 4)!!
        assertEquals(listOf(0, 2, 1, 3, 4), r.camino)
        assertEquals(7.0, r.metros, 1e-9)
        assertTrue(r.nodosExplorados in 1..5)
    }

    @Test fun grafo_dirigido_no_se_puede_volver() {
        // 4 no tiene aristas de salida
        assertNull(Dijkstra.caminoMinimo(grafoPequeno(), 4, 0))
    }

    @Test fun caso_limite_origen_igual_a_destino() {
        val r = Dijkstra.caminoMinimo(grafoPequeno(), 3, 3)!!
        assertEquals(listOf(3), r.camino)
        assertEquals(0.0, r.metros, 0.0)
    }

    @Test fun nodo_aislado_o_inexistente() {
        assertNull(Dijkstra.caminoMinimo(grafoPequeno(), 0, 5))
        assertNull(Dijkstra.caminoMinimo(grafoPequeno(), 0, 99))
    }

    @Test fun cerrar_una_calle_cambia_el_camino() {
        val g = grafoPequeno().copia()
        g.quitarArista(2, 1)
        val r = Dijkstra.caminoMinimo(g, 0, 4)!!
        assertEquals(listOf(0, 1, 3, 4), r.camino)   // 4 + 1 + 3 = 8
        assertEquals(8.0, r.metros, 1e-9)
        // el original no cambió
        assertEquals(7.0, Dijkstra.caminoMinimo(grafoPequeno(), 0, 4)!!.metros, 1e-9)
    }

    @Test fun desde_origen_da_todas_las_distancias() {
        val d = Dijkstra.desdeOrigen(grafoPequeno(), 0)
        assertEquals(mapOf(0 to 0.0, 2 to 1.0, 1 to 3.0, 3 to 4.0, 4 to 7.0), d)
    }

    @Test fun ruta_optimizada_suma_tramos_y_nunca_es_peor_que_la_actual() {
        val g = grafoPequeno()
        val rec = RecorridoGrafo(
            rutaId = 9, nombre = "Prueba", sentido = "hacia_unsa", salidas = listOf("06:00"),
            paraderos = listOf(
                ParaderoGrafo("A", 0.0, 0.0, 0),
                ParaderoGrafo("B", 0.0, 0.0, 3),
                ParaderoGrafo("C", 0.0, 0.0, 4)
            ),
            actualM = listOf(9.0, 3.0)        // hoy el bus va 0→1→... (9 m) y 3→4 (3 m)
        )
        val opt = rutaOptimizada(g, rec)
        assertEquals(12.0, opt.actualM, 1e-9)
        assertEquals(4.0 + 3.0, opt.optimoM, 1e-9)
        assertEquals(5.0, opt.ahorroM, 1e-9)
        assertEquals(listOf(0, 2, 1, 3, 4), opt.camino)
        assertEquals(0, opt.tramosSinCamino)
    }

    /** Prueba P1: Cono Sur ida con los datos reales de assets/grafo.json. */
    @Test fun p1_cono_sur_ida_con_datos_reales() {
        val archivo = File("src/main/assets/grafo.json")
        assumeTrue("No se encontró ${archivo.absolutePath}", archivo.exists())   // se corre desde app/
        val datos = CargadorGrafo.desdeTexto(archivo.readText())
        val rec = datos.recorrido(rutaId = 2, ida = true)!!
        val opt = rutaOptimizada(datos.grafo, rec)

        assertEquals(13, rec.paraderos.size)
        assertEquals(0, opt.tramosSinCamino)
        // tolerancia de 1 %: al unir puntos cercanos las longitudes cambian unos metros
        assertTrue(opt.optimoM <= opt.actualM * 1.01)
        println("P1 Cono Sur ida: actual %.2f km, optimizada %.2f km, ahorro %.1f %%, %d nodos explorados"
            .format(opt.actualM / 1000, opt.optimoM / 1000, opt.ahorroPorcentaje, opt.nodosExplorados))
    }
}
