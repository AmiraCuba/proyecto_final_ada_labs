# BusUNSA: optimización de rutas con Dijkstra, A* y Floyd-Warshall

Proyecto final del curso **Análisis y Diseño de Algoritmos** (laboratorio 8, 2026-B), Escuela Profesional de Ingeniería de Sistemas, UNSA.
Docente: Diego Alonso Iquira Becerra.

| Integrante | Algoritmo | Parte de la app |
|---|---|---|
| Barbara Amira Cuba Guevara | Dijkstra (voraz) | Grafo, carga de datos y ruta optimizada (`RouteDetailScreen`) |
| Alejandro Jesus Mendoza Pantigoso | A* (búsqueda informada) | Mapa con osmdroid y tiempo de llegada (`MapScreen`, `BusDetailScreen`) |
| Delaney Dariana Mendoza Larico | Floyd-Warshall (programación dinámica) | Simulación de cierres (`CierreScreen`) y pruebas de rendimiento |

## Problema

La UNSA tiene dos buses de recorrido fijo, **Cono Norte** (Cerro Colorado) y **Cono Sur** (Socabaya). Cada uno hace una ida a la UNSA a las 06:00 y vueltas por la tarde y la noche, por calles distintas. No se sabe si esos recorridos son los más cortos ni cómo cambian si se cierra una vía.

Modelamos la red de calles como un **grafo dirigido y ponderado** (metros y segundos por tramo) con los paraderos de los 4 recorridos anclados a sus nodos. Sobre ese grafo:

- **Dijkstra** calcula el camino mínimo entre cada par de paraderos consecutivos. La suma es la ruta optimizada, que se compara con el recorrido actual. El orden de los paraderos se mantiene fijo: cambiarlo sería un problema del viajante (TSP), que es NP-difícil.
- **A\*** calcula el tiempo de llegada del bus a un paradero, con la heurística distancia en línea recta / velocidad máxima. Da el mismo resultado que Dijkstra explorando menos nodos.
- **Floyd-Warshall** calcula los tiempos entre todos los paraderos a partir de una matriz armada con Dijkstra, y permite simular el cierre de una calle comparando los tiempos antes y después.

## Flujo de datos

```
rutas/*.geojson + OpenStreetMap
        │  herramientas/generar_grafo.py
        ▼
app/src/main/assets/grafo.json ──CargadorGrafo──▶ Grafo (lista de adyacencia)
                                                    ├─ Dijkstra ─▶ ruta optimizada
                                                    │     └─ desdeOrigen() ─▶ matriz ─▶ Floyd-Warshall ─▶ cierres
                                                    └─ A* ─▶ tiempo de llegada (ETA)
```

## Estructura del código

| Ruta | Contenido |
|---|---|
| `app/src/main/java/com/unsa/busunsa/domain/grafo/Grafo.kt` | `Grafo` (lista de adyacencia), `Arista`, `ResultadoRuta`, recorridos y paraderos |
| `domain/grafo/Dijkstra.kt` | Dijkstra con `PriorityQueue` y `rutaOptimizada` |
| `domain/grafo/AStar.kt` | A* con heurística admisible |
| `domain/grafo/FloydWarshall.kt` | Floyd-Warshall con matriz de siguientes para reconstruir caminos |
| `domain/grafo/Cierres.kt`, `GrafoParaderos.kt` | Matriz entre paraderos y simulación de cierres |
| `domain/Ruta.kt`, `Paradero.kt`, `Bus.kt` | Lista doblemente enlazada de paraderos, bus y ETA |
| `data/CargadorGrafo.kt`, `data/CargadorGeoJson.kt` | Lectura de `grafo.json` y de los GeoJSON |
| `ui/screens/` | Pantallas en Jetpack Compose |
| `app/src/test/java/com/unsa/busunsa/` | Pruebas unitarias (P1 a P5) y de rendimiento |
| `herramientas/generar_grafo.py` | Genera `grafo.json` |
| `rutas/` | Los 4 recorridos en GeoJSON (2 buses × ida y vuelta) |
| `simulador/` | Simulador de GPS en Python que publica la posición del bus en Firebase |

## Cómo ejecutarlo

### App
1. Abrir la carpeta en Android Studio (Koala o más reciente) y esperar el *Gradle Sync*.
2. Usar **Gradle JDK 17 o 21** (Settings > Build, Execution, Deployment > Build Tools > Gradle).
3. Ejecutar en un emulador o celular con Android 8.0 o superior.
4. Login de prueba: cualquier correo que termine en `@unsa.edu.pe`.

### Pruebas
```
./gradlew test
```
- `DijkstraTest`: camino conocido, grafo dirigido, casos límite, cierre de calle y P1 (Cono Sur ida con datos reales).
- `DominioTest`: ETA, aforo, A* frente a Dijkstra, P2 a P5 y Floyd-Warshall.
- `RendimientoTest`: tiempo y memoria con grafos de 100, 500, 1 000 y 5 000 nodos. Guarda los resultados en `app/build/reports/rendimiento.csv`.

### Generar el grafo
```
pip install osmnx
python herramientas/generar_grafo.py --modo osm       # calles reales de OpenStreetMap (necesita internet)
python herramientas/generar_grafo.py --modo geojson   # sin internet: solo los 4 recorridos
```
El modo `osm` es el que da calles alternativas a Dijkstra. El modo `geojson` sirve para probar la app sin conexión.

### Simulador de GPS
Ver [simulador/README.md](simulador/README.md). El formato de datos compartido con Firebase está en [docs/CONTRATO_JSON.md](docs/CONTRATO_JSON.md).

## Complejidad

| Algoritmo | Tiempo | Espacio |
|---|---|---|
| Dijkstra | O((V + E) log V) | O(V) |
| A* | O((V + E) log V) en el peor caso | O(V) |
| Floyd-Warshall | O(p³) con p paraderos | O(p²) |

Floyd-Warshall se aplica solo a los paraderos y no a toda la red, porque con miles de nodos el término cúbico no es viable.

## Pantallas

| Pantalla | Archivo |
|---|---|
| Splash e inicio de sesión | `SplashScreen.kt`, `LoginScreen.kt` |
| Mapa en vivo con las 4 rutas (osmdroid) | `MapScreen.kt` |
| Detalle del bus y ETA con A* | `BusDetailScreen.kt` |
| Rutas y detalle de ruta con la ruta optimizada | `RoutesScreen.kt`, `RouteDetailScreen.kt` |
| Avisos y pestaña de cierres | `AlertsScreen.kt`, `CierreScreen.kt` |
| Perfil, accesibilidad y ayuda | `ProfileScreen.kt`, `AccessibilityScreen.kt`, `HelpScreen.kt` |

## Pendiente
- Pintar en el mapa la posición en vivo de cada bus.
- Vibración, voz y notificaciones push.
- Guardar ajustes con DataStore.
