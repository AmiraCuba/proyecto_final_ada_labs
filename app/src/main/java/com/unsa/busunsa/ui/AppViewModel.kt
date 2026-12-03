package com.unsa.busunsa.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** Estado global de la app (sesión, ajustes de accesibilidad, avisos leídos, ruta favorita). */
class AppViewModel : ViewModel() {
    // Sesión
    var userEmail by mutableStateOf("")
    val userName = "Ana María Torres"
    val userCareer = "Ingeniería de Sistemas"

    // Ruta / paradero favorito
    var favoriteRouteId by mutableStateOf(1)
    var favoriteStop by mutableStateOf("Av. Venezuela")
    var openAtStop by mutableStateOf(true)

    // Mapa
    var liveUpdates by mutableStateOf(true)

    // Accesibilidad
    var textScale by mutableStateOf(1f)          // 0.85 / 1 / 1.2 / 1.4
    var highContrast by mutableStateOf(false)
    var darkMode by mutableStateOf(false)
    var vibration by mutableStateOf(true)
    var voice by mutableStateOf(false)

    // Avisos
    val readAlerts = mutableStateListOf<Int>()

    fun isValidEmail(email: String) =
        email.trim().lowercase().let { it.endsWith("@unsa.edu.pe") && it.length > "@unsa.edu.pe".length }

    fun signOut() {
        userEmail = ""
        readAlerts.clear()
    }
}
