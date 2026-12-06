# Simulador de GPS · BusUNSA

Recorre una ruta de `rutas/` y publica la posición del bus en Firebase cada 5 s, con el formato de [docs/CONTRATO_JSON.md](../docs/CONTRATO_JSON.md).

## Preparación (una sola vez)
1. Python 3.9 o más reciente.
2. `pip install -r simulador/requirements.txt`
3. Poner la clave de la cuenta de servicio en `simulador/serviceAccount.json` (**no se sube a GitHub**; cada integrante genera la suya en Firebase → Configuración del proyecto → Cuentas de servicio).

## Uso (desde la raíz del repo)
```bash
# Salida de la mañana de Cono Norte, en tiempo real
python simulador/simulador.py --ruta cono_norte --sentido hacia_unsa

# Regreso de Cono Sur, 10 veces más rápido (para la demo)
python simulador/simulador.py --ruta cono_sur --sentido desde_unsa --acelerar 10

# Probar sin Firebase (solo imprime)
python simulador/simulador.py --ruta cono_norte --sentido hacia_unsa --sin-firebase
```
Para dos buses a la vez, abrir dos terminales (uno con `--ruta cono_norte`, otro con `--ruta cono_sur`).
Ctrl+C detiene el bus y lo marca `enServicio: false`.

## Opciones
| Opción | Por defecto | Para qué |
|---|---|---|
| `--bus` | `bus08` (norte) / `bus12` (sur) | Id del bus en Firebase |
| `--intervalo` | 5 | Segundos reales entre envíos |
| `--acelerar` | 1 | Factor de tiempo |
| `--vel-min` / `--vel-max` | 15 / 30 | Rango de velocidad en km/h |
| `--prob-error` | 0.10 | Proporción de lecturas con `accuracy` > 50 m (prueba RF07) |
| `--capacidad` | 45 | Asientos del bus |
| `--semilla` | — | Repetir exactamente la misma simulación |

## Qué simula
- Velocidad variable que cambia poco a poco, como en el tráfico.
- Paradas de 20 a 45 s en cada paradero; suben estudiantes (más en los 3 puntos del campus).
- Ruido GPS proporcional a la precisión, y 1 de cada 10 lecturas mala.

## Registros
Cada corrida guarda un CSV en `simulador/logs/` con todas las posiciones y la hora real de **llegada a cada paradero**. Sirve para comparar el ETA que calcula la app con la llegada real (Tabla III del artículo).
