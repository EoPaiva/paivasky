import json,re,sys,random
from PIL import Image
S=sys.argv[1]; L=json.load(open(S+'/letras.json',encoding='utf8'))
im=Image.open('../PaivaSky-icone-512.png').convert('RGBA').resize((32,32),Image.NEAREST)
px=lambda x,y:im.getpixel((x,y))[:3]
hexa=lambda c:'#%02x%02x%02x'%c
CRISTAL={'#3a1068','#ffecff','#de96ff','#9e42f0'}; PLANTA={'#eec8ff','#b260f6'}
lua,halo,ilha,cristal={}, {}, {}, {}
for y in range(1,31):
    fundo=px(2,y) if y not in (2,) else px(4,y)
    for x in range(2,30):
        if y<4 and (x<8 or x>26): continue
        h=hexa(px(x,y)); r,g,b=px(x,y)
        if h in CRISTAL and 7<=y<=18: cristal[x,y]=h
        elif h in PLANTA and y in(16,17,18): ilha[x,y]=h
        elif y>=19 and 6<=x<=25 and px(x,y)!=px(4,y) and h!='#ffffff': ilha[x,y]=h
        elif h=='#ffffff' or px(x,y)==px(3,y) or y>18: pass
        elif r>=190: lua[x,y]=h
        elif r>=0x5a and x>=13: halo[x,y]=h
# o pedaço da lua que a ilha e o cristal tapam, para não abrir buraco quando eles se mexem
for y in range(5,19):
    c=[x for x in range(32) if (x,y) in lua]; e=[x for x in range(32) if (x,y) in halo]
    if not c and not e: continue
    a=min(c) if c else 99
    for x in range(12,30):
        if (x,y) in lua or (x,y) in halo: continue
        if (x,y) in cristal or (x,y) in ilha:
            if c and x>=max(15,a-2) and x<=max(c): lua[x,y]=lua[a,y]
            elif x>=13 and e and x<=max(e): halo[x,y]=halo[e[0],y]
def faixas(m):
    o=[]
    for y in sorted({k[1] for k in m}):
        xs=sorted(x for x,b in m if b==y); i=0
        while i<len(xs):
            j=i
            while j+1<len(xs) and xs[j+1]==xs[j]+1 and m[xs[j+1],y]==m[xs[i],y]: j+=1
            o.append(f'<path fill="{m[xs[i],y]}" d="M{xs[i]} {y}h{j-i+1}v1h-{j-i+1}z"/>'); i=j+1
    return ''.join(o)
def letras(k,cls):
    n=lambda m:('%.1f'%float(m.group(0))).rstrip('0').rstrip('.').replace('-0.','-.') if '.' in m.group(0) else m.group(0)
    return f'<g class="{cls}">'+''.join(f'<path transform="translate({p["x"]:.1f})" d="{re.sub(r"-?[0-9]+(?:[.][0-9]+)?(?:E-?[0-9]+)?",n,p["d"]).strip()}"/>' for p in L[k]['partes'])+'</g>'
random.seed(11); est=[]
while len(est)<40:
    x,y=random.randrange(2,126),random.randrange(2,40)
    if 86<x<124 and 2<y<38 or any(abs(x-a)+abs(y-b)<7 for a,b in est): continue
    if 6<x<80 and 8<y<30: continue
    est.append((x,y))
for idioma,frase,sub,alt in(('','pt','sub','PaivaSky: mod para Hypixel SkyBlock'),('-en','en','suben','PaivaSky: mod for Hypixel SkyBlock')):
    e=''.join(f'<path class="e{i%4}" fill="{"#fff" if i%3 else "#c9b8ff"}" opacity="{(.9,.55,.35)[i%3]}" d="M{x*10} {y*10}h{(7,5,4)[i%3]}v{(7,5,4)[i%3]}h-{(7,5,4)[i%3]}z"/>' for i,(x,y) in enumerate(est))
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1280 420" role="img" aria-label="{alt}">
<title>{alt}</title>
<defs><linearGradient id="n" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0c0618"/><stop offset=".6" stop-color="#1d0b3d"/><stop offset="1" stop-color="#3b156b"/></linearGradient>
<radialGradient id="b"><stop offset="0" stop-color="#b260f6" stop-opacity=".38"/><stop offset="1" stop-color="#b260f6" stop-opacity="0"/></radialGradient><clipPath id="c"><rect width="1280" height="420" rx="22"/></clipPath></defs>
<style>
.p{{shape-rendering:crispEdges}}
.i{{animation:f 7s ease-in-out infinite}}.k{{animation:g 3.5s ease-in-out infinite}}.h{{animation:h 7s ease-in-out infinite}}.b{{animation:h 7s ease-in-out infinite}}
.e0{{animation:t 3.1s ease-in-out infinite}}.e1{{animation:t 4.3s 1.2s ease-in-out infinite}}.e2{{animation:t 5.2s 2.1s ease-in-out infinite}}
.n{{fill:#fff}}.s{{fill:#d9c8f5}}.u{{fill:#a98bd6}}
@keyframes f{{0%,100%{{transform:translateY(.45px)}}50%{{transform:translateY(-.55px)}}}}
@keyframes g{{0%,100%{{opacity:0}}50%{{opacity:.45}}}}
@keyframes h{{0%,100%{{opacity:.55}}50%{{opacity:1}}}}
@keyframes t{{0%,100%{{opacity:.9}}50%{{opacity:.15}}}}
@media (prefers-reduced-motion:reduce){{*{{animation:none!important}}}}
</style>
<g clip-path="url(#c)"><rect width="1280" height="420" fill="url(#n)"/>
<g class="p">{e}</g>
<circle class="b" cx="1075" cy="170" r="250" fill="url(#b)"/>
<g class="p" transform="translate(822 26) scale(12)"><g class="h">{faixas(halo)}</g>{faixas(lua)}<g class="i">{faixas({**ilha,**cristal})}<g class="k"><path fill="#fff" d="M12 8h2v11h-2z"/></g></g></g>
<g transform="translate(78 218)">{letras('nome','n')}</g>
<g transform="translate(84 274)">{letras(frase,'s')}</g>
<g transform="translate(84 104)">{letras(sub,'u')}</g>
</g></svg>
'''
    open(f'imagens/capa{idioma}.svg','w',encoding='utf8',newline='\n').write(svg); print(len(svg)//1024,'KB')
