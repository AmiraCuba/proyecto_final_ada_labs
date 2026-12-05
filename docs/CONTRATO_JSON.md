# Contrato de datos · BusUNSA

Este documento fija **la forma exacta de los datos** que comparten:

- el **simulador en Python**, que escribe en Firebase,
- **Firebase Realtime Database**, que guarda y sincroniza,
- la **app Android**, que lee.

> Regla: si alguien necesita cambiar un campo, lo cambia **aquí primero** y avisa a los otros dos. Lo que no está en este documento no existe.

---

## 1. Estructura en Firebase Realtime Database

```json
{
  "buses": {
    "bus08": {
      "rutaId": 1,
      "lat": -16.3989,
      "lng": -71.5369,
      "accuracy": 12.0,
      "velocidad": 22.5,
      "sentido": "ida",
      "ingresos": 34,
      "capacidad": 45,
      "enServicio": true,
      "timestamp": 1764900000000
    },
    "bus12": { "...": "mismos campos" }
  }
}
```

Ruta en la base de datos: `/buses/{busId}`. El simulador **sobrescribe** el nodo completo del bus en cada envío (no se guarda historial en Firebase).

## 2. Campos de cada bus

| Campo | Tipo | Unidad / valores | Obligatorio | Descripción |
|---|---|---|---|---|
| *(clave)* `busId` | string | `bus` + 2 dígitos, ej. `bus08` | Sí | Identificador del bus. Es la clave del nodo, no un campo. |
| `rutaId` | int | `1` = Cono Norte, `2` = Cono Sur | Sí | Debe coincidir con `rutaId` del GeoJSON. |
| `lat` | double | grados decimales (WGS84) | Sí | Latitud. En Arequipa ≈ −16.3 a −16.5. |
| `lng` | double | grados decimales (WGS84) | Sí | Longitud. En Arequipa ≈ −71.5 a −71.6. |
| `accuracy` | double | **metros** | Sí | Precisión de la lectura GPS. La app **descarta** lecturas con `accuracy > 50` (RF07). |
| `velocidad` | double | **km/h** | Sí | Velocidad instantánea. La app calcula el promedio de las últimas 5 lecturas para el ETA. |
| `sentido` | string | `"ida"` o `"vuelta"` | Sí | `ida` = hacia la UNSA (recorre `siguiente`); `vuelta` = desde la UNSA (recorre `anterior`). |
| `ingresos` | int | conteo ≥ 0 | Sí | Personas que registraron su entrada en este recorrido. **Solo el número**, sin identidad (RNF05). |
| `capacidad` | int | asientos > 0 | Sí | Capacidad del bus. |
| `enServicio` | boolean | `true` / `false` | Sí | `false` cuando el recorrido terminó; la app oculta el bus. |
| `timestamp` | long | **milisegundos** desde 1970 (epoch, UTC) | Sí | Momento de la lectura en el simulador. Sirve para medir la latencia (RNF01 ≤ 10 s). |

### Reglas derivadas (las aplica la app, no se guardan)

- **Aforo** (RF04): `pct = ingresos / capacidad`
  - `pct < 0.60` → `Hay asientos`
  - `0.60 ≤ pct < 0.90` → `Casi lleno`
  - `pct ≥ 0.90` → `Lleno`
- **Lectura obsoleta:** si `ahora − timestamp > 60 000 ms`, la app muestra "Sin señal del bus".
- **Frecuencia de envío del simulador:** cada **5 s** (deja margen para cumplir RNF01).

## 3. Rutas y paraderos (archivos GeoJSON)

Las rutas **no** van en Firebase: son fijas y viven en archivos del repositorio.

- `rutas/cono_norte.geojson` y `rutas/cono_sur.geojson`, en la raíz del repo, para el simulador en Python.
- Una copia en `app/src/main/assets/rutas/` para la app.

Cada archivo es un `FeatureCollection` con:

1. **Un** `LineString` con `properties.tipo = "recorrido"`: el trazado que sigue el simulador y que dibuja el mapa.
2. **Varios** `Point` con `properties.tipo = "paradero"`: los nodos de la lista doblemente enlazada.

| Propiedad | En | Tipo | Ejemplo |
|---|---|---|---|
| `tipo` | ambos | string | `"recorrido"` / `"paradero"` |
| `rutaId` | ambos | int | `1` |
| `nombre` | ambos | string | `"Av. Venezuela"` |
| `color` | recorrido | string hex | `"#7A0C0F"` |
| `orden` | paradero | int (1, 2, 3…) | `4`: posición del nodo en la lista, en sentido **ida** |
| `horaProgramada` | paradero | string `H:mm` | `"7:05"` |

Las propiedades `stroke`, `stroke-width` y `marker-color` solo sirven para que geojson.io pinte la ruta; la app y el simulador las ignoran.

> ⚠️ **GeoJSON guarda las coordenadas como `[longitud, latitud]`**, al revés que osmdroid (`GeoPoint(lat, lng)`) y que este contrato (`lat`, `lng`). Conviértanlas al leer el archivo.
