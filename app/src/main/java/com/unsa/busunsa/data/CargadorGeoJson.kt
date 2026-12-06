package com.unsa.busunsa.data

import android.content.Context
import org.json.JSONObject

/** Paradero tal como viene en el GeoJSON (ya convertido a lat, lon). */
data class ParaderoGeo(val orden: Int, val nombre: String, val lat: Double, val lon: Double, val campus: Boolean)

/** Un archivo de rutas/: el trazado (LineString) y sus paraderos ordenados. */
data class RecorridoGeo(
    val rutaId: Int,
    val nombre: String,
    val sentido: String,                    // "hacia_unsa" / "desde_unsa"
    val color: String,                      // "#7A0C0F"
    val linea: List<Pair<Double, Double>>,  // (lat, lon)
    val paraderos: List<ParaderoGeo>
) {
    val esIda: Boolean get() = sentido == "hacia_unsa"
}

/** Lee los 4 GeoJSON de assets/rutas/ (docs/CONTRATO_JSON.md, sección 3). */
object CargadorGeoJson {

    val ARCHIVOS = listOf(
        "cono_norte_hacia_unsa", "cono_norte_desde_unsa",
        "cono_sur_hacia_unsa", "cono_sur_desde_unsa"
    )

    @Volatile private var cache: List<RecorridoGeo>? = null

    fun desdeAssets(context: Context): List<RecorridoGeo> =
        cache ?: synchronized(this) {
            cache ?: ARCHIVOS.map { nombre ->
                desdeTexto(context.assets.open("rutas/$nombre.geojson").bufferedReader().use { it.readText() })
            }.also { cache = it }
        }

    /** Separado de Android para poder usarlo en las pruebas unitarias. GeoJSON trae [lon, lat]. */
    fun desdeTexto(texto: String): RecorridoGeo {
        val features = JSONObject(texto).getJSONArray("features")
        var recorrido: JSONObject? = null
        var linea = emptyList<Pair<Double, Double>>()
        val paraderos = mutableListOf<ParaderoGeo>()
        for (i in 0 until features.length()) {
            val f = features.getJSONObject(i)
            val props = f.getJSONObject("properties")
            val coords = f.getJSONObject("geometry").getJSONArray("coordinates")
            when (props.optString("tipo")) {
                "recorrido" -> {
                    recorrido = props
                    linea = List(coords.length()) { j ->
                        val c = coords.getJSONArray(j)
                        c.getDouble(1) to c.getDouble(0)
                    }
                }
                "paradero" -> paraderos.add(
                    ParaderoGeo(
                        props.getInt("orden"), props.getString("nombre"),
                        coords.getDouble(1), coords.getDouble(0), props.optBoolean("campus", false)
                    )
                )
            }
        }
        val r = recorrido ?: error("El GeoJSON no tiene un LineString con tipo = recorrido")
        return RecorridoGeo(
            rutaId = r.getInt("rutaId"),
            nombre = r.getString("nombre"),
            sentido = r.getString("sentido"),
            color = r.optString("color", "#7A0C0F"),
            linea = linea,
            paraderos = paraderos.sortedBy { it.orden }
        )
    }
}
