package com.unsa.busunsa.domain.grafo

import com.unsa.busunsa.domain.Bus
import com.unsa.busunsa.domain.Geo

object GrafoParaderos {
    private val datos = listOf(
        Triple("Puerta Av. Virgen del Pilar (Biomédicas)", -16.411700, -71.534452),
        Triple("Puerta Av. Venezuela (Sociales)", -16.405271, -71.520704),
        Triple("Estadio Ho Chi Minh (Ingenierías)", -16.401569, -71.524028),
        Triple("Av. La Salle", -16.401167, -71.525205),
        Triple("Av. Goyeneche", -16.399883, -71.526176),
        Triple("Av. Progreso", -16.394150, -71.521559),
        Triple("Av. Juan de la Torre", -16.391849, -71.532698),
        Triple("Puente Grau", -16.392552, -71.538733),
        Triple("Av. Ejército", -16.390506, -71.545101),
        Triple("Av. Aviación", -16.356469, -71.565464),
        Triple("Río Seco - Cerro Colorado", -16.353096, -71.569624),
        Triple("Entrada Ciudad Municipal", -16.326739, -71.594971),
        Triple("Puente peatonal de Ciudad de Dios", -16.307925, -71.613796)
    )

    val escenario: EscenarioCierre by lazy {
        val g = Grafo()
        datos.forEachIndexed { i, d -> g.agregarNodo(i, d.second, d.third) }

        fun calle(a: Int, b: Int, factor: Double = 1.0) {
            val m = factor * Geo.distanciaM(datos[a].second, datos[a].third, datos[b].second, datos[b].third)
            val s = m / Bus.VELOCIDAD_RESPALDO_MPS
            g.agregarArista(a, b, m, s)
            g.agregarArista(b, a, m, s)
        }
        for (i in 0 until datos.size - 1) calle(i, i + 1)
        // desvio: calculo con la distancia a traves del Puente Grau (indices 6 -> 7 -> 8)
        val porPuente = Geo.distanciaM(datos[6].second, datos[6].third, datos[7].second, datos[7].third) +
                Geo.distanciaM(datos[7].second, datos[7].third, datos[8].second, datos[8].third)
        val directa = Geo.distanciaM(datos[6].second, datos[6].third, datos[8].second, datos[8].third)
        calle(6, 8, 1.8 * porPuente / directa)

        EscenarioCierre(g, datos.mapIndexed { i, d -> ParaderoGrafo(d.first, d.second, d.third, i) })
    }
}