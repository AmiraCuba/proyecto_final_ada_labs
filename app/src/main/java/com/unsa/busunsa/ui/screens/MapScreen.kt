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
import com.unsa.busunsa.data.CargadorGrafo
import com.unsa.busunsa.domain.grafo.rutaOptimizada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

/** Una ruta optimizada lista para dibujar: puntos del camino de Dijkstra y su resumen. */
private class LineaOptima(val rutaId: Int, val esIda: Boolean, val puntos: List<GeoPoint>, val titulo: String, val resumen: String)

private const val ID_OPTIMA = "ruta_optimizada"
private val VERDE_OPTIMA = android.graphics.Color.parseColor("#16A34A")

/**
 * Corre Dijkstra entre paraderos consecutivos de los 4 recorridos (igual que en
 * RouteDetailScreen) y convierte los nodos del camino en coordenadas.
 * Se llama fuera del hilo principal porque el grafo tiene miles de nodos.
 */
private fun calcularLineasOptimas(context: Context): List<LineaOptima> {
    val datos = CargadorGrafo.desdeAssets(context)
    return datos.recorridos.map { r ->
        val opt = rutaOptimizada(datos.grafo, r)
        val puntos = opt.camino.mapNotNull { datos.grafo.nodo(it) }.map { GeoPoint(it.lat, it.lon) }
        val sentido = if (r.esIda) "hacia la UNSA" else "desde la UNSA"
        LineaOptima(
            r.rutaId, r.esIda, puntos,
            "Optimizada (Dijkstra) · Ruta ${r.rutaId} · ${r.nombre} · $sentido",
            "Actual %.2f km → optimizada %.2f km · ahorro %.2f km (%.1f %%)".format(
                opt.actualM / 1000, opt.optimoM / 1000, opt.ahorroM / 1000, opt.ahorroPorcentaje)
        )
    }
}

private fun crearPolyline(mapa: MapView, l: LineaOptima) = Polyline(mapa).apply {
    id = ID_OPTIMA
    setPoints(l.puntos)
    title = l.titulo
    snippet = l.resumen
    outlinePaint.color = VERDE_OPTIMA
    outlinePaint.strokeWidth = 7f
    outlinePaint.strokeCap = Paint.Cap.ROUND
    if (!l.esIda) outlinePaint.pathEffect = DashPathEffect(floatArrayOf(20f, 14f), 0f)
}

@Composable
private fun VistaMapa(vm: AppViewModel, onBusClick: (Int) -> Unit, onList: () -> Unit) {
    val mapa = rememberMapaOsm()
    val context = LocalContext.current
    var verOptima by rememberSaveable { mutableStateOf(false) }
    var lineasOptimas by remember { mutableStateOf<List<Polyline>?>(null) }
    var calculando by remember { mutableStateOf(false) }
    var errorOptima by remember { mutableStateOf(false) }
    LaunchedEffect(verOptima) {
        if (verOptima && lineasOptimas == null && !calculando) {
            calculando = true
            val lineas = withContext(Dispatchers.Default) { runCatching { calcularLineasOptimas(context) }.getOrNull() }
            errorOptima = lineas == null
            lineasOptimas = lineas?.filter { it.puntos.size >= 2 }?.map { crearPolyline(mapa, it) }
            calculando = false
        }
        // Se dibujan encima de los recorridos actuales (al final de la lista de overlays)
        lineasOptimas?.forEach { l ->
            mapa.overlays.remove(l)
            if (verOptima) mapa.overlays.add(l)
        }
        mapa.invalidate()
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapa },
            modifier = Modifier.fillMaxSize(),
            update = {
                // Modo oscuro: se invierten los colores de los mosaicos
                it.overlayManager.tilesOverlay.setColorFilter(if (vm.darkMode) TilesOverlay.INVERT_COLORS else null)
                // Alto contraste: líneas más gruesas
                it.overlays.filterIsInstance<Polyline>().forEach { l ->
                    if (l.id == ID_OPTIMA) l.outlinePaint.strokeWidth = if (vm.highContrast) 11f else 7f
                    else l.outlinePaint.strokeWidth = if (vm.highContrast) 16f else 10f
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
                Spacer(Modifier.height(8.dp))
                BotonRutaOptima(verOptima, calculando, errorOptima) { verOptima = !verOptima }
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

/** Activa o apaga la ruta optimizada de Dijkstra sobre el mapa. */
@Composable
private fun BotonRutaOptima(activo: Boolean, calculando: Boolean, error: Boolean, onClick: () -> Unit) {
    val verde = Color(VERDE_OPTIMA)
    val shape = RoundedCornerShape(12.dp)
    Surface(
        Modifier.clip(shape).clickable(enabled = !calculando, onClick = onClick),
        shape = shape, shadowElevation = 3.dp,
        color = if (activo) verde else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, verde)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (calculando) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = if (activo) Color.White else verde)
                } else {
                    Icon(Icons.Filled.Route, null, Modifier.size(16.dp), tint = if (activo) Color.White else verde)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        calculando -> "Calculando Dijkstra…"
                        activo -> "Ocultar ruta optimizada"
                        else -> "Ver ruta optimizada"
                    },
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (activo) Color.White else verde
                )
            }
            if (activo && !calculando) {
                Text(
                    if (error) "No se pudo cargar grafo.json" else "Verde = Dijkstra · toca una línea para ver el ahorro",
                    fontSize = 11.sp, color = Color.White
                )
            }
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
