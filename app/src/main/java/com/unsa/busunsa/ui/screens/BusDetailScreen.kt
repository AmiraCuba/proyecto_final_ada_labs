package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.CargadorGrafo
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.data.repo.BusPosicion
import com.unsa.busunsa.data.repo.FirebaseBusRepository
import com.unsa.busunsa.data.repo.MockBusRepository
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.domain.Aforo
import com.unsa.busunsa.domain.Bus
import com.unsa.busunsa.domain.EtaResultado
import com.unsa.busunsa.domain.Posicion
import com.unsa.busunsa.domain.grafo.AStar
import com.unsa.busunsa.domain.grafo.DatosRutas
import com.unsa.busunsa.domain.grafo.Dijkstra
import com.unsa.busunsa.domain.grafo.Peso
import com.unsa.busunsa.domain.grafo.porTramos
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.AmberFg
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Lectura más antigua que esto se considera "Sin señal del bus" (docs/CONTRATO_JSON.md). */
private const val LECTURA_OBSOLETA_MS = 60_000L

/** Lo que muestra la pantalla: la última lectura del bus y el ETA calculado con A*. */
private data class EstadoEta(
    val lectura: BusPosicion? = null,
    val destino: String? = null,          // paradero al que se calcula el ETA
    val fin: String? = null,              // último paradero del recorrido
    val siguiente: String? = null,        // próximo paradero del bus
    val eta: EtaResultado? = null,
    val aStarExplorados: Int? = null,
    val dijkstraExplorados: Int? = null,
    val simulacionLocal: Boolean = false
)

@Composable
fun BusDetailScreen(routeId: Int, vm: AppViewModel, onBack: () -> Unit, onBackToMap: () -> Unit) {
    val route = MockData.route(routeId)
    val ejemplo = MockData.busOfRoute(routeId)
    val estado = rememberEtaEnVivo(routeId, vm.favoriteStop)

    // reloj para detectar lecturas viejas
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(5_000); ahora = System.currentTimeMillis() }
    }

    val lectura = estado.lectura
    val sinSenal = lectura != null && ahora - lectura.timestamp > LECTURA_OBSOLETA_MS
    val destino = estado.destino ?: vm.favoriteStop
    val hora = SimpleDateFormat("H:mm", Locale.getDefault())

    val subtitulo = when {
        lectura == null -> "Esperando la señal del bus…"
        sinSenal -> "${lectura.busId} · sin señal del bus"
        else -> "${lectura.busId} · actualizado " +
            SimpleDateFormat("H:mm:ss", Locale.getDefault()).format(Date(lectura.timestamp)) +
            if (estado.simulacionLocal) " · simulación local" else ""
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Ruta $routeId · ${route.name}", subtitulo, onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta azul de llegada
            val eta = estado.eta
            val textoEta = when {
                lectura == null || sinSenal || eta == null -> "--"
                eta.yaPaso -> "Ya pasó"
                eta.minutos == null -> "--"
                else -> "${eta.minutos} min"
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BusBadge(routeId, route.color, size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("LLEGA A ${destino.uppercase()} EN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                    Text(textoEta, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            // Cálculo del ETA con A* frente a Dijkstra
            AppCard {
                Text("Cálculo del ETA (A*)", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (eta != null && !eta.yaPaso && eta.minutos != null && lectura != null) {
                    Text("Faltan %.2f km y %d paraderos".format(eta.distanciaRestanteM / 1000, eta.paraderosFaltantes), fontSize = 13.sp)
                    if (eta.nodosExplorados == 0) {
                        Text("Sin camino en el grafo: distancia en línea recta", fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error)
                    }
                } else if (lectura == null) {
                    Text("Sin buses de esta ruta en servicio. Comparación desde el inicio del recorrido:", fontSize = 13.sp)
                }
                val a = estado.aStarExplorados
                val d = estado.dijkstraExplorados
                if (a != null && d != null) {
                    Text("Nodos explorados: A* $a · Dijkstra $d", fontSize = 13.sp)
                    if (d > 0) {
                        Text("A* exploró %.0f %% menos nodos para el mismo camino".format(100.0 * (d - a) / d),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text("No se pudo comparar: falta grafo.json o el paradero no está en el grafo", fontSize = 13.sp)
                }
            }
            // Aforo: de la lectura en vivo; si no hay, el dato de ejemplo
            val pct = lectura?.let { Aforo.porcentaje(it.ingresos, it.capacidad) } ?: ejemplo.occupancyPct
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("AFORO INFORMADO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        OccupancyChip(Aforo.nivel(pct))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ESTADO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        val textoEstado = when {
                            lectura == null -> "Sin datos"
                            sinSenal -> "Sin señal"
                            lectura.velocidad < 1 -> "En paradero"
                            else -> "En ruta"
                        }
                        Pill(textoEstado, Icons.Filled.DirectionsBus, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = AmberFg
                )
                Spacer(Modifier.height(6.dp))
                Text("Ocupación aproximada: $pct %", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Recorrido
            AppCard {
                Text("Tu recorrido", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                val minutos = eta?.takeIf { lectura != null && !sinSenal && !it.yaPaso }?.minutos
                RecorridoRow(
                    Icons.Filled.DirectionsBus,
                    estado.siguiente?.let { "El bus va hacia $it" } ?: "Ubicación del bus no disponible",
                    eta?.takeIf { minutos != null }?.let { "A ${it.paraderosFaltantes} paraderos de ti" } ?: "",
                    false
                )
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                RecorridoRow(
                    Icons.Filled.Star, "Subes en $destino",
                    minutos?.let { "Llegada estimada: " + hora.format(Date(ahora + it * 60_000L)) } ?: "Llegada estimada: --",
                    true
                )
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                RecorridoRow(Icons.Filled.Place, "Bajas en ${estado.fin ?: "Terminal UNSA"}", "", false)
            }
        }
        Box(Modifier.padding(16.dp)) {
            PrimaryButton("Volver al mapa", onBackToMap, icon = Icons.Filled.Map)
        }
    }
}

/**
 * Escucha la posición del bus de [rutaId] y recalcula el ETA a [paraderoFavorito] con A*
 * en cada lectura. Usa Firebase (datos del simulador); si Firebase falla, la simulación local.
 */
@Composable
private fun rememberEtaEnVivo(rutaId: Int, paraderoFavorito: String): EstadoEta {
    val context = LocalContext.current
    var estado by remember(rutaId, paraderoFavorito) { mutableStateOf(EstadoEta()) }

    LaunchedEffect(rutaId, paraderoFavorito) {
        val datos = runCatching { CargadorGrafo.desdeAssets(context) }.getOrNull() ?: return@LaunchedEffect
        estado = comparacionSinBus(datos, rutaId, paraderoFavorito)

        val local = MockBusRepository(context)
        val firebase = runCatching { FirebaseBusRepository() }.getOrNull()
        var simulacionLocal = firebase == null
        val buses = (firebase ?: local).observarBuses()
            .catch { simulacionLocal = true; emitAll(local.observarBuses()) }
            .map { lista -> lista.firstOrNull { it.rutaId == rutaId } }
            .distinctUntilChanged()      // Firebase reenvía la lista entera cuando cambia cualquier bus

        var bus: Bus? = null
        var clave: Pair<String, Sentido>? = null
        buses.collect { lectura ->
            if (lectura == null) {
                bus = null; clave = null
                estado = comparacionSinBus(datos, rutaId, paraderoFavorito)
                return@collect
            }
            // Cada sentido es otro recorrido: si cambia el bus o el sentido, se empieza de nuevo
            if (clave != (lectura.busId to lectura.sentido)) {
                val recorrido = datos.recorrido(rutaId, lectura.sentido == Sentido.HACIA_UNSA) ?: return@collect
                bus = Bus(lectura.busId, recorrido.aRuta(), lectura.capacidad, datos.grafo)
                clave = lectura.busId to lectura.sentido
            }
            val b = bus ?: return@collect
            b.recibirPosicion(Posicion(lectura.lat, lectura.lng, lectura.timestamp, lectura.accuracy.toFloat()))

            // Si el favorito no está en este recorrido, se usa el último paradero
            val destino = b.ruta.buscar(paraderoFavorito) ?: b.ruta.cola ?: return@collect
            val eta = b.calcularETA(destino)
            val dijkstra = b.puntosDeControl(destino)?.let { puntos ->
                porTramos(puntos) { o, d -> Dijkstra.caminoMinimo(datos.grafo, o, d, Peso.TIEMPO) }
            }
            estado = EstadoEta(
                lectura = lectura,
                destino = destino.nombre,
                fin = b.ruta.cola?.nombre,
                siguiente = b.siguienteParadero()?.nombre,
                eta = eta,
                aStarExplorados = eta.nodosExplorados.takeIf { dijkstra != null },
                dijkstraExplorados = dijkstra?.nodosExplorados,
                simulacionLocal = simulacionLocal
            )
        }
    }
    return estado
}

/** Sin bus en servicio: compara A* y Dijkstra desde el primer paradero de la ida hasta el favorito. */
private fun comparacionSinBus(datos: DatosRutas, rutaId: Int, paraderoFavorito: String): EstadoEta {
    val recorrido = datos.recorrido(rutaId, ida = true) ?: return EstadoEta()
    val i = recorrido.paraderos.indexOfFirst { it.nombre == paraderoFavorito }
        .takeIf { it > 0 } ?: recorrido.paraderos.lastIndex
    val puntos = recorrido.paraderos.take(i + 1).map { it.nodo }
    val vMax = datos.grafo.velocidadMaximaMps()
    val aStar = porTramos(puntos) { o, d -> AStar.caminoMinimo(datos.grafo, o, d, vMax) }
    val dijkstra = porTramos(puntos) { o, d -> Dijkstra.caminoMinimo(datos.grafo, o, d, Peso.TIEMPO) }
    return EstadoEta(
        destino = recorrido.paraderos[i].nombre,
        fin = recorrido.paraderos.last().nombre,
        aStarExplorados = aStar?.nodosExplorados,
        dijkstraExplorados = dijkstra?.nodosExplorados
    )
}

@Composable
private fun RecorridoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, highlight: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (sub.isNotEmpty()) Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
