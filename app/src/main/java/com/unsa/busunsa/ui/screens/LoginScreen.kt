package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.BrandLogo
import com.unsa.busunsa.ui.components.PrimaryButton
import com.unsa.busunsa.ui.theme.Maroon
import com.unsa.busunsa.ui.theme.RedBg
import com.unsa.busunsa.ui.theme.RedFg

@Composable
fun LoginScreen(vm: AppViewModel, onLoggedIn: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(18.dp)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Cabecera guinda
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.38f).background(Maroon).padding(24.dp)
        ) {
            BrandLogo(size = 22f)
            Spacer(Modifier.height(6.dp))
            Text("Tu bus, a tiempo y sin sorpresas", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        }

        // Tarjeta de login
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 150.dp, start = 20.dp, end = 20.dp)
                .fillMaxWidth().shadow(6.dp, cardShape)
                .background(MaterialTheme.colorScheme.surface, cardShape).padding(20.dp)
        ) {
            Text("Iniciar sesión", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Solo para la comunidad UNSA", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Text("Correo institucional", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; showError = false },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("2023123@unsa.edu.pe") },
                leadingIcon = { Icon(Icons.Filled.Email, null) },
                singleLine = true,
                isError = showError,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(Modifier.height(4.dp))
            Text("Ejemplo: 2023123@unsa.edu.pe", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (showError) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().background(RedBg, RoundedCornerShape(10.dp))
                        .border(1.dp, RedFg.copy(alpha = 0.5f), RoundedCornerShape(10.dp)).padding(10.dp)
                ) {
                    Icon(Icons.Filled.Warning, null, tint = RedFg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "El correo debe terminar en @unsa.edu.pe. Ejemplo: 2023123@unsa.edu.pe",
                        color = RedFg, fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Iniciar sesión", onClick = {
                if (vm.isValidEmail(email)) {
                    vm.userEmail = email.trim()
                    onLoggedIn()
                } else showError = true
            })
        }

        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Text("Tu información está protegida", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
