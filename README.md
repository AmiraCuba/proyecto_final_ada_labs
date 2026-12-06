# BusUNSA · Android (Jetpack Compose)

Versión Android del mockup de Figma "BusUNSA · Mockup de pantallas".
Incluye las pantallas 01–14 (el panel/perfil del conductor NO está incluido).

## Cómo abrirlo
1. Android Studio (Koala o más reciente) → **File > Open** → selecciona la carpeta `BusUNSA`.
2. Espera el *Gradle Sync* (descarga Gradle 8.7 y dependencias; requiere internet).
3. Si pide JDK: usa el JDK 17 que trae Android Studio (Settings > Build > Gradle > Gradle JDK).
4. Ejecuta en un emulador o celular (minSdk 26 / Android 8.0).

Login de prueba: cualquier correo que termine en `@unsa.edu.pe` (ej. `2023123@unsa.edu.pe`).

## Pantallas → archivos
| Figma | Archivo |
|---|---|
| 01 Splash | `ui/screens/SplashScreen.kt` |
| 02-03 Inicio de sesión (+error) | `ui/screens/LoginScreen.kt` |
| 04 Mapa en vivo / 05 Vista en lista | `ui/screens/MapScreen.kt` |
| 06 Detalle del bus | `ui/screens/BusDetailScreen.kt` |
| 07 Rutas | `ui/screens/RoutesScreen.kt` |
| 08 Detalle de ruta | `ui/screens/RouteDetailScreen.kt` |
| 09 Avisos | `ui/screens/AlertsScreen.kt` |
| 10 Detalle del aviso | `ui/screens/AlertDetailScreen.kt` |
| 11-12 Perfil + cerrar sesión | `ui/screens/ProfileScreen.kt` |
| 13 Accesibilidad | `ui/screens/AccessibilityScreen.kt` |
| 14 Ayuda | `ui/screens/HelpScreen.kt` |

## Otras piezas
- `ui/navigation/AppNav.kt`: rutas y barra inferior (Mapa, Rutas, Avisos, Perfil).
- `ui/components/Components.kt`: tarjetas, chips de aforo, botones, banners, logo.
- `ui/theme/`: colores (guinda, azul UNSA, naranja ruta 2) y tema claro/oscuro/alto contraste.
- `ui/AppViewModel.kt`: sesión, ajustes de accesibilidad, avisos leídos, ruta favorita.
- `data/MockData.kt`: datos de ejemplo (rutas, buses, avisos). Reemplazar por API/Firebase.

## Pendiente / siguientes pasos
- **Mapa real**: ahora es un mapa dibujado con Canvas (`FakeMap`). Para Google Maps agrega
  `com.google.maps.android:maps-compose` + `play-services-maps`, una API key en el Manifest
  y reemplaza `FakeMap` en `MapScreen.kt`.
- Vibración y voz real (Vibrator / TextToSpeech) y notificaciones push.
- Guardar ajustes con DataStore para que persistan al cerrar la app.
- Mover los textos a `strings.xml` si quieres soporte de varios idiomas.

## Datos y rutas
- Formato de datos compartido (simulador ↔ Firebase ↔ app): [docs/CONTRATO_JSON.md](docs/CONTRATO_JSON.md)
- Rutas (GeoJSON, una por ruta y sentido): `rutas/` para el simulador en Python, y una copia en `app/src/main/assets/rutas/` para la app.
- Acceso a datos: `data/repo/BusRepository.kt` (`FirebaseBusRepository` y `MockBusRepository`, plan B sin internet).
