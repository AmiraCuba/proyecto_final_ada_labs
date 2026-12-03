package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.AmberFg

@Composable
fun BusDetailScreen(routeId: Int, vm: AppViewModel, onBack: () -> Unit, onBackToMap: () -> Unit) {
    val route = MockData.route(routeId)
    val bus = MockData.busOfRoute(routeId)
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Ruta $routeId · ${route.name}", "${bus.code} · actualizado hace 10 s", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta azul de llegada
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BusBadge(routeId, route.color, size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("LLEGA A ${vm.favoriteStop.uppercase()} EN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                    Text("${bus.minutes} min", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            // Aforo
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("AFORO INFORMADO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        OccupancyChip(bus.occupancy)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ESTADO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Pill(route.status, Icons.Filled.DirectionsBus, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { bus.occupancyPct / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = AmberFg
                )
                Spacer(Modifier.height(6.dp))
                Text("Ocupación aproximada: ${bus.occupancyPct} %", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Recorrido
            AppCard {
                Text("Tu recorrido", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                RecorridoRow(Icons.Filled.DirectionsBus, "El bus está en Av. Ejército", "A 2 paraderos de ti", false)
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                RecorridoRow(Icons.Filled.Star, "Subes en ${vm.favoriteStop}", "Llegada estimada: 7:35", true)
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                RecorridoRow(Icons.Filled.Place, "Bajas en Terminal UNSA", "Llegada estimada: 7:43", false)
            }
        }
        Box(Modifier.padding(16.dp)) {
            PrimaryButton("Volver al mapa", onBackToMap, icon = Icons.Filled.Map)
        }
    }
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
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
