"""Junta os caminhos das Dwarven Mines e dos Glacite Tunnels em um arquivo pequeno para o mod.
Dados: SkyHanni-REPO (MIT, 2022 hannibal2). Uso: python -I ferramentas/minas.py PASTA_DOS_JSON"""
import heapq, json, math, pathlib, re, sys

folder = pathlib.Path(sys.argv[1])
out = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/paivapack/dados/minas.txt"
GEMS = r"(Ruby|Amber|Sapphire|Jade|Amethyst|Topaz|Onyx|Peridot|Citrine|Aquamarine) Gemstone|Tungsten|Umber|Mithril"
GATE = 21
PEOPLE = ("Don Expresso", "Old Man Garry", "Star Cult")
nodes, links = [], []
for name in ("DWARVEN_MINES", "GLACITE_TUNNELS"):
    graph = json.loads((folder / f"{name}.json").read_text(encoding="utf-8"))
    first, ids = len(nodes), {}
    for key, v in graph.items():
        ids[key] = len(nodes)
        nodes.append({"at": tuple(int(float(p)) for p in v["Position"].split(":")), "tags": v.get("Tags") or [], "map": name,
                      "name": re.sub("§.", "", v.get("Name") or "")})
    links += [{ids[n] for n in v["Neighbours"]} for v in graph.values()]
    if first:  # os dois mapas são a mesma ilha: o corredor do portão do acampamento liga um ao outro, na mesma altura
        a, b = min(((i, j) for i in range(first) for j in range(first, len(nodes)) if nodes[i]["at"][1] == nodes[j]["at"][1]),
                   key=lambda p: math.dist(nodes[p[0]]["at"], nodes[p[1]]["at"]))
        assert math.dist(nodes[a]["at"], nodes[b]["at"]) <= GATE
        links[a].add(b), links[b].add(a)
        print("portão:", nodes[a]["at"], nodes[b]["at"])

# De cada lugar de minério, a área: a etiqueta de área mais perto andando
def area(start):
    seen, heap = set(), [(0, start)]
    while heap:
        d, i = heapq.heappop(heap)
        if i in seen: continue
        seen.add(i)
        if "area" in nodes[i]["tags"] and nodes[i]["name"] != "no_area": return nodes[i]["name"]
        for j in links[i] - seen: heapq.heappush(heap, (d + math.dist(nodes[i]["at"], nodes[j]["at"]), j))
    return ""

lines, count = [], {}
for i, n in enumerate(nodes):
    tag = ""
    if "mines_emissary" in n["tags"] and n["name"] != "King": tag = "e:" + n["name"]
    elif "grind_mobs" in n["tags"]: tag = "m:" + n["name"]
    elif "grind_ores" in n["tags"] and re.fullmatch(GEMS, n["name"]): tag = f"o:{n['name']}:{area(i)}"
    elif n["name"] in PEOPLE: tag = "n:" + n["name"]
    elif {"area", "small_area"} & set(n["tags"]) and n["name"] not in ("", "no_area"): tag = "a:" + n["name"]
    if tag: count[tag] = count.get(tag, 0) + 1
    lines.append(f"{' '.join(map(str, n['at']))}|{' '.join(map(str, sorted(links[i])))}|{tag}")
out.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
print(len(nodes), "pontos,", sum(map(len, links)), "ligações,", out.stat().st_size, "bytes")
for tag in sorted(count): print(" ", count[tag], tag)
