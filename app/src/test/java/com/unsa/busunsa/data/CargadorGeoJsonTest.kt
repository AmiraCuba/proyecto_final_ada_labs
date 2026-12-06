package com.unsa.busunsa.data

import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class CargadorGeoJsonTest {

    private fun leer(nombre: String): RecorridoGeo {
        val archivo = File("src/main/assets/rutas/$nombre.geojson")    // las pruebas corren desde app/
        assumeTrue("No se encontró ${archivo.absolutePath}", archivo.exists())
        return CargadorGeoJson.desdeTexto(archivo.readText())
    }

    @Test fun lee_los_4_recorridos() {
        val todos = CargadorGeoJson.ARCHIVOS.map { leer(it) }
        assertEquals(listOf(14, 13, 13, 18), todos.map { it.paraderos.size })
        assertEquals(listOf(true, false, true, false), todos.map { it.esIda })
        todos.forEach { r ->
            assertTrue("${r.nombre}: línea vacía", r.linea.size >= 2)
            assertEquals((1..r.paraderos.size).toList(), r.paraderos.map { it.orden })
        }
    }

    @Test fun convierte_lon_lat_a_lat_lon() {
        val r = leer("cono_sur_hacia_unsa")
        // Arequipa: latitud ≈ -16.4, longitud ≈ -71.5 (GeoJSON las guarda al revés)
        (r.linea + r.paraderos.map { it.lat to it.lon }).forEach { (lat, lon) ->
            assertTrue("lat $lat", lat in -16.6..-16.2)
            assertTrue("lon $lon", lon in -71.7..-71.4)
        }
        assertEquals(2, r.rutaId)
        assertEquals("#C2570C", r.color)
        assertEquals("Cruce del Penal de Socabaya (Reservorio)", r.paraderos.first().nombre)
    }

    @Test fun los_3_puntos_del_campus_en_el_regreso() {
        val r = leer("cono_norte_desde_unsa")
        assertEquals(listOf(true, true, true, false), r.paraderos.take(4).map { it.campus })
    }
}
