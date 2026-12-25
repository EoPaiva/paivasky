"""Gera as partes R, E e G de melhorias.txt: pedras, estrelas e gemas. Uso: python -I -X utf8 melhorias.py <neurepo> <saida>
Fonte: NotEnoughUpdates-REPO (MIT). Os poderes e as armas mágicas entram depois, com aberto.py."""
import json, re, sys
from pathlib import Path

neu, out = map(Path, sys.argv[1:3])
CODE = {'health': 'hp', 'defense': 'def', 'strength': 'str', 'crit chance': 'cc', 'critical chance': 'cc', 'crit_chance': 'cc', 'crit damage': 'cd',
        'crit_damage': 'cd', 'intelligence': 'int', 'damage': 'dmg', 'ability damage': 'ad', 'ability_damage': 'ad'}
RARITY = ['COMMON', 'UNCOMMON', 'RARE', 'EPIC', 'LEGENDARY', 'MYTHIC', 'DIVINE']
lines = []


def number(n):
    return ('%.4f' % n).rstrip('0').rstrip('.')


def pairs(stats):
    return ' '.join(k + '=' + number(v) for k, v in stats.items())


# Pedras de reforge: R pedra nome grupo habilidade custo/raridade atributo=por raridade
GROUPS = {'SWORD': 'SWORD', 'SWORD/ROD': 'SWORD', 'BOW': 'BOW', 'ARMOR': 'ARMOR', 'EQUIPMENT': 'EQUIPMENT', 'CLOAK': 'CLOAK', 'BELT': 'BELT', 'NECKLACE': 'NECKLACE', 'GLOVES': 'GLOVES',
          'HELMET': 'HELMET', 'CHESTPLATE': 'CHESTPLATE'}
skipped = set()
for key, d in sorted(json.loads((neu / 'reforgestones.json').read_text(encoding='utf8')).items()):
    kind = d['itemTypes']
    if not isinstance(kind, str) or kind not in GROUPS:
        skipped.add(str(kind))
        continue
    each = {}
    for i, r in enumerate(RARITY):
        for k, v in d.get('reforgeStats', {}).get(r, {}).items():
            code = CODE.get(k.lower())
            if code:
                each.setdefault(code, [0] * 7)[i] = v
    if not each:
        continue
    costs = '/'.join(str(int(d.get('reforgeCosts', {}).get(r, 0))) for r in RARITY)
    lines.append('\t'.join(['R', key, d['reforgeName'], GROUPS[kind], 'S' if d.get('reforgeAbility') else 'N', costs, ' '.join(k + '=' + '/'.join(number(x) for x in v) for k, v in each.items())]))
print('grupos fora:', skipped)

# Estrelas: E item tipo essências por estrela, e o que mais cada uma pede
for key, d in sorted(json.loads((neu / 'essencecosts.json').read_text(encoding='utf8')).items()):
    amounts = [str(d[str(i)]) for i in range(1, 16) if str(i) in d]
    more = ' '.join(star + ':' + ','.join(items) for star, items in sorted(d.get('items', {}).items(), key=lambda e: int(e[0])))
    lines.append('\t'.join(['E', key, d['type'].upper(), '/'.join(amounts), more.replace('§', '')]))

# Gemas: G gema atributo qualidade valores por raridade
gems = json.loads((neu / 'gemstones.json').read_text(encoding='utf8'))
for gem, d in gems['gemstoneTypes'].items():
    code = CODE.get(d['statName'].lower())
    if code:
        for quality, each in d['stats'].items():
            last, row = 0, []
            for r in RARITY:
                last = each.get(r, last)
                row.append(number(last))
            lines.append('\t'.join(['G', gem, code, quality, str(gems['removalCosts'][quality]), '/'.join(row)]))

out.write_text('\n'.join(lines) + '\n', encoding='utf8', newline='\n')
print({k: sum(l.startswith(k + '\t') for l in lines) for k in 'REG'}, out.stat().st_size)
