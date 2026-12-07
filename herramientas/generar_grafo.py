"""Genera app/src/main/assets/grafo.json a partir de los GeoJSON de rutas/.

Dos modos:

  python herramientas/generar_grafo.py --modo osm
      Red de calles real de OpenStreetMap (necesita internet y
      `pip install osmnx`). Es el modo para los resultados finales:
      Dijkstra tiene calles alternativas entre paraderos.

  python herramientas/generar_grafo.py --modo geojson
      Sin internet. El grafo es la unión de los 4 recorridos (los puntos
      a menos de 12 m se unen en un solo nodo). Sirve para probar la app,
      pero hay pocas alternativas, así que la ruta optimizada casi no
      cambia respecto a la actual.

Formato de salida (lo lee data/CargadorGrafo.kt):
{
  "modo": "osm" | "geojson",
  "nodos":   [{"id": 0, "lat": -16.4, "lon": -71.5}, ...],
  "aristas": [{"a": 0, "b": 1, "m": 120.5, "s": 17.3}, ...],   # dirigidas
  "rutas": [{
      "rutaId": 2, "nombre": "Cono Sur", "sentido": "hacia_unsa",
      "salidas": ["06:00"],
      "paraderos": [{"nombre": "...", "lat": .., "lon": .., "nodo": 12}, ...],
      "actualM": [850.2, ...]     # metros del recorrido actual entre paraderos consecutivos
  }, ...]
}
"""
import argparse
import json
from math import asin, cos, radians, sin, sqrt
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
VEL_BUS_KMH = 25.0      # velocidad media supuesta del bus (modo geojson)
RADIO_UNION_M = 12.0    # puntos más cercanos que esto se unen (modo geojson)


def haversine(lon1, lat1, lon2, lat2):
    lon1, lat1, lon2, lat2 = map(radians, [lon1, lat1, lon2, lat2])
    h = sin((lat2 - lat1) / 2) ** 2 + cos(lat1) * cos(lat2) * sin((lon2 - lon1) / 2) ** 2
    return 2 * 6371000 * asin(sqrt(h))


def leer_rutas(carpeta):
    rutas = []
    for archivo in sorted(Path(carpeta).glob("*.geojson")):
        feats = json.load(open(archivo, encoding="utf-8"))["features"]
        rec = next(f for f in feats if f["properties"]["tipo"] == "recorrido")
        linea = []
        for c in rec["geometry"]["coordinates"]:
            c = (float(c[0]), float(c[1]))
            if not linea or c != linea[-1]:
                linea.append(c)
        pars = sorted((f for f in feats if f["properties"]["tipo"] == "paradero"),
                      key=lambda f: f["properties"]["orden"])
        p = rec["properties"]
        rutas.append({
            "rutaId": p["rutaId"], "nombre": p["nombre"], "sentido": p["sentido"],
            "salidas": p.get("salidas", []), "linea": linea,
            "paraderos": [{"nombre": f["properties"]["nombre"],
                           "lon": f["geometry"]["coordinates"][0],
                           "lat": f["geometry"]["coordinates"][1]} for f in pars],
        })
    return rutas


def anclar(linea, paraderos):
    """Vértice de la línea para cada paradero, sin retroceder (programación dinámica)."""
    m = len(linea)
    dist = [[haversine(p["lon"], p["lat"], v[0], v[1]) for v in linea] for p in paraderos]
    costo, atras = [dist[0][:]], [[0] * m]
    for i in range(1, len(paraderos)):
        fila, padre, mejor, arg = [], [], float("inf"), 0
        for k in range(m):
            if costo[-1][k] < mejor:
                mejor, arg = costo[-1][k], k
            fila.append(mejor + dist[i][k])
            padre.append(arg)
        costo.append(fila)
        atras.append(padre)
    k = min(range(m), key=lambda j: costo[-1][j])
    idx = [k]
    for i in range(len(paraderos) - 1, 0, -1):
        k = atras[i][k]
        idx.append(k)
    return idx[::-1]


def metros_actuales(linea, idx):
    out = []
    for a, b in zip(idx, idx[1:]):
        out.append(round(sum(haversine(*linea[j], *linea[j + 1]) for j in range(a, b)), 1))
    return out


def grafo_geojson(rutas):
    nodos, id_de = [], {}

    def nodo(c):
        if c in id_de:
            return id_de[c]
        for n in nodos:
            if haversine(c[0], c[1], n["lon"], n["lat"]) < RADIO_UNION_M:
                id_de[c] = n["id"]
                return n["id"]
        nid = len(nodos)
        nodos.append({"id": nid, "lat": c[1], "lon": c[0]})
        id_de[c] = nid
        return nid

    aristas = {}
    vel = VEL_BUS_KMH / 3.6
    for r in rutas:
        ids = [nodo(c) for c in r["linea"]]
        for a, b in zip(ids, ids[1:]):
            if a == b:
                continue
            m = haversine(nodos[a]["lon"], nodos[a]["lat"], nodos[b]["lon"], nodos[b]["lat"])
            if (a, b) not in aristas or m < aristas[(a, b)]:
                aristas[(a, b)] = m
        idx = anclar(r["linea"], r["paraderos"])
        for p, k in zip(r["paraderos"], idx):
            p["nodo"] = ids[k]
    lista = [{"a": a, "b": b, "m": round(m, 1), "s": round(m / vel, 1)} for (a, b), m in aristas.items()]
    return nodos, lista


def grafo_osm(rutas):
    import osmnx as ox
    lons = [c[0] for r in rutas for c in r["linea"]]
    lats = [c[1] for r in rutas for c in r["linea"]]
    margen = 0.01
    G = ox.graph_from_bbox(bbox=(min(lons) - margen, min(lats) - margen,
                                 max(lons) + margen, max(lats) + margen),
                           network_type="drive")       # osmnx >= 2.0: (oeste, sur, este, norte)
    G = ox.add_edge_speeds(G)
    G = ox.add_edge_travel_times(G)
    renum = {osm: i for i, osm in enumerate(G.nodes)}
    nodos = [{"id": renum[n], "lat": d["y"], "lon": d["x"]} for n, d in G.nodes(data=True)]
    mejor = {}
    for u, v, d in G.edges(data=True):          # osmnx ya respeta los sentidos únicos
        k = (renum[u], renum[v])
        if k not in mejor or d["length"] < mejor[k][0]:
            mejor[k] = (d["length"], d["travel_time"])
    aristas = [{"a": a, "b": b, "m": round(m, 1), "s": round(s, 1)} for (a, b), (m, s) in mejor.items()]
    import networkx as nx
    for r in rutas:
        # El recorrido actual también se mide SOBRE LAS CALLES: cada vértice del trazo
        # se ancla a su nodo más cercano y se une con el siguiente por el camino más
        # corto. Así "actual" y "óptimo" se miden en la misma red y la comparación es
        # justa (el óptimo nunca puede ser mayor que el actual).
        linea = r["linea"]
        vn = ox.distance.nearest_nodes(G, [c[0] for c in linea], [c[1] for c in linea])
        idx = anclar(linea, r["paraderos"])
        for p, k in zip(r["paraderos"], idx):
            p["nodo"] = renum[vn[k]]          # el paradero usa el mismo nodo que el trazo
        tramo = []
        for j in range(len(linea) - 1):
            a, b = vn[j], vn[j + 1]
            if a == b:
                tramo.append(0.0)
                continue
            try:
                tramo.append(nx.shortest_path_length(G, a, b, weight="length"))
            except nx.NetworkXNoPath:
                tramo.append(haversine(*linea[j], *linea[j + 1]))
        r["actualM"] = [round(sum(tramo[idx[i]:idx[i + 1]]), 1) for i in range(len(idx) - 1)]
    return nodos, aristas


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--modo", choices=["osm", "geojson"], default="osm")
    ap.add_argument("--rutas", default=str(RAIZ / "rutas"))
    ap.add_argument("--salida", default=str(RAIZ / "app/src/main/assets/grafo.json"))
    args = ap.parse_args()

    rutas = leer_rutas(args.rutas)
    nodos, aristas = grafo_osm(rutas) if args.modo == "osm" else grafo_geojson(rutas)
    salida = {"modo": args.modo, "nodos": nodos, "aristas": aristas, "rutas": []}
    for r in rutas:
        idx = anclar(r["linea"], r["paraderos"])
        salida["rutas"].append({
            "rutaId": r["rutaId"], "nombre": r["nombre"], "sentido": r["sentido"],
            "salidas": r["salidas"], "paraderos": r["paraderos"],
            "actualM": r.get("actualM") or metros_actuales(r["linea"], idx),
        })
    Path(args.salida).parent.mkdir(parents=True, exist_ok=True)
    json.dump(salida, open(args.salida, "w", encoding="utf-8"), ensure_ascii=False)
    print(f"{args.salida}: {len(nodos)} nodos, {len(aristas)} aristas, {len(rutas)} recorridos")


if __name__ == "__main__":
    main()
