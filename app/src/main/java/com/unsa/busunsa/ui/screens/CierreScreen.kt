package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.domain.grafo.EscenarioCierre
import com.unsa.busunsa.domain.grafo.GrafoParaderos
import java.util.Locale

private fun fmt(min: Double?): String =
    if (min == null) "sin ruta" else String.format(Locale.US, "%.1f min", min)

/** Contenido de la pestana Cierres*/
@Composable
fun CierreContenido(escenario: EscenarioCierre = GrafoParaderos.escenario) {
    val tramos = escenario.tramos
    if (tramos.isEmpty()) {
        Text("No hay tramos para simular", Modifier.padding(16.dp))
        return
    }
    // por defecto el tramo que llega al Puente Grau
    var sel by rememberSaveable { mutableIntStateOf(escenario.indiceTramoHacia("Puente Grau")) }
    val idx = sel.coerceIn(0, tramos.lastIndex)
    val resultado = remember(escenario, idx) { escenario.simular(idx) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Elige el tramo a cerrar", fontWeight = FontWeight.SemiBold)
        tramos.forEachIndexed { i, (p, q) ->
            Row(
                Modifier.fillMaxWidth().clickable { sel = i },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = idx == i, onClick = { sel = i })
                Text("${p.nombre} → ${q.nombre}", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(8.dp))
        if (resultado == null) {
            Text("No hay camino entre esos paraderos", fontSize = 13.sp)
            return@Column
        }
        val peores = resultado.cambios.sortedByDescending { it.incrementoSeg }.take(15)
        Text(
            "Cambios en los tiempos: ${resultado.cambios.size} pares (se muestran los 15 peores)",
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp
        )
        Row(Modifier.fillMaxWidth()) {
            Text("Recorrido", Modifier.weight(2f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Antes", Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Después", Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
        if (peores.isEmpty()) Text("Este cierre no cambia ningún tiempo", fontSize = 13.sp)
        peores.forEach { c ->
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "${escenario.nombreDeNodo(c.desde)} → ${escenario.nombreDeNodo(c.hasta)}",
                    Modifier.weight(2f), fontSize = 12.sp
                )
                Text(fmt(c.antesMin), Modifier.weight(1f), fontSize = 12.sp)
                Text(fmt(c.despuesMin), Modifier.weight(1f), fontSize = 12.sp)
            }
            HorizontalDivider()
        }
    }
}