"""Monta servidor/dados/tabelas.json: níveis, marcos, bestiário, coelhos e museu.

Uso: python ferramentas/servidor.py <constants do NotEnoughUpdates-REPO> <skills e collections de api.hypixel.net/v2/resources/skyblock>
O NEU-REPO é MIT (Moulberry); os dois arquivos do Hypixel são públicos e não pedem chave.
"""
import json
import re
import sys
from pathlib import Path

neu, hypixel = map(Path, sys.argv[1:3])
read = lambda folder, name: json.loads((folder / f'{name}.json').read_text(encoding='utf8'))
levels, pets, best, museum = (read(neu, n) for n in ('leveling', 'pets', 'bestiary', 'museum'))
garden, rabbits, misc = read(neu, 'garden'), read(neu, 'hoppity')['hoppity'], read(neu, 'misc')
plain = lambda name: re.sub('§.', '', name)


def totals(steps):
    out, now = [], 0
    for s in steps:
        now += s
        out.append(now)
    return out


def families(group):
    """Um lugar do bestiário; os que têm subdivisão viram um lugar só."""
    if group.get('hasSubcategories'):
        return [m for v in group.values() if isinstance(v, dict) and 'mobs' in v for m in v['mobs']]
    return group.get('mobs', [])


def bracket(m):
    kind = best['bracketSets'][m['bracketSet']] if m.get('bracketSet') else best['brackets']
    steps = [n for n in kind[str(m['bracket'])] if n <= m['cap']]
    return steps if steps and steps[-1] == m['cap'] else steps + [m['cap']]


skills = read(hypixel, 'hy_skills')['skills']
bestiary = {}
for key, group in best.items():
    if key in ('brackets', 'bracketSets') or not isinstance(group, dict):
        continue
    bestiary[key] = [dict(name=re.sub(r'\W+', '_', plain(m['name']).lower().replace("'", '')).strip('_'), mobs=m['mobs'], steps=bracket(m)) for m in families(group)]

parts = {}
for kind, ids in museum['items'].items():
    parts[kind] = {i: museum['sets_to_items'].get(i, []) for i in ids}

table = dict(
    skills={k.lower(): [round(s['totalExpRequired']) for s in v['levels']] for k, v in skills.items()},
    slayers=levels['slayer_xp'], catacombs=totals(levels['catacombs']), hotm=totals(levels['HOTM']), hotf=totals(levels['HOTF']),
    garden=totals(garden['garden_exp']), crops={k: totals(v) for k, v in garden['crop_milestones'].items()},
    pets=dict(offsets=pets['pet_rarity_offset'], steps=pets['pet_levels'], own=pets['custom_pet_leveling']),
    collections={i: [t['amountRequired'] for t in c['tiers']] for g in read(hypixel, 'hy_collections')['collections'].values() for i, c in g['items'].items()},
    minions=misc['minions'], rabbits={name: tier for tier, v in rabbits['rarities'].items() for name in v['rabbits']},
    souls=read(neu, 'fairy_souls')['Max Souls'], bestiary=bestiary,
    museum=dict(items=parts, better=museum['children'], alias=museum['mapped_ids'], max=museum['max_values']))
out = Path(__file__).parent.parent / 'servidor/dados/tabelas.json'
out.write_text(json.dumps(table, ensure_ascii=False, separators=(',', ':')) + '\n', encoding='utf8', newline='\n')
print(out.stat().st_size, 'bytes;', sum(map(len, bestiary.values())), 'famílias;', {k: len(v) for k, v in table['skills'].items()})
