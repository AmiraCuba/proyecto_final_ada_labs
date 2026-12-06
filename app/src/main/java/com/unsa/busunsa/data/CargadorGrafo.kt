package com.unsa.busunsa.data

import android.content.Context
import com.unsa.busunsa.domain.grafo.DatosRutas
import com.unsa.busunsa.domain.grafo.Grafo
import com.unsa.busunsa.domain.grafo.ParaderoGrafo
import com.unsa.busunsa.domain.grafo.RecorridoGrafo
import org.json.JSONObject

/** Lee assets/grafo.json (lo genera herramientas/generar_grafo.py). */
object CargadorGrafo {

    @Volatile private var cache: DatosRutas? = null

    /** Carga una sola vez y reutiliza el resultado. */
    fun desdeAssets(context: Context, archivo: String = "grafo.json"): DatosRutas =
        cache ?: synchronized(this) {
            cache ?: desdeTexto(
                context.assets.open(archivo).bufferedReader().use { it.readText() }
            ).also { cache = it }
        }

    /** Separado de Android para poder usarlo en las pruebas unitarias. */
    fun desdeTexto(texto: String): DatosRutas {
        val json = JSONObject(texto)
        val g = Grafo()

        val nodos = json.getJSONArray("nodos")
        for (i in 0 until nodos.length()) {
            val n = nodos.getJSONObject(i)
            g.agregarNodo(n.getInt("id"), n.getDouble("lat"), n.getDouble("lon"))
        }
        val aristas = json.getJSONArray("aristas")
        for (i in 0 until aristas.length()) {
            val a = aristas.getJSONObject(i)
            g.agregarArista(a.getInt("a"), a.getInt("b"), a.getDouble("m"), a.getDouble("s"))
        }

        val recorridos = mutableListOf<RecorridoGrafo>()
        val rutas = json.getJSONArray("rutas")
        for (i in 0 until rutas.length()) {
            val r = rutas.getJSONObject(i)
            val ps = r.getJSONArray("paraderos")
            val paraderos = (0 until ps.length()).map {
                val p = ps.getJSONObject(it)
                ParaderoGrafo(p.getString("nombre"), p.getDouble("lat"), p.getDouble("lon"), p.getInt("nodo"))
            }
            val sal = r.getJSONArray("salidas")
            val act = r.getJSONArray("actualM")
            recorridos.add(
                RecorridoGrafo(
                    rutaId = r.getInt("rutaId"),
                    nombre = r.getString("nombre"),
                    sentido = r.getString("sentido"),
                    salidas = (0 until sal.length()).map { sal.getString(it) },
                    paraderos = paraderos,
                    actualM = (0 until act.length()).map { act.getDouble(it) }
                )
            )
        }
        return DatosRutas(json.optString("modo", "geojson"), g, recorridos)
    }
}
