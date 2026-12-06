package com.unsa.busunsa.ui.screens

import android.content.Context
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.unsa.busunsa.data.BusUi
import com.unsa.busunsa.data.CargadorGeoJson
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.data.RecorridoGeo
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.*

@Composable
fun MapScreen(vm: AppViewModel, onBusClick: (routeId: Int) -> Unit) {
    var listMode by rememberSaveable { mutableStateOf(false) }
    if (listMode) ListView(vm, onBusClick) { listMode = false }
    else VistaMapa(vm, onBusClick) { listMode = true }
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

/**
 * Mapa de OpenStreetMap (osmdroid) con las 4 rutas del GeoJSON y sus paraderos.
 * Línea continua = hacia la UNSA (mañana); punteada = desde la UNSA (regreso).
 */
@Composable
private fun rememberMapaOsm(): MapView {
    val context = LocalContext.current
    val mapa = remember {
        // osmdroid exige un user agent propio y una carpeta de caché para los mosaicos
        Configuration.getInstance().apply {
            load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
            userAgentValue = context.packageName
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(13.0)
            controller.setCenter(GeoPoint(-16.405, -71.53))     // Arequipa

            val recorridos = runCatching { CargadorGeoJson.desdeAssets(context) }.getOrDefault(emptyList())
            recorridos.forEach { dibujarRecorrido(this, it) }
            val puntos = recorridos.flatMap { r -> r.linea.map { GeoPoint(it.first, it.second) } }
            if (puntos.size >= 2) {
                addOnFirstLayoutListener { _, _, _, _, _ ->
                    zoomToBoundingBox(BoundingBox.fromGeoPoints(puntos), false, 48)
                }
            }
        }
    }
    // El MapView necesita enterarse de las pausas de la Activity
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapa) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> mapa.onResume()
                Lifecycle.Event.ON_PAUSE -> mapa.onPause()
                else -> {}
            }
        }
        lifecycle.addObserver(observador)
        onDispose {
            lifecycle.removeObserver(observador)
            mapa.onDetach()
        }
    }
    return mapa
}

private fun dibujarRecorrido(mapa: MapView, r: RecorridoGeo) {
    val color = runCatching { android.graphics.Color.parseColor(r.color) }.getOrDefault(android.graphics.Color.RED)
    val sentido = if (r.esIda) "hacia la UNSA" else "desde la UNSA"
    mapa.overlays.add(Polyline(mapa).apply {
        setPoints(r.linea.map { GeoPoint(it.first, it.second) })
        title = "Ruta ${r.rutaId} · ${r.nombre} · $sentido"
        outlinePaint.color = color
        outlinePaint.strokeWidth = 10f
        outlinePaint.strokeCap = Paint.Cap.ROUND
        if (!r.esIda) outlinePaint.pathEffect = DashPathEffect(floatArrayOf(30f, 20f), 0f)
    })
    r.paraderos.forEach { p ->
        mapa.overlays.add(Marker(mapa).apply {
            position = GeoPoint(p.lat, p.lon)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setIcon(GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(android.graphics.Color.WHITE)
                setStroke(6, color)
                setSize(30, 30)
            })
            title = "${p.orden}. ${p.nombre}"
            snippet = "Ruta ${r.rutaId} · ${r.nombre} · $sentido"
        })
    }
}

@Composable
private fun VistaMapa(vm: AppViewModel, onBusClick: (Int) -> Unit, onList: () -> Unit) {
    val mapa = rememberMapaOsm()
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapa },
            modifier = Modifier.fillMaxSize(),
            update = {
                // Modo oscuro: se invierten los colores de los mosaicos
                it.overlayManager.tilesOverlay.setColorFilter(if (vm.darkMode) TilesOverlay.INVERT_COLORS else null)
                // Alto contraste: líneas más gruesas
                it.overlays.filterIsInstance<Polyline>().forEach { l ->
                    l.outlinePaint.strokeWidth = if (vm.highContrast) 16f else 10f
                }
                it.invalidate()
            }
        )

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
            MapRoundButton(Icons.Filled.Add, "Acercar") { mapa.controller.zoomIn() }
            MapRoundButton(Icons.Filled.Remove, "Alejar") { mapa.controller.zoomOut() }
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
private fun MapRoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
        IconButton(onClick = onClick) { Icon(icon, desc) }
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
                        Text("Ubicación cada 5 segundos", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
