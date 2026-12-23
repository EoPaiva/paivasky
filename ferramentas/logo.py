"""Desenha a logo do PaivaSky em pixel art. Uso: python ferramentas/logo.py"""
from PIL import Image, ImageDraw
import math, os
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'paivapack')

def mix(a, b, t):
    t = max(0, min(1, t))
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

def emblem(n=32):
    """Ilha flutuante com um cristal, na frente da lua."""
    im = Image.new('RGBA', (n, n), (0, 0, 0, 0)); p = im.load()
    for y in range(n):
        for x in range(n):
            cx, cy = min(x, n-1-x), min(y, n-1-y)
            if cx + cy < 4 or (cx, cy) in ((0, 4), (4, 0)): continue
            edge = cx == 0 or cy == 0 or cx + cy == 4
            c = mix((38, 14, 78), (112, 38, 184), (y / n) ** 1.2)
            if edge: c = mix((199, 125, 255), (110, 40, 190), y / n)
            p[x, y] = c + (255,)
    # lua
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - 20.5, y - 10.5)
            if d < 6.6: p[x, y] = mix((255, 246, 255), (226, 190, 255), (x + y - 24) / 16 + .3) + (255,)
            elif d < 8.6 and p[x, y][3]: p[x, y] = mix(p[x, y][:3], (190, 120, 255), .35) + (255,)
    for x, y in ((18, 8), (22, 12), (23, 8), (19, 13)): p[x, y] = (208, 168, 244, 255)
    for x, y in ((5, 7), (9, 4), (28, 18), (4, 14), (13, 6)): p[x, y] = (255, 255, 255, 255)
    # ilha
    rows = {19: (7, 24), 20: (6, 25), 21: (6, 25), 22: (7, 24), 23: (9, 22), 24: (10, 21), 25: (12, 19), 26: (13, 18), 27: (14, 17), 28: (15, 16)}
    for y, (a, b) in rows.items():
        for x in range(a, b + 1):
            if y <= 20: c = mix((214, 150, 255), (150, 74, 226), (x - a) / (b - a))
            elif y == 21 and x % 3 != 1: c = (134, 62, 208)
            else: c = mix((92, 78, 116), (40, 30, 58), (x - a) / (b - a) * .7 + (y - 21) / 14)
            p[x, y] = c + (255,)
    # cristal
    shape = {8: (12, 13), 9: (11, 14), 10: (11, 14), 11: (10, 15), 12: (10, 15), 13: (10, 15), 14: (10, 15), 15: (10, 15), 16: (11, 14), 17: (11, 14), 18: (11, 14)}
    for y, (a, b) in shape.items():
        for x in range(a - 1, b + 2):
            if x in (a - 1, b + 1): c = (58, 16, 104)
            elif x < 12: c = (255, 236, 255)
            elif x < 14: c = (222, 150, 255)
            else: c = (158, 66, 240)
            p[x, y] = c + (255,)
    for x in (12, 13): p[x, 7] = (58, 16, 104, 255)
    for x, h in ((18, 3), (21, 2), (8, 2)):
        for y in range(19 - h, 19): p[x, y] = (238, 200, 255, 255) if y == 19 - h else (178, 96, 246, 255)
    return im

LETTERS = {
 'P': ["######.","#######","##...##","##...##","#######","######.","##.....","##.....","##....."],
 'a': [".......",".......",".#####.","#....##",".######","##...##","##...##","#######",".####.#"],
 'i': ["##","##","..","##","##","##","##","##","##"],
 'v': ["......","......","##..##","##..##","##..##","##..##","######",".####.","..##.."],
 'S': [".######","#######","##.....","######.",".######",".....##","##...##","#######",".#####."],
 'k': ["##....","##....","##..##","##.##.","####..","####..","##.##.","##..##","##..##"],
 'y': ["......","......","##..##","##..##","##..##",".#####","....##",".#####",".####."],
}
def word(text='PaivaSky', u=2):
    """Letras com contorno escuro, brilho em cima e degradê; cada ponto da letra ocupa u pixels."""
    glyphs = [LETTERS[c] for c in text]
    w = sum(max(map(len, g)) + 1 for g in glyphs) - 1
    im = Image.new('RGBA', ((w + 2) * u, 11 * u + 1), (0, 0, 0, 0)); fill = set(); split = 0; x0 = 1
    for i, g in enumerate(glyphs):
        if i == 5: split = x0
        for y, row in enumerate(g):
            for x, ch in enumerate(row):
                if ch == '#':
                    fill |= {((x0 + x) * u + a, (y + 1) * u + b) for a in range(u) for b in range(u)}
        x0 += max(map(len, g)) + 1
    p = im.load()
    for x, y in fill:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1, 2):
                q = (x + dx, y + dy)
                if q not in fill and 0 <= q[0] < im.width and 0 <= q[1] < im.height: p[q] = (46, 12, 84, 255)
    for x, y in fill:
        t = (y - u) / (9 * u)
        a, b = ((255, 255, 255), (214, 184, 246)) if x < split * u else ((232, 178, 255), (146, 46, 255))
        c = mix(a, b, t)
        if (x, y - 1) not in fill: c = mix(c, (255, 255, 255), .6)
        p[x, y] = c + (255,)
    return im

if __name__ == '__main__':
    e, w = emblem(), word()
    logo = Image.new('RGBA', (36 + w.width, 32), (0, 0, 0, 0))
    logo.paste(e, (0, 0)); logo.paste(w, (36, (32 - w.height) // 2 + 1))
    logo.save(os.path.join(OUT, 'textures', 'gui', 'logo.png'))
    e.resize((128, 128), Image.NEAREST).save(os.path.join(OUT, 'icon.png'))
    print(logo.size)
