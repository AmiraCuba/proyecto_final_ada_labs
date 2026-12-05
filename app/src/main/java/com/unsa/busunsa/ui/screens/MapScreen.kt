package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.BusUi
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.*

@Composable
fun MapScreen(vm: AppViewModel, onBusClick: (routeId: Int) -> Unit) {
    var listMode by rememberSaveable { mutableStateOf(false) }
    if (listMode) ListView(vm, onBusClick) { listMode = false }
    else MapView(vm, onBusClick) { listMode = true }
}

@Composable
private fun MapListToggle(listSelected: Boolean, onMap: () -> Unit, onList: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.clip(shape).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape).padding(3.dp)
    ) {
        ToggleItem("Mapa", Icons.Filled.Map, !listSelected, onMap, Modifier.weight(1f, fill = false))
        ToggleItem("Lista", Icons.Filled.SwapHoriz, listSelected, onList, Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun ToggleItem(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier.widthIn(min = 100.dp).clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .then(if (selected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
}

/** Mapa simulado dibujado con Canvas. Para el mapa real ver README (maps-compose). */
@Composable
private fun FakeMap(highContrast: Boolean, modifier: Modifier) {
    val bg = if (highContrast) Color.White else Color(0xFFE9ECE4)
    val street = if (highContrast) Color.Black else Color.White
    Canvas(modifier.background(bg)) {
        val w = size.width
        val h = size.height
        val sw = if (highContrast) 6f else 14f
        for (i in 1..5) drawLine(street, Offset(0f, h * i / 6f), Offset(w, h * i / 6f + (i % 2) * 40f), strokeWidth = sw)
        for (i in 1..3) drawLine(street, Offset(w * i / 4f, 0f), Offset(w * i / 4f + 30f, h), strokeWidth = sw)
        val river = Path().apply {
            moveTo(0f, h * 0.62f); cubicTo(w * 0.3f, h * 0.5f, w * 0.6f, h * 0.8f, w, h * 0.6f)
        }
        drawPath(river, Color(0xFFA9D6E5), style = Stroke(width = 18f))
        val route = Path().apply {
            moveTo(w * 0.1f, h * 0.1f); cubicTo(w * 0.5f, h * 0.05f, w * 0.6f, h * 0.4f, w * 0.75f, h * 0.7f)
        }
        drawPath(route, Maroon, style = Stroke(width = 12f, cap = StrokeCap.Round))
        listOf(Offset(w * 0.35f, h * 0.14f), Offset(w * 0.62f, h * 0.3f)).forEach {
            drawCircle(Color.White, 18f, it); drawCircle(Maroon, 11f, it)
        }
        val u = Offset(w * 0.4f, h * 0.5f)
        drawCircle(BlueUnsa.copy(alpha = 0.25f), 36f, u); drawCircle(Color.White, 16f, u); drawCircle(BlueUnsa, 11f, u)
    }
}

@Composable
private fun MapView(vm: AppViewModel, onBusClick: (Int) -> Unit, onList: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        FakeMap(vm.highContrast, Modifier.fillMaxSize())

        Row(
            Modifier.align(Alignment.TopStart).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                    Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        BrandLogo(size = 14f, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(8.dp))
                MapListToggle(false, {}, onList)
            }
        }

        Column(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MapRoundButton(Icons.Filled.Add, "Acercar")
            MapRoundButton(Icons.Filled.Remove, "Alejar")
        }

        Column(Modifier.align(Alignment.BottomCenter)) {
            Surface(
                Modifier.align(Alignment.End).padding(12.dp),
                shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MyLocation, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Mi ubicación", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }
            BottomSheetPanel(vm, onBusClick)
        }
    }
}

@Composable
private fun MapRoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
        IconButton(onClick = { /* TODO zoom */ }) { Icon(icon, desc) }
    }
}

@Composable
private fun BottomSheetPanel(vm: AppViewModel, onBusClick: (Int) -> Unit) {
    val next = MockData.buses.first()
    val route = MockData.route(next.routeId)
    val other = MockData.buses[1]
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).width(36.dp).height(4.dp)
                    .clip(CircleShape).background(MaterialTheme.colorScheme.outline)
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(AmberBg),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Star, null, tint = AmberFg, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("PARADERO FAVORITO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(vm.favoriteStop, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(7.dp).clip(CircleShape).background(GreenFg))
                Spacer(Modifier.width(4.dp))
                Text("EN VIVO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GreenFg)
            }
            Spacer(Modifier.height(10.dp))
            AppCard(onClick = { onBusClick(next.routeId) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BusBadge(next.routeId, route.color)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PRÓXIMO BUS · RUTA ${next.routeId}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Llega en ${next.minutes} min", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OccupancyChip(next.occupancy)
                            Spacer(Modifier.width(8.dp))
                            Text("a ${next.stopsAway} paraderos", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.Filled.ChevronRight, null)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("También pasa:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).border(1.dp, OrangeRoute, RoundedCornerShape(50))
                        .clickable { onBusClick(other.routeId) }.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BusBadge(other.routeId, OrangeRoute, size = 20.dp)
                    Text("  •••  ", color = OrangeRoute, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            AppCard(contentPadding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Actualizaciones activas", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Ubicación cada 15 segundos", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = vm.liveUpdates, onCheckedChange = { vm.liveUpdates = it })
                }
            }
        }
    }
}

@Composable
private fun ListView(vm: AppViewModel, onBusClick: (Int) -> Unit, onMap: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Buses cerca de ti", "${vm.favoriteStop} · actualizado ahora")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MapListToggle(true, onMap, {})
            InfoBanner(
                "Vista accesible sin mapa", "Información ordenada para facilitar la lectura.",
                Icons.Filled.Check
            )
            SectionLabel("Próximas llegadas")
            MockData.buses.forEach { BusArrivalCard(it, onBusClick) }
            AppCard {
                Text("Paradero ${vm.favoriteStop}", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Sentido: campus universitario", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Próxima salida programada: 7:30", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun BusArrivalCard(bus: BusUi, onBusClick: (Int) -> Unit) {
    val route = MockData.route(bus.routeId)
    AppCard(onClick = { onBusClick(bus.routeId) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BusBadge(bus.routeId, route.color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("PRÓXIMO BUS · RUTA ${bus.routeId}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Llega en ${bus.minutes} min", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OccupancyChip(bus.occupancy)
                    Spacer(Modifier.width(8.dp))
                    Text("a ${bus.stopsAway} paraderos", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
    }
}
