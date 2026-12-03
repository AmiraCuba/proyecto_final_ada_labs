package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.*

@Composable
fun ProfileScreen(
    vm: AppViewModel,
    onAccessibility: () -> Unit,
    onHelp: () -> Unit,
    onEditRoute: () -> Unit,
    onLogout: () -> Unit
) {
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val route = MockData.route(vm.favoriteRouteId)
    val initials = vm.userName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().toString() }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Perfil")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta azul del usuario
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Text(initials, fontWeight = FontWeight.Bold, color = BlueUnsa)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(vm.userName, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(vm.userEmail.ifBlank { "correo@unsa.edu.pe" }, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    Text(vm.userCareer, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                }
            }
            // Mi ruta y paradero
            AppCard {
                Text("MI RUTA Y PARADERO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BusBadge(route.id, route.color, size = 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(route.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onEditRoute) { Icon(Icons.Filled.Edit, "Editar ruta", Modifier.size(18.dp)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.StarBorder, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vm.favoriteStop, fontSize = 13.sp)
                }
            }
            SwitchRow("Abrir directo en mi paradero", "Verás tu bus al abrir la app", vm.openAtStop) { vm.openAtStop = it }

            SectionLabel("CONFIGURACIÓN")
            ClickRow(Icons.Filled.TextFields, "Accesibilidad", "Tamaño de texto, voz y vibración", onAccessibility)
            SwitchRow("Modo oscuro", null, vm.darkMode) { vm.darkMode = it }
            SwitchRow("Alto contraste en el mapa", null, vm.highContrast) { vm.highContrast = it }

            SectionLabel("AYUDA")
            ClickRow(Icons.Filled.Help, "Tutorial corto y preguntas frecuentes", "Aprende a usar BusUNSA", onHelp)
            // (El perfil del conductor no se incluye en esta versión.)

            OutlineButton(
                "Cerrar sesión", onClick = { confirmLogout = true },
                icon = Icons.AutoMirrored.Filled.Logout, color = RedFg
            )
        }
    }

    if (confirmLogout) {
        Dialog(onDismissRequest = { confirmLogout = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(RedBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = RedFg)
                }
                Spacer(Modifier.height(12.dp))
                Text("¿Cerrar sesión?", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tendrás que ingresar tu correo institucional nuevamente.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { confirmLogout = false; onLogout() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedFg, contentColor = Color.White)
                ) { Text("Sí, cerrar sesión", fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                OutlineButton("Cancelar", onClick = { confirmLogout = false })
            }
        }
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    AppCard(contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun ClickRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    AppCard(onClick = onClick, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
    }
}
