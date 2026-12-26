# Escreve as rotas prontas das corridas a pé em dados/corridas.txt. Uso: python corridas.py <pasta com hub.json, rift.json, THE_PARK.json e THE_END.json>
# Tudo do SkyHanni-REPO (MIT): constants/DungeonHubRaces.json, constants/rift/RiftRace.json e constants/island_graphs.
# O ponto de volta da corrida do Park, (-417, 128, -111), foi conferido no HypixelRecreation.
import heapq,json,math,sys
D=sys.argv[1]+'/'
ler=lambda n:json.load(open(D+n+'.json',encoding='utf8'))
def parkour(l):
    return [tuple(int(float(v)//1) for v in p.split(':')) for p in l]
def grafo(n,a,b):
    g=ler(n); P={k:tuple(float(x) for x in v['Position'].split(':')) for k,v in g.items()}
    perto=lambda t:min(P,key=lambda k:math.dist(P[k],t)); s,e=perto(a),perto(b); d={s:0}; pr={}; q=[(0,s)]
    while q:
        c,u=heapq.heappop(q)
        if u==e: break
        if c>d[u]: continue
        for v,w in g[u].get('Neighbours',{}).items():
            if c+float(w)<d.get(v,1e9): d[v]=c+float(w); pr[v]=u; heapq.heappush(q,(d[v],v))
    r=[e]
    while r[-1]!=s: r.append(pr[r[-1]])
    return [(int(x),int(y)-2,int(z)) for x,y,z in (P[k] for k in r[::-1])] # o mapa marca dois blocos acima do chão
def volta(n,a,b): return grafo(n,a,b)+grafo(n,b,a)[1:]
rotas={r.replace('_',' ').upper():parkour(v['nothing:no_return']['locations']) for r,v in ler('hub')['data'].items()}
rotas['WOODS']=volta('THE_PARK',(-363,90,43),(-417,129,-112))
rotas['THE END']=volta('THE_END',(-502,122,-241),(-774,102,-299))
rotas['RIFT']=parkour(ler('rift')['locations'])
with open('src/main/resources/assets/paivapack/dados/corridas.txt','w',encoding='utf8',newline='\n') as f:
    for r,p in rotas.items(): f.write(r+'\t'+' '.join('%d,%d,%d'%x for x in p)+'\n')
