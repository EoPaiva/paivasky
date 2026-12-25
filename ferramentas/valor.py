"""Gera valor.txt: o que falta para somar tudo o que foi posto em um item. Uso: python -I -X utf8 valor.py <itens.json> <Items.json> <melhorias.txt> <reforgestones.json> <reforges.js> <saida>
Fontes: a lista oficial do Hypixel (prestígio, encaixes, estrelas dos conjuntos de caça e troca para a dungeon) e SkyHanni-REPO (MIT: moedas do prestígio e
itens que sobem encantamento), NotEnoughUpdates-REPO (MIT: pedras de reforge) e SkyHelper-Networth (MIT: como o jogo escreve cada reforge)."""
import json, re, sys
from pathlib import Path

items, hanni, ready, stones, written, out = map(Path, sys.argv[1:7])
raw = json.loads(items.read_text(encoding='utf8'))
all_ = raw['items'] if isinstance(raw, dict) else raw
h = json.loads(hanni.read_text(encoding='utf8'))
lines = []


def cost(costs):
    each = []
    for c in costs:
        each.append(('SKYBLOCK_COIN', c['coins']) if c['type'] == 'COINS' else ('ESSENCE_' + c['essence_type'], c['amount']) if c['type'] == 'ESSENCE' else (c['item_id'], c['amount']))
    return each


def text(each):
    return ','.join('%s:%d' % e for e in each)


# T peça anterior custo: como chegar neste tier de Kuudra
coins = {t: c['SKYBLOCK_COIN'] for t, c in h['crimson_prestige_costs'].items()}
for i in all_:
    p = i.get('prestige')
    if p:
        lines.append('\t'.join(['T', p['item_id'], i['id'], text(cost(p['costs']) + [('SKYBLOCK_COIN', coins[p['item_id'].split('_')[0]])])]))

# C número custo: um custo de encaixe; S peça encaixe=número: o que cada encaixe pede para abrir
known = {}
slots = []
for i in all_:
    row, seen = [], {}
    for g in i.get('gemstone_slots', []):
        n = seen[g['slot_type']] = seen.get(g['slot_type'], -1) + 1
        if g.get('costs'):
            row.append('%s_%d=%d' % (g['slot_type'], n, known.setdefault(text(cost(g['costs'])), len(known))))
    if row:
        slots.append('\t'.join(['S', i['id'], ' '.join(row)]))
lines += ['\t'.join(['C', str(n), c]) for c, n in known.items()] + slots

# D peça custo: virar item de dungeon
for i in all_:
    d = i.get('dungeon_item_conversion_cost')
    if d:
        lines.append('\t'.join(['D', i['id'], 'ESSENCE_%s:%d' % (d['essence_type'], d['amount'])]))

# E peça estrelas: as que melhorias.txt não traz
have = {l.split('\t')[1] for l in ready.read_text(encoding='utf8').splitlines() if l.startswith('E\t')}
for i in all_:
    if i.get('upgrade_costs') and i['id'] not in have:
        lines.append('\t'.join(['E', i['id'], ';'.join(text(cost(s)) for s in i['upgrade_costs'])]))

# U encantamento nível item: até o nível vai com livro, o seguinte com o item
data = h['value_calculation_data']
ups = {k: [(u['required_level'], u['endcap_item']) for u in v] for k, v in data['endcap_enchants_new'].items()}
ups.update(butcher=[(6, 'NATURE_SPIRIT')], critical=[(6, 'POINTY_EYE')])
ups.update(turbo_cacti=ups['turbo_cactus'], turbo_cocoa=ups['turbo_coco'])
ids = {i['id'] for i in all_}
for k, v in sorted(ups.items()):
    for level, item in v:
        assert item in ids, item
        lines.append('\t'.join(['U', k, str(level), item]))

# F encantamento nível peças: já vem nelas
for k, v in data['always_active_enchants'].items():
    lines.append('\t'.join(['F', k, str(v['level']), ' '.join(v['items'])]))

# R como o jogo escreve, pedra, nome, custo de aplicar por raridade (um só quando não muda)
neu = json.loads(stones.read_text(encoding='utf8'))
names = dict(re.findall(r"^\s*'?([\w']+)'?:\s*'([A-Z_0-9]+)'", written.read_text(encoding='utf8'), re.M))
for k, v in neu.items():
    if k not in names.values():
        names[v['reforgeName'].lower().replace("'s", '').replace(' ', '_').replace('-', '_')] = k
RARITY = ['COMMON', 'UNCOMMON', 'RARE', 'EPIC', 'LEGENDARY', 'MYTHIC', 'DIVINE']
for k, v in sorted(names.items()):
    each = [int(neu[v].get('reforgeCosts', {}).get(r, 0)) for r in RARITY]
    lines.append('\t'.join(['R', k, v, neu[v]['reforgeName'], str(max(each)) if len(set(each) - {0}) < 2 else '/'.join(map(str, each))]))

out.write_text('\n'.join(lines) + '\n', encoding='utf8', newline='\n')
print({k: sum(l.startswith(k + '\t') for l in lines) for k in 'TCSDEUFR'}, out.stat().st_size)
