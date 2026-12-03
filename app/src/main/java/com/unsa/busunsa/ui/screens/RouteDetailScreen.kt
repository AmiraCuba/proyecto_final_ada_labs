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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*

@Composable
fun RouteDetailScreen(routeId: Int, vm: AppViewModel, onBack: () -> Unit, onShowMap: () -> Unit) {
    val route = MockData.route(routeId)
    val isFavorite = vm.favoriteRouteId == routeId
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
