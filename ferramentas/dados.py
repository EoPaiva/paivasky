"""Junta os dados de salas, rotas e criaturas em arquivos pequenos para o mod.
Uso: python -I ferramentas/dados.py PASTA_SecretRoutes PASTA_Skyblocker"""
import json, pathlib, re, sys

routes_dir, blocker = map(pathlib.Path, sys.argv[1:3])
out = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/paivapack/dados"
out.mkdir(parents=True, exist_ok=True)
load = lambda p: json.loads(p.read_text(encoding="utf-8"))
assets = routes_dir / "src/main/resources/assets/secretroutesmod"
KINDS = {"interact", "item", "bat", "exit", "exitroute", "prince", "dummy"}


def step(s):
    r = {}
    for new, old in (("path", "locations"), ("ether", "etherwarps"), ("mine", "mines"), ("use", "interacts"), ("tnt", "tnts")):
        if s.get(old): r[new] = s[old]
    pearls = [p + a for p, a in zip(s.get("enderpearls") or [], s.get("enderpearlangles") or [])]
    if pearls: r["pearl"] = pearls
    secret = s["secret"]
    assert secret["type"] in KINDS, secret
    r["type"], r["at"] = "exit" if secret["type"].startswith("exit") else secret["type"], secret["location"]
    return r


def kind(s):
    """A lista chama de alavanca tudo o que abre alguma coisa."""
    name = s["secretName"]
    if s["category"].lower() != "lever": return s["category"].lower()
    return "place" if "Place Skull" in name else "skull" if "Skull" in name else "plate" if "Plate" in name else "lever"


def group(name):
    """"4/5 - Lever" abre os secrets 4 e 5: um bit para cada número."""
    m = re.match(r"([\d/]+)\s*-", name)
    return sum({1 << int(n) for n in m[1].split("/") if n}) if m else 0


routes = {}
for name in ("fowroutes", "routes"):  # a segunda só preenche as salas que faltam na primeira
    found = {}
    for key, steps in load(routes_dir / f"{name}.json").items():
        room = key.lower().split(":")[0]
        if not isinstance(steps, list) or room == "f7boss": continue
        found.setdefault(room, []).append([step(s) for s in steps])
    for room, variants in found.items(): routes.setdefault(room, variants)

secrets = {}
for room, all_ in load(assets / "secretlocations.json").items():
    if isinstance(all_, list):
        secrets[room.lower()] = [[kind(s), s["x"], s["y"], s["z"], group(s["secretName"])] for s in all_ if s["category"].lower() in
                                 ("chest", "item", "bat", "wither", "lever", "superboom")]
rooms = [{"name": r["name"], "cores": r["cores"], "secrets": r.get("secrets", 0)} for r in load(assets / "rooms.json")]
data = {"credits": "Rotas e salas: SecretRoutes (GPL-3.0) - yourboykyle, wyannnnn, Itplays, FlameOfWar; secrets: Quantizr (GPL-3.0)",
        "rooms": rooms, "routes": routes, "secrets": secrets}
(out / "dungeon.json").write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")

java = (blocker / "src/main/java/de/hysky/skyblocker/skyblock/fishing/SeaCreature.java").read_text(encoding="utf-8")
creatures = [[json.loads(a), json.loads(b), c] for a, b, c in
             re.findall(r'\(("(?:[^"\\]|\\.)*"), ("(?:[^"\\]|\\.)*"), SkyblockItemRarity\.(\w+)', java)]
(out / "criaturas.json").write_text(json.dumps(creatures, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")

# Conferência: as rotas e a lista de secrets vêm de autores diferentes; os baús têm de cair no mesmo bloco
same = total = 0
for room, variants in routes.items():
    chests = {tuple(s[1:4]) for s in secrets.get(room, []) if s[0] in ("chest", "wither")}
    for s in (s for v in variants for s in v if s["type"] == "interact"):
        total += 1
        same += tuple(s["at"]) in chests
with_secrets = {r["name"].lower() for r in rooms if r["secrets"]}
print(f"{len(rooms)} salas, {len(routes)} com rota, baús iguais nas duas fontes: {same}/{total}, {len(creatures)} criaturas")
print("sem rota, com lista de secrets:", sorted((with_secrets - set(routes)) & set(secrets)))
print("sem nada:", sorted(with_secrets - set(routes) - set(secrets)))
