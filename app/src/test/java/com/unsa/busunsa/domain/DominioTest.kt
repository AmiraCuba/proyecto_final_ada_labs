package com.unsa.busunsa.domain

import com.unsa.busunsa.data.CargadorGrafo
import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.domain.grafo.AStar
import com.unsa.busunsa.domain.grafo.DatosRutas
import com.unsa.busunsa.domain.grafo.Dijkstra
import com.unsa.busunsa.domain.grafo.Grafo
import com.unsa.busunsa.domain.grafo.Peso
import com.unsa.busunsa.domain.grafo.porTramos
import com.unsa.busunsa.domain.grafo.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class DominioTest {
    private val M_POR_GRADO = 111_194.9266

    private fun lon(metros: Double) = metros / M_POR_GRADO
    private fun pos(metros: Double, segundos: Int, precision: Float = 5f) =
        Posicion(0.0, lon(metros), segundos * 1000L, precision)

    private fun rutaDePrueba(): Ruta {
        val r = Ruta(1, "Prueba")
        r.agregar(Paradero(1, "A", 0.0, lon(0.0)))
        r.agregar(Paradero(2, "B", 0.0, lon(1000.0)))
        r.agregar(Paradero(3, "C", 0.0, lon(2000.0)))
        return r
    }

    @Test fun haversine_un_grado_de_latitud() {
        assertEquals(111_195.0, Geo.distanciaM(0.0, 0.0, 1.0, 0.0), 50.0)
    }

    @Test fun ruta_ida_vuelta_y_busqueda() {
        val r = rutaDePrueba()
        assertEquals(3, r.tamanio)
        assertEquals(listOf("A", "B", "C"), r.recorrerIda().map { it.nombre })
        assertEquals(listOf("C", "B", "A"), r.recorrerVuelta().map { it.nombre })
        assertNull(r.buscar("Z"))
        assertEquals(2000.0, r.distanciaEntre(r.cabeza!!, r.cola!!, Sentido.IDA)!!, 1.0)
    }

    @Test fun filtro_50_metros() {
        assertTrue(FiltroUbicacion.esValida(Posicion(0.0, 0.0, 0L, 50f)))
        assertFalse(FiltroUbicacion.esValida(Posicion(0.0, 0.0, 0L, 51f)))
    }

    @Test fun lectura_imprecisa_se_descarta() {
        val bus = Bus("Bus 08", rutaDePrueba())
        assertFalse(bus.recibirPosicion(pos(0.0, 0, precision = 80f)))
    }

    @Test fun eta_a_velocidad_constante() {
        val ruta = rutaDePrueba()
        val bus = Bus("Bus 08", ruta)
        bus.iniciarRecorrido()
        for (s in 0..60 step 10) bus.recibirPosicion(pos(s * 10.0, s))
        val eta = bus.calcularETA(ruta.buscar("C")!!)
        assertEquals(3, eta.minutos)
        assertEquals(2, eta.paraderosFaltantes)
        assertEquals(1400.0, eta.distanciaRestanteM, 1.0)
    }

    @Test fun eta_sin_lecturas_es_null() {
        val ruta = rutaDePrueba()
        assertNull(Bus("Bus 08", ruta).calcularETA(ruta.buscar("C")!!).minutos)
    }

    @Test fun eta_cero_si_ya_esta_en_el_paradero() {
        val ruta = rutaDePrueba()
        val bus = Bus("Bus 08", ruta)
        bus.recibirPosicion(pos(2000.0, 0))
        assertEquals(0, bus.calcularETA(ruta.buscar("C")!!).minutos)
    }

    @Test fun detecta_que_el_bus_ya_paso_el_paradero() {
        val ruta = rutaDePrueba()
        val bus = Bus("Bus 08", ruta)
        bus.recibirPosicion(pos(0.0, 0))
        bus.recibirPosicion(pos(1000.0, 100))
        bus.recibirPosicion(pos(1200.0, 120))
        assertTrue(bus.calcularETA(ruta.buscar("A")!!).yaPaso)
    }

    @Test fun aforo_por_ingresos() {
        assertEquals(76, Aforo.porcentaje(38, 50))
        assertEquals(Occupancy.ALMOST, Aforo.nivel(76))
        assertEquals(Occupancy.SEATS, Aforo.nivel(20))
        assertEquals(Occupancy.FULL, Aforo.nivel(96))
        assertEquals(0, Aforo.porcentaje(10, 0))
        assertEquals(100, Aforo.porcentaje(60, 50))
    }

    @Test fun aforo_umbrales_del_contrato() {
        // < 60 % hay asientos, 60–89 % casi lleno, >= 90 % lleno (CONTRATO_JSON.md)
        assertEquals(Occupancy.SEATS, Aforo.nivel(59))
        assertEquals(Occupancy.ALMOST, Aforo.nivel(60))
        assertEquals(Occupancy.ALMOST, Aforo.nivel(89))
        assertEquals(Occupancy.FULL, Aforo.nivel(90))
    }

    // ------------------------------------------------------------------ A*

    /**
     * Cuadrícula de 6 x 6 cruces separados ~100 m, calles de doble sentido a 10 m/s,
     * y una avenida rápida (20 m/s) en la fila 0 para que tiempo y distancia no coincidan.
     * Los pesos son distancias reales, así que la heurística de A* es admisible.
     */
    private fun cuadricula(): Grafo {
        val g = Grafo()
        val paso = 100.0 / M_POR_GRADO
        fun id(f: Int, c: Int) = f * 6 + c
        for (f in 0 until 6) for (c in 0 until 6) g.agregarNodo(id(f, c), f * paso, c * paso)
        fun calle(a: Int, b: Int, vel: Double) {
            val na = g.nodo(a)!!; val nb = g.nodo(b)!!
            val m = Geo.distanciaM(na.lat, na.lon, nb.lat, nb.lon)
            g.agregarArista(a, b, m, m / vel)
            g.agregarArista(b, a, m, m / vel)
        }
        for (f in 0 until 6) for (c in 0 until 6) {
            if (c < 5) calle(id(f, c), id(f, c + 1), if (f == 0) 20.0 else 10.0)
            if (f < 5) calle(id(f, c), id(f + 1, c), 10.0)
        }
        return g
    }

    private fun datosReales(): DatosRutas {
        val archivo = File("src/main/assets/grafo.json")      // las pruebas corren desde app/
        assumeTrue("No se encontró ${archivo.absolutePath}", archivo.exists())
        return CargadorGrafo.desdeTexto(archivo.readText())
    }

    @Test fun astar_da_lo_mismo_que_dijkstra_en_la_cuadricula() {
        val g = cuadricula()
        for (o in g.ids()) for (d in g.ids()) {
            val a = AStar.caminoMinimo(g, o, d)!!
            val dj = Dijkstra.caminoMinimo(g, o, d, Peso.TIEMPO)!!
            assertEquals("tiempo $o→$d", dj.segundos, a.segundos, 1e-6)
            assertEquals("distancia $o→$d", dj.metros, a.metros, 1e-6)
            assertTrue("A* no debe explorar más que Dijkstra ($o→$d)", a.nodosExplorados <= dj.nodosExplorados)
        }
    }

    @Test fun astar_da_lo_mismo_que_dijkstra_con_datos_reales() {
        val datos = datosReales()
        var exploradosA = 0
        var exploradosD = 0
        for (r in datos.recorridos) {
            for ((p, q) in r.paraderos.zipWithNext()) {
                val a = AStar.caminoMinimo(datos.grafo, p.nodo, q.nodo)
                val dj = Dijkstra.caminoMinimo(datos.grafo, p.nodo, q.nodo, Peso.TIEMPO)
                assertNotNull("A* sin camino ${p.nombre} → ${q.nombre}", a)
                assertNotNull(dj)
                assertEquals("${r.nombre} ${r.sentido}: ${p.nombre} → ${q.nombre}", dj!!.segundos, a!!.segundos, 1e-6)
                assertEquals(dj.metros, a.metros, 0.5)
                exploradosA += a.nodosExplorados
                exploradosD += dj.nodosExplorados
            }
        }
        assertTrue("A* exploró $exploradosA y Dijkstra $exploradosD", exploradosA < exploradosD)
    }

    /** P2: ETA al Mercado 3 de Octubre, Cono Sur ida, con el bus en Av. Characato (paradero 2). */
    @Test fun p2_eta_al_mercado_3_de_octubre() {
        val datos = datosReales()
        val ruta = datos.recorrido(rutaId = 2, ida = true)!!.aRuta()
        val bus = Bus("bus12", ruta, capacidad = 45, grafo = datos.grafo)
        val p1 = ruta.cabeza!!
        val p2 = p1.siguiente!!
        val mercado = ruta.buscar("Mercado 3 de Octubre")!!

        // Del paradero 1 al 2 a 25 km/h
        val v = 25 / 3.6
        val t2 = (p1.distanciaHasta(p2) / v * 1000).toLong()
        bus.recibirPosicion(Posicion(p1.lat, p1.lon, 0L, 8f))
        bus.recibirPosicion(Posicion(p2.lat, p2.lon, t2, 8f))
        assertEquals("Av. Sabandía", bus.siguienteParadero()!!.nombre)

        val eta = bus.calcularETA(mercado)
        assertFalse(eta.yaPaso)
        assertEquals(3, eta.paraderosFaltantes)            // Sabandía, Simón Bolívar, Mercado
        assertEquals(6541.2, eta.distanciaRestanteM, 1.0)  // A* por las calles del grafo
        assertEquals(16, eta.minutos)                      // 6541 m / 6.94 m/s = 15.7 min
        assertTrue(eta.nodosExplorados > 0)

        // A* sobre los mismos tramos explora menos nodos que Dijkstra
        val dijkstra = porTramos(bus.puntosDeControl(mercado)!!) { o, d ->
            Dijkstra.caminoMinimo(datos.grafo, o, d, Peso.TIEMPO)
        }!!
        assertEquals(dijkstra.metros, eta.distanciaRestanteM, 0.5)
        assertTrue(eta.nodosExplorados < dijkstra.nodosExplorados)
        println("P2 Mercado 3 de Octubre: %d min, %.0f m, A* %d nodos, Dijkstra %d nodos"
            .format(eta.minutos, eta.distanciaRestanteM, eta.nodosExplorados, dijkstra.nodosExplorados))
    }

    /** P4: casos límite de A*: origen igual a destino, y sin camino. */
    @Test fun p4_astar_origen_igual_a_destino() {
        val r = AStar.caminoMinimo(cuadricula(), 14, 14)!!
        assertEquals(listOf(14), r.camino)
        assertEquals(0.0, r.metros, 0.0)
        assertEquals(0.0, r.segundos, 0.0)
        assertEquals(1, r.nodosExplorados)
    }

    @Test fun p4_astar_sin_camino() {
        val g = cuadricula()
        g.agregarNodo(99, 0.5, 0.5)                          // nodo aislado
        assertNull(AStar.caminoMinimo(g, 0, 99))
        assertNull(AStar.caminoMinimo(g, 0, 1234))           // no existe
        // calle de un solo sentido: se puede ir pero no volver
        g.agregarNodo(100, 0.0, -100.0 / M_POR_GRADO)
        g.agregarArista(100, 0, 100.0, 10.0)
        assertNotNull(AStar.caminoMinimo(g, 100, 35))
        assertNull(AStar.caminoMinimo(g, 35, 100))
    }

    @Test fun p4_eta_sin_camino_en_el_grafo_usa_linea_recta() {
        val ruta = rutaDePrueba()
        val g = Grafo()                                      // paraderos sin calles que los unan
        ruta.recorrerIda().forEach { g.agregarNodo(it.id, it.lat, it.lon) }
        val bus = Bus("Bus 08", ruta, grafo = g)
        for (s in 0..60 step 10) bus.recibirPosicion(pos(s * 10.0, s))
        val eta = bus.calcularETA(ruta.buscar("C")!!)
        assertEquals(3, eta.minutos)                         // igual que eta_a_velocidad_constante
        assertEquals(1400.0, eta.distanciaRestanteM, 1.0)
        assertEquals(0, eta.nodosExplorados)
    }

    @Test fun p4_eta_con_el_bus_en_el_paradero_es_cero() {
        val datos = datosReales()
        val ruta = datos.recorrido(rutaId = 2, ida = true)!!.aRuta()
        val bus = Bus("bus12", ruta, grafo = datos.grafo)
        val mercado = ruta.buscar("Mercado 3 de Octubre")!!
        bus.recibirPosicion(Posicion(mercado.lat, mercado.lon, 0L, 8f))
        assertEquals(0, bus.calcularETA(mercado).minutos)
    }
    private fun redPuenteGrau(): Grafo {
        val g = Grafo()
        for (i in 0..4) g.agregarNodo(i, 0.0, 0.0)
        fun calle(a: Int, b: Int, m: Double) {
            g.agregarArista(a, b, m, m / 10.0)
            g.agregarArista(b, a, m, m / 10.0)
        }
        calle(0, 1, 300.0)
        calle(1, 2, 400.0)
        calle(2, 3, 500.0)
        calle(0, 4, 800.0)   // desvio
        calle(4, 2, 900.0)
        return g
    }

    @Test fun floyd_warshall_coincide_con_dijkstra() {
        val g = redPuenteGrau()
        val ids = listOf(0, 1, 2, 3, 4)
        val fw = FloydWarshall.resolver(matrizEntre(g, ids))
        for (i in ids) {
            val d = Dijkstra.desdeOrigen(g, i, Peso.TIEMPO)
            for (j in ids) assertEquals(d.getValue(j), fw.dist[i][j], 1e-9)
        }
        assertEquals(70.0, fw.dist[0][2], 1e-9)
        assertEquals(listOf(0, 3), fw.camino(0, 3))
        assertEquals(listOf(2), fw.camino(2, 2))
    }

    @Test fun P3_cierre_del_puente_grau() {
        val g = redPuenteGrau()
        val r = simularCierre(g, listOf(0, 1, 2, 3, 4), 0, 1)   // se cierra Juan de la Torre <-> Puente Grau
        assertEquals(70.0, r.antes.dist[0][2], 1e-9)             // antes: por el puente
        assertEquals(170.0, r.despues.dist[0][2], 1e-9)          // despues: por el desvio
        assertEquals(listOf(0, 2), r.despues.camino(0, 2))
        assertEquals(210.0, r.despues.dist[0][1], 1e-9)          // 0 -> 4 -> 2 -> 1
        assertTrue(r.cambios.any { it.desde == 0 && it.hasta == 2 && it.despuesSeg > it.antesSeg })
        // el grafo original no se modifica
        assertTrue(g.vecinos(0).any { it.destino == 1 })
    }

    @Test fun P5_caso_extremo_sin_ruta_alternativa() {
        val g = Grafo()
        for (i in 0..2) g.agregarNodo(i, 0.0, 0.0)
        for ((a, b) in listOf(0 to 1, 1 to 2)) {
            g.agregarArista(a, b, 100.0, 10.0)
            g.agregarArista(b, a, 100.0, 10.0)
        }
        val r = simularCierre(g, listOf(0, 1, 2), 1, 2)
        assertEquals(INF, r.despues.dist[0][2], 0.0)
        assertTrue(r.despues.camino(0, 2).isEmpty())
        assertTrue(r.cambios.first { it.desde == 0 && it.hasta == 2 }.sinRuta)

        // cerrar una calle que no existe no cambia nada
        assertTrue(simularCierre(g, listOf(0, 1, 2), 0, 2).cambios.isEmpty())

        // un solo nodo
        val solo = FloydWarshall.resolver(arrayOf(doubleArrayOf(INF)))
        assertEquals(0.0, solo.dist[0][0], 0.0)
        assertEquals(listOf(0), solo.camino(0, 0))
    }
    @Test fun floyd_warshall_reconstruye_camino() {
        val m = arrayOf(
            doubleArrayOf(0.0, 1.0, INF),
            doubleArrayOf(INF, 0.0, 1.0),
            doubleArrayOf(INF, INF, 0.0)
        )
        val fw = FloydWarshall.resolver(m)
        assertEquals(2.0, fw.dist[0][2], 1e-9)
        assertEquals(listOf(0, 1, 2), fw.camino(0, 2))
        assertTrue(fw.camino(2, 0).isEmpty())
    }
}