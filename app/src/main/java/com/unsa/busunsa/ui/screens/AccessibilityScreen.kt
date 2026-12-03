package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*

private val sizes = listOf("Pequeño" to 0.85f, "Normal" to 1f, "Grande" to 1.2f, "Muy grande" to 1.4f)

@Composable
fun AccessibilityScreen(vm: AppViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Accesibilidad", "Personaliza la app para ti", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TextFields, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tamaño del texto", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                sizes.chunked(2).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (label, scale) ->
                            val selected = vm.textScale == scale
                            val shape = RoundedCornerShape(10.dp)
                            Row(
                                Modifier.weight(1f).clip(shape)
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, shape)
                                    .clickable { vm.textScale = scale }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                RadioButton(selected = selected, onClick = { vm.textScale = scale })
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)
                ) {
                    Text("VISTA PREVIA", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Tu bus llega en 7 min", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Ruta 1 · Casi lleno", fontSize = 12.sp)
                }
            }
            SwitchRow("Alto contraste", "Bordes y mapa más definidos", vm.highContrast) { vm.highContrast = it }
            SwitchRow("Modo oscuro", "Reduce el brillo de la pantalla", vm.darkMode) { vm.darkMode = it }
            SwitchRow("Vibración por evento", "Patrones distintos para cada aviso", vm.vibration) { vm.vibration = it }
            SwitchRow("Aviso por voz", "Lee las llegadas importantes", vm.voice) { vm.voice = it }
            InfoBanner("Todos los cambios se guardan automáticamente.", null, Icons.Filled.Check)
        }
    }
}
