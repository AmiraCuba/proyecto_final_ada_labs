package com.unsa.busunsa.domain

import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.domain.grafo.AStar
import com.unsa.busunsa.domain.grafo.Grafo
import com.unsa.busunsa.domain.grafo.porTramos
import kotlin.math.ceil

class Bus(
    val codigo: String,
    val ruta: Ruta,
    val capacidad: Int = 50,
    /** Red de calles para el ETA con A*. Sin grafo, el ETA suma los tramos en línea recta. */
    val grafo: Grafo? = null
) {
    companion object {
        const val RADIO_PARADERO_M = 40.0
        const val VENTANA_MS = 180_000L
        const val VELOCIDAD_MINIMA_MPS = 1.0
        const val VELOCIDAD_RESPALDO_MPS = 5.0
    }

    var sentido: Sentido = Sentido.IDA
        private set
    var ingresos: Int = 0
        private set
    var ultimoParadero: Paradero? = null
        private set
    var ultimaPosicion: Posicion? = null
        private set

    private val ventana = ArrayDeque<Posicion>()
    private val vMax: Double by lazy { grafo?.velocidadMaximaMps() ?: 1.0 }

    fun iniciarRecorrido(sentido: Sentido = Sentido.IDA) {
        this.sentido = sentido
        ingresos = 0
        ultimoParadero = null
        ultimaPosicion = null
        ventana.clear()
    }

    fun registrarIngreso() { ingresos++ }                       // RNF05: solo un contador
    fun porcentajeAforo(): Int = Aforo.porcentaje(ingresos, capacidad)
    fun nivelAforo(): Occupancy = Aforo.nivel(porcentajeAforo())

    /** Devuelve false si la lectura se descartó por el filtro de 50 m */
    fun recibirPosicion(p: Posicion): Boolean {
        if (!FiltroUbicacion.esValida(p)) return false
        ultimaPosicion = p
        ventana.addLast(p)
        while (ventana.size > 1 && p.timestampMs - ventana.first().timestampMs > VENTANA_MS) {
            ventana.removeFirst()
        }
        val sig = siguienteParadero()
        if (sig != null && sig.distanciaHasta(p) <= RADIO_PARADERO_M) ultimoParadero = sig
        return true
    }

    fun siguienteParadero(): Paradero? {
        val ultimo = ultimoParadero
        return if (ultimo == null) ruta.primero(sentido) else ruta.avanzar(ultimo, sentido)
    }

    fun velocidadPromedioMps(): Double? {
        if (ventana.size < 2) return null
        var metros = 0.0
        for (i in 1 until ventana.size) {
            val a = ventana[i - 1]
            val b = ventana[i]
            metros += Geo.distanciaM(a.lat, a.lon, b.lat, b.lon)
        }
        val segundos = (ventana.last().timestampMs - ventana.first().timestampMs) / 1000.0
        return if (segundos > 0) metros / segundos else null
    }

    /**
     * Nodos del grafo por los que el bus debe pasar, en orden: el más cercano a su
     * posición y luego cada paradero pendiente hasta [destino]. Null si no hay grafo,
     * no hay lecturas o el bus ya pasó el destino.
     */
    fun puntosDeControl(destino: Paradero): List<Int>? {
        val g = grafo ?: return null
        val pos = ultimaPosicion ?: return null
        val sig = siguienteParadero() ?: return null
        val pendientes = ruta.tramo(sig, destino, sentido) ?: return null
        val desde = g.nodoMasCercano(pos.lat, pos.lon) ?: return null
        val nodos = pendientes.map { it.nodo ?: g.nodoMasCercano(it.lat, it.lon) ?: return null }
        return listOf(desde) + nodos
    }

    /**
     * ETA a [destino]. La distancia sale de A* desde el nodo más cercano al bus,
     * pasando por cada paradero pendiente (el bus no puede saltárselos). Si no hay
     * grafo o A* no encuentra camino, se suman los tramos en línea recta.
     * El tiempo usa la velocidad promedio de los últimos minutos; si el bus está
     * detenido o aún no hay datos, se usa el tiempo de A* (velocidad de las calles).
     */
    fun calcularETA(destino: Paradero): EtaResultado {
        val pos = ultimaPosicion ?: return EtaResultado(null, 0, 0.0)
        if (destino.distanciaHasta(pos) <= RADIO_PARADERO_M) return EtaResultado(0, 0, 0.0)

        val sig = siguienteParadero() ?: return EtaResultado(null, 0, 0.0, yaPaso = true)
        val pendientes = ruta.tramo(sig, destino, sentido)
            ?: return EtaResultado(null, 0, 0.0, yaPaso = true)

        val g = grafo
        val aStar = if (g == null) null else puntosDeControl(destino)?.let { puntos ->
            porTramos(puntos) { a, b -> AStar.caminoMinimo(g, a, b, vMax) }
        }
        val restante = aStar?.metros
            ?: (sig.distanciaHasta(pos) + ruta.distanciaEntre(sig, destino, sentido)!!)

        val v = velocidadPromedioMps()?.takeIf { it >= VELOCIDAD_MINIMA_MPS }
        val segundos = when {
            v != null -> restante / v
            aStar != null -> aStar.segundos
            else -> restante / VELOCIDAD_RESPALDO_MPS
        }
        val minutos = ceil(segundos / 60.0).toInt()
        return EtaResultado(minutos, pendientes.size, restante, nodosExplorados = aStar?.nodosExplorados ?: 0)
    }
}