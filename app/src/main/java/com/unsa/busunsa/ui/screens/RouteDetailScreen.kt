package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.CargadorGrafo
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.domain.grafo.RutaOptimizada
import com.unsa.busunsa.domain.grafo.rutaOptimizada
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*

@Composable
fun RouteDetailScreen(routeId: Int, vm: AppViewModel, onBack: () -> Unit, onShowMap: () -> Unit) {
    val route = MockData.route(routeId)
    val isFavorite = vm.favoriteRouteId == routeId
    val context = LocalContext.current
    val datos = remember { runCatching { CargadorGrafo.desdeAssets(context) }.getOrNull() }
    // Dijkstra entre paraderos consecutivos, para la ida y la vuelta de esta ruta
    val optimizadas = remember(datos, routeId) {
        if (datos == null) emptyList<RutaOptimizada>()
        else listOf(true, false).mapNotNull { ida ->
            datos.recorrido(routeId, ida)?.let { rutaOptimizada(datos.grafo, it) }
        }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Ruta $routeId · ${route.name}", "Terminal ${route.name.removePrefix("Cono ")} → UNSA", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BusBadge(routeId, route.color, size = 28.dp)
                    Spacer(Modifier.width(8.dp))
                    RouteLine(route.color, route.dashed)
                }
                Pill(route.status, Icons.Filled.DirectionsBus, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
            }
            AppCard {
                Text("Horarios", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Salidas: ${route.departures.removeSuffix("...").trim()}", fontSize = 13.sp)
                Text("Frecuencia: ${route.frequency}", fontSize = 13.sp)
            }
            AppCard {
                Text("Ruta optimizada (Dijkstra)", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (optimizadas.isEmpty()) {
                    Text("No se pudo cargar grafo.json", fontSize = 13.sp)
                }
                optimizadas.forEach { opt ->
                    val viaje = if (opt.recorrido.esIda) "Ida, hacia la UNSA" else "Vuelta, desde la UNSA"
                    Text(viaje, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Actual: %.2f km · Optimizada: %.2f km".format(opt.actualM / 1000, opt.optimoM / 1000), fontSize = 13.sp)
                    Text("Ahorro: %.2f km (%.1f %%) · %d min aprox.".format(
                        opt.ahorroM / 1000, opt.ahorroPorcentaje, (opt.optimoSegundos / 60).toInt()), fontSize = 13.sp)
                    Text("Nodos explorados: ${opt.nodosExplorados}", fontSize = 13.sp)
                    opt.tramos.maxByOrNull { it.ahorroM }?.takeIf { it.ahorroM > 1 }?.let { t ->
                        Text("Mayor ahorro: ${t.desde} → ${t.hasta} (%.0f m)".format(t.ahorroM), fontSize = 13.sp)
                    }
                    if (opt.tramosSinCamino > 0) {
                        Text("${opt.tramosSinCamino} tramos sin camino en el grafo", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (datos?.modo == "geojson") {
                    Text("Grafo de prueba sin calles alternativas. Generar grafo.json con --modo osm para los resultados finales.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            AppCard {
                Text("Recorrido y paraderos", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                route.stops.forEachIndexed { i, stop ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).border(2.dp, route.color, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("${i + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(12.dp))
                        Text("${stop.name} · ${stop.time}", fontSize = 14.sp)
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isFavorite) {
                OutlineButton("Ruta favorita guardada", onClick = {}, icon = Icons.Filled.Star)
            } else {
                PrimaryButton("Guardar como ruta favorita", onClick = { vm.favoriteRouteId = routeId }, icon = Icons.Filled.Star)
            }
            OutlineButton("Ver en el mapa", onShowMap, icon = Icons.Filled.Map)
        }
    }
}
