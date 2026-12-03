package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.BusRoute
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.components.*

@Composable
fun RoutesScreen(onRouteClick: (Int) -> Unit, onShowMap: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Rutas", "${MockData.routes.size} rutas universitarias")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoBanner("Servicio de lunes a sábado", "6:30 a 21:30", Icons.Filled.Schedule)
            MockData.routes.forEach { RouteCard(it, onRouteClick, onShowMap) }
        }
    }
}

@Composable
private fun RouteCard(route: BusRoute, onClick: (Int) -> Unit, onShowMap: () -> Unit) {
    AppCard(contentPadding = 0.dp) {
        Row(
            Modifier.clickable { onClick(route.id) }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BusBadge(route.id, route.color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("RUTA ${route.id}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(route.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                RouteLine(route.color, route.dashed)
                Spacer(Modifier.height(4.dp))
                Text("Salidas: ${route.departures}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Pill(
                    route.status,
                    if (route.status == "En ruta") Icons.Filled.DirectionsBus else Icons.Filled.Place,
                    MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
        HorizontalDivider()
        TextButton(onClick = onShowMap, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Map, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ver en el mapa", fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Línea sólida (ruta 1) o punteada (ruta 2), útil para no depender solo del color. */
@Composable
fun RouteLine(color: Color, dashed: Boolean) {
    Canvas(Modifier.fillMaxWidth().height(4.dp).padding(top = 2.dp)) {
        drawLine(
            color, Offset(0f, 2f), Offset(size.width, 2f), strokeWidth = 5f,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) else null
        )
    }
}
