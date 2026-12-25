"""Gera reforges.txt, essencias.txt e as partes P e A de melhorias.txt, e troca relíquias e Enigma Souls em lugares.json.
Só usa fontes que combinam com a GPL-3.0. Uso: python -I -X utf8 ferramentas/aberto.py PASTA
A PASTA tem: neu/constants e neu/items (NotEnoughUpdates-REPO, MIT), SPIDER_DEN.json e EnigmaSouls.json (SkyHanni-REPO, MIT)
e itens.json (https://api.hypixel.net/v2/resources/skyblock/items, a lista oficial)."""
import json, math, pathlib, re, sys

folder = pathlib.Path(sys.argv[1])
root = pathlib.Path(__file__).resolve().parent.parent
data = root / "src/main/resources/assets/paivapack/dados"
load = lambda name: json.loads((folder / name).read_text(encoding="utf-8"))
write = lambda name, lines: (data / name).write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
plain = lambda text: re.sub(r"§.|%%[a-z_]+%%", "", text)
short = lambda n: ("%.4f" % n).rstrip("0").rstrip(".")
RARITY = ["COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE"]

# Lugares: o ponto do mapa do SkyHanni fica ao lado da relíquia; o mod acha o bloco dela por perto
at = lambda text: [int(float(n)) for n in text.split(":")]
places = json.loads((data / "lugares.json").read_text(encoding="utf-8"))
places["reliquias"] = [at(n["Position"]) for n in load("SPIDER_DEN.json").values() if "SPIDER_RELIC" in (n.get("Tags") or [])]
places["enigma"] = [at(soul["position"]) for area in load("EnigmaSouls.json")["areas"].values() for soul in area]
places["_credito"] = "Almas: NotEnoughUpdates-REPO (MIT). Espelho: TylertheTurtled, no Skyblocker (LGPL-3.0). Relíquias e Enigma Souls: SkyHanni-REPO (MIT)."
assert len(places["reliquias"]) == 28 and len(places["enigma"]) == 52
(data / "lugares.json").write_text(json.dumps(places, ensure_ascii=False, separators=(",", ":")), encoding="utf-8", newline="\n")

# Reforges do ferreiro
STATS = {"strength": "str", "crit_chance": "cc", "crit_damage": "cd", "defense": "def", "health": "hp", "intelligence": "int", "speed": "spd",
         "attack_speed": "bas", "mining_fortune": "mnf", "mining_speed": "mns"}
GROUPS = {"SWORD/ROD": "SWORD", "FARMING_TOOL": "HOE"}
rows = []
for name, r in load("neu/constants/reforges.json").items():
    each = {}
    for i, rarity in enumerate(RARITY):
        for stat, value in r["reforgeStats"].get(rarity, {}).items(): each.setdefault(STATS.get(stat, stat), [0] * 7)[i] = value
    rows.append("\t".join([GROUPS.get(r["itemTypes"], r["itemTypes"]), name] + [k + "=" + "/".join(map(short, v)) for k, v in sorted(each.items())]))
write("reforges.txt", sorted(rows))

# Poderes do Maxwell: a pedra diz quanto dá com 250 de Accessory Power, e a conta do jogo é conhecida
LORE = {"Health": "hp", "Defense": "def", "Strength": "str", "Crit Chance": "cc", "Crit Damage": "cd", "Intelligence": "int", "Ability Damage": "ad"}
STARTER = {"Fortuitous": 0, "Pretty": 0, "Protected": 0, "Simple": 0, "Warrior": 0, "Commando": 15, "Disciplined": 15, "Inspired": 15, "Ominous": 15, "Prepared": 15}
powers = [f"P\t{name}\t-\t{combat}\t\t" for name, combat in STARTER.items()]  # sem fonte aberta para os números: só o nome
for file in sorted((folder / "neu/items").glob("*.json")):
    item = json.loads(file.read_text(encoding="utf-8"))
    lore = [plain(line) for line in item.get("lore", [])]
    start = next((i for i, line in enumerate(lore) if re.fullmatch(r"At \d+ Accessory Power:", line)), None)
    name = re.search(r"unlock the (.+?) power\.", " ".join(lore))
    if start is None or not name: continue
    amount = int(lore[start].split()[1])
    scale = 29.97 * math.log(1 + 0.0019 * amount) ** 1.2
    each, bonus, now = {}, {}, 0
    for line in lore[start + 1:]:
        if line.startswith("Unique Power Bonus"): now = 1
        m = re.fullmatch(r"([+-][\d.,]+)\W*? ?([A-Z][A-Za-z ]+)", re.sub("[\ue000-\uf8ff]", "", line))
        if not m or m[2] not in LORE: continue
        value = float(m[1].replace(",", ""))
        if now: bonus[LORE[m[2]]] = short(value)
        else:
            base = value / scale  # a pedra arredonda em duas casas
            each[LORE[m[2]]] = short(round(base, 1) if abs(base - round(base, 1)) < 0.004 else round(base, 3))
    combat = re.search(r"Combat Skill (\d+)", " ".join(lore))
    pairs = lambda d: " ".join(k + "=" + v for k, v in d.items())
    powers.append("\t".join(["P", name[1], item["internalname"], combat[1] if combat else "0", pairs(each), pairs(bonus)]))

# Armas mágicas e essências: a lista oficial do Hypixel
items = load("itens.json")["items"]
scaling = {plain(i["name"]): i["ability_damage_scaling"] for i in items if i.get("ability_damage_scaling")}
better = (data / "melhorias.txt").read_text(encoding="utf-8").splitlines()
write("melhorias.txt", powers + [line for line in better if line[:2] in ("R\t", "E\t", "G\t")] + [f"A\t{n}\t{short(v)}" for n, v in sorted(scaling.items())])
essence = {}
for i in items:
    for s in i.get("salvages") or []:
        if s["type"] == "ESSENCE": essence.setdefault(plain(i["name"]), (s["essence_type"], s["amount"]))
# Regras do jogo que a lista oficial não traz: 5 por parte da armadura de dragão (Superior 10, Holy 10 a mais) e o dobro por raridade nos shards do Safari
for dragon in ("Young", "Old", "Strong", "Wise", "Unstable", "Protector", "Superior", "Holy"):
    for piece, parts in (("Helmet", 5), ("Chestplate", 8), ("Leggings", 7), ("Boots", 4)):
        essence.setdefault(f"{dragon} Dragon {piece}", ("DRAGON", parts * (10 if dragon == "Superior" else 5) + (10 if dragon == "Holy" else 0)))
safari = (root / "src/main/java/com/exemplo/paivapack/core/Safari.java").read_text(encoding="utf-8").split("BIOMES")[1].split(";")[0]
critters = set(re.findall(r'"([A-Z][A-Za-z ]+)"', safari)) - {"Forest", "Cavern", "Icy", "Haunted"}
for shard in load("neu/constants/attribute_shards.json")["attributes"]:
    if shard["displayName"] in critters: essence[shard["displayName"] + " Shard"] = ("SAFARI", 2 ** RARITY.index(shard["rarity"]))
write("essencias.txt", [f"{n}\t{k}\t{a}" for n, (k, a) in sorted(essence.items())])
print({"reforges": len(rows), "poderes": len(powers), "armas": len(scaling), "essências": len(essence)})
