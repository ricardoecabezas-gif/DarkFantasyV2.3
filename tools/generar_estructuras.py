import random, math, nbtlib
from nbtlib import Compound, List, Int, String, Byte, Double, Float

class V:
    def __init__(s, seed):
        s.b = {}; s.ents = []; s.r = random.Random(seed)
    def set(s,x,y,z,name,props=None,nbt=None):
        if not name.startswith('minecraft:'): name='minecraft:'+name
        s.b[(x,y,z)] = (name, props or {}, nbt)
    def air(s,x,y,z): s.set(x,y,z,'air')
    def fill(s,x1,y1,z1,x2,y2,z2,m,props=None):
        for x in range(min(x1,x2),max(x1,x2)+1):
            for y in range(min(y1,y2),max(y1,y2)+1):
                for z in range(min(z1,z2),max(z1,z2)+1):
                    s.set(x,y,z,m() if callable(m) else m, props)
    def wall(s):
        r=s.r.random()
        if r<.34: return 'stone_bricks'
        if r<.58: return 'deepslate_bricks'
        if r<.72: return 'mossy_stone_bricks'
        if r<.84: return 'cracked_stone_bricks'
        if r<.92: return 'polished_blackstone_bricks'
        return 'cobbled_deepslate'
    def floorbrick(s):
        r=s.r.random()
        if r<.35: return 'stone_bricks'
        if r<.55: return 'cobblestone'
        if r<.7: return 'mossy_cobblestone'
        if r<.8: return 'gravel'
        if r<.9: return 'coarse_dirt'
        return 'cobbled_deepslate'
    def inc(s,dx,dz,r): return dx*dx+dz*dz <= r*r + 0.8*r
    def disk(s,cx,cz,y,r,m):
        for dx in range(-r,r+1):
            for dz in range(-r,r+1):
                if s.inc(dx,dz,r): s.set(cx+dx,y,cz+dz,m() if callable(m) else m)
    def ring(s,cx,cz,y,r,m):
        for dx in range(-r,r+1):
            for dz in range(-r,r+1):
                if s.inc(dx,dz,r) and not s.inc(dx,dz,r-1): s.set(cx+dx,y,cz+dz,m() if callable(m) else m)
    def cone(s,cx,cz,y,r,m,spire=True):
        j=0
        rad=r+1
        while rad>=0:
            for _ in range(2):
                s.disk(cx,cz,y+j,rad,m); j+=1
            rad-=1
        if spire:
            for k in range(4): s.set(cx,y+j+k,cz,'iron_bars')
            s.set(cx,y+j+4,cz,'lightning_rod',{'facing':'up','powered':'false','waterlogged':'false'})
        return j
    def stairs(s,x,y,z,mat,facing,half='bottom'):
        s.set(x,y,z,mat,{'facing':facing,'half':half,'shape':'straight','waterlogged':'false'})
    def ladder(s,x,y,z,facing): s.set(x,y,z,'ladder',{'facing':facing,'waterlogged':'false'})
    def lantern(s,x,y,z,hang=False,soul=False):
        s.set(x,y,z,'soul_lantern' if soul else 'lantern',{'hanging':str(hang).lower(),'waterlogged':'false'})
    def chest(s,x,y,z,facing,loot):
        s.set(x,y,z,'chest',{'facing':facing,'type':'single','waterlogged':'false'},
              Compound({'id':String('minecraft:chest'),'LootTable':String(loot)}))
    def tower(s,cx,cz,r,y0,h,floors,door_dir=None,windows=True,roof=None,batt=False,G=None):
        for y in range(y0,y0+h+1):
            s.ring(cx,cz,y,r,s.wall)
            s.disk(cx,cz,y,r-1,'air') if y>y0 else None
        s.disk(cx,cz,y0,r,s.wall)
        if windows:
            for wy in range(y0+4,y0+h-2,7):
                for (dx,dz) in [(r,0),(-r,0),(0,r),(0,-r)]:
                    s.air(cx+dx,wy,cz+dz); s.set(cx+dx,wy+1,cz+dz,'air')
        for fy in floors:
            s.disk(cx,cz,fy,r-1,'dark_oak_planks')
            s.air(cx,fy,cz-r+1)
        for y in range(y0+1,y0+h):
            s.ladder(cx,y,cz-r+1,'south')
        for fy in [y0]+list(floors):
            s.lantern(cx+2,fy+1,cz+1)
        if door_dir:
            dx,dz=door_dir
            for k in range(0,2):
                s.air(cx+dx*r,y0+1+k,cz+dz*r); s.air(cx+dx*(r-1),y0+1+k,cz+dz*(r-1))
        if batt:
            for dx in range(-r,r+1):
                for dz in range(-r,r+1):
                    if s.inc(dx,dz,r) and not s.inc(dx,dz,r-1) and (dx+dz)%2==0:
                        s.set(cx+dx,y0+h+1,cz+dz,s.wall())
        if roof: s.cone(cx,cz,y0+h+1,r,roof)

def entity(id_,x,y,z,extra=None,rot=0.0):
    c=Compound({'id':String(id_),'Pos':List[Double]([Double(x),Double(y),Double(z)]),
                'Rotation':List[Float]([Float(rot),Float(0)]),'PersistenceRequired':Byte(1)})
    if extra:
        for k,v in extra.items(): c[k]=v
    return Compound({'pos':List[Double]([Double(x),Double(y),Double(z)]),
                     'blockPos':List[Int]([Int(int(x)),Int(int(y)),Int(int(z))]),'nbt':c})

def save(v,path):
    # fill unset air above ground level
    xs=[k[0] for k in v.b]; ys=[k[1] for k in v.b]; zs=[k[2] for k in v.b]
    sx,sy,sz=max(xs)+1,max(ys)+2,max(zs)+1
    assert min(xs)>=0 and min(ys)>=0 and min(zs)>=0,(min(xs),min(ys),min(zs))
    for x in range(sx):
        for z in range(sz):
            for y in range(v.G+1,sy):
                if (x,y,z) not in v.b: v.air(x,y,z)
    pal={}; palist=[]; blocks=[]
    for (x,y,z),(name,props,nbt) in v.b.items():
        key=(name,tuple(sorted(props.items())))
        if key not in pal:
            pal[key]=len(palist)
            e=Compound({'Name':String(name)})
            if props: e['Properties']=Compound({k:String(val) for k,val in props.items()})
            palist.append(e)
        b=Compound({'pos':List[Int]([Int(x),Int(y),Int(z)]),'state':Int(pal[key])})
        if nbt is not None: b['nbt']=nbt
        blocks.append(b)
    root=Compound({'size':List[Int]([Int(sx),Int(sy),Int(sz)]),'palette':List[Compound](palist),
                   'blocks':List[Compound](blocks),'entities':List[Compound](v.ents),'DataVersion':Int(3465)})
    nbtlib.File(root,gzipped=True).save(path)
    print(path,(sx,sy,sz),len(blocks),'blocks',len(v.ents),'entities')

# ======================= CASTILLO =======================
def castle():
    v=V(2024); G=14; v.G=G
    M=6; W=49; x0=M; x1=M+W-1; z0=M; z1=M+W-1   # 6..54
    cxk=30; czk=30
    # cimientos profundos
    v.fill(3,0,3,57,G-1,57,v.wall)
    # suelo patio
    v.fill(x0,G,z0,x1,G,z1,v.floorbrick)
    # muros perimetrales (grosor 3) altura 9
    def wallseg(xa,za,xb,zb):
        v.fill(xa,G+1,za,xb,G+8,zb,v.wall)
    wallseg(x0,z0,x1,z0+2); wallseg(x0,z1-2,x1,z1); wallseg(x0,z0,x0+2,z1); wallseg(x1-2,z0,x1,z1)
    # almenas exteriores
    for i in range(x0,x1+1):
        if i%2==0: v.set(i,G+9,z0,v.wall()); v.set(i,G+9,z1,v.wall())
    for i in range(z0,z1+1):
        if i%2==0: v.set(x0,G+9,i,v.wall()); v.set(x1,G+9,i,v.wall())
    # torres de esquina
    for (cx,cz) in [(8,8),(52,8),(8,52),(52,52)]:
        dx=1 if cx<30 else -1; dz=1 if cz<30 else -1
        v.tower(cx,cz,5,G,24,[G+8,G+15,G+21],door_dir=(0,dz),roof='deepslate_tiles',batt=False)
    # puerta principal: gatehouse en muro sur (z=6..8)
    v.fill(24,G+1,4,36,G+14,10,v.wall)
    for i in range(24,37):
        if i%2==0:
            v.set(i,G+15,4,v.wall()); v.set(i,G+15,10,v.wall())
    for i in range(4,11):
        if i%2==0: v.set(24,G+15,i,v.wall()); v.set(36,G+15,i,v.wall())
    v.fill(28,G+1,4,32,G+6,10,'air')
    for dx in range(28,33): v.set(dx,G+7,4,'air')
    # arco: esquinas
    for y in (G+6,): 
        v.set(28,y,4,'deepslate_bricks'); v.set(32,y,4,'deepslate_bricks'); v.set(28,y,10,'deepslate_bricks'); v.set(32,y,10,'deepslate_bricks')
    # rastrillo (portcullis) levantado + cadenas
    for x in range(28,33):
        v.set(x,G+6,5,'iron_bars')
        v.set(x,G+5,5,'iron_bars')
    for x in (28,32):
        v.set(x,G+7,5,'chain',{'axis':'y','waterlogged':'false'})
    for x in (30,):
        v.lantern(x,G+5,7,hang=True,soul=True); v.set(x,G+6,7,'chain',{'axis':'y','waterlogged':'false'})
    v.air(30,G+6,7)  # ensure lantern hangs from chain at G+6
    v.set(30,G+6,7,'chain',{'axis':'y','waterlogged':'false'}); v.set(30,G+7,7,'deepslate_bricks')
    # camino del portón al torreón
    for z in range(11,22):
        for x in range(28,33):
            v.set(x,G,z,'dirt_path' if v.r.random()<.5 else 'gravel')
    # farolas
    for z in range(13,21,4):
        for x in (27,33):
            v.set(x,G+1,z,'spruce_fence'); v.set(x,G+2,z,'spruce_fence'); v.set(x,G+3,z,'spruce_fence')
            v.lantern(x,G+4,z,soul=(z%8==1))
    # pozo
    wx,wz=44,18
    v.fill(wx-1,G+1,wz-1,wx+1,G+1,wz+1,'cobblestone'); v.air(wx,G+1,wz)
    v.set(wx,G,wz,'water',{'level':'0'})
    for (a,b) in [(-1,-1),(1,-1),(-1,1),(1,1)]:
        v.set(wx+a,G+2,wz+b,'dark_oak_fence'); v.set(wx+a,G+3,wz+b,'dark_oak_fence')
    v.fill(wx-1,G+4,wz-1,wx+1,G+4,wz+1,'dark_oak_slab',{'type':'bottom','waterlogged':'false'})
    # establo (oeste) con caballos
    sx0,sx1,sz0,sz1=11,19,22,30
    for x in range(sx0,sx1+1):
        for z in (sz0,sz1): v.set(x,G+1,z,'dark_oak_fence'); v.set(x,G+2,z,'dark_oak_fence')
    for z in range(sz0,sz1+1):
        for x in (sx0,sx1):
            if not (x==sx1 and z in (26,27)): v.set(x,G+1,z,'dark_oak_fence'); v.set(x,G+2,z,'dark_oak_fence')
    v.fill(sx0+1,G,sz0+1,sx1-1,G,sz1-1,'hay_block',{'axis':'y'}) if False else None
    for x in range(sx0+1,sx1):
        for z in range(sz0+1,sz1):
            v.set(x,G,z,'coarse_dirt' if v.r.random()<.7 else 'hay_block',None)
    v.set(sx0+1,G+1,sz0+1,'hay_block',{'axis':'y'}); v.set(sx0+2,G+1,sz0+1,'hay_block',{'axis':'y'})
    v.set(sx0+1,G+1,sz1-1,'hay_block',{'axis':'y'})
    v.set(sx0+3,G+1,sz1-1,'water_cauldron' if False else 'cauldron')
    for (hx,hz,var) in [(14.5,25.5,4),(16.5,27.5,6),(14.5,28.5,5),(17.5,24.5,3)]:
        v.ents.append(entity('minecraft:horse',hx,G+1,hz,{'Variant':Int(var),'Tame':Byte(0)}))
    # ===== TORREÓN =====
    kx0,kx1,kz0,kz1=21,39,21,39
    v.fill(kx0,G+1,kz0,kx1,G+25,kz1,v.wall)
    v.fill(kx0+2,G+1,kz0+2,kx1-2,G+24,kz1-2,'air')
    # suelos
    for fy in (G,G+9,G+17):
        v.fill(kx0+2,fy,kz0+2,kx1-2,fy,kz1-2,'dark_oak_planks')
    v.fill(kx0+2,G+25,kz0+2,kx1-2,G+25,kz1-2,v.wall)
    # torretas redondas en las esquinas (macizas)
    for (cx,cz) in [(kx0,kz0),(kx1,kz0),(kx0,kz1),(kx1,kz1)]:
        for y in range(G+1,G+36):
            v.disk(cx,cz,y,3,v.wall)
        v.cone(cx,cz,G+36,3,'deepslate_tiles')
    # recarve esquinas interiores (para escaleras)
    # tejado piramidal
    half=10; y=G+26
    while half>=0:
        v.fill(30-half,y,30-half,30+half,y,30+half,'deepslate_tiles')
        half-=1; y+=1
    for k in range(5): v.set(30,y+k,30,'iron_bars')
    v.set(30,y+5,30,'lightning_rod',{'facing':'up','powered':'false','waterlogged':'false'})
    # puerta del torreón (sur, z=21..22)
    for x in range(29,32):
        for y in range(G+1,G+5):
            v.air(x,y,kz0); v.air(x,y,kz0+1)
    v.set(28,G+4,kz0,'deepslate_bricks')
    for x in (29,31): v.lantern(x,G+5,kz0-1) if False else None
    v.lantern(28,G+1,kz0-1,soul=True) if False else None
    # ventanas (aspilleras con barrotes)
    for fy in (G+4,G+12,G+20):
        for xx in range(24,37,3):
            for z in (kz0,kz1):
                for y in (fy,fy+1,fy+2):
                    v.air(xx,y,z); v.air(xx,y,z+1 if z==kz0 else z-1)
                    v.set(xx,y,z,'iron_bars')
        for zz in range(24,37,3):
            for x in (kx0,kx1):
                for y in (fy,fy+1,fy+2):
                    v.air(x,y,zz); v.air(x+1 if x==kx0 else x-1,y,zz)
                    v.set(x,y,zz,'iron_bars')
    # ---- SALÓN DEL TRONO (planta baja) ----
    for z in range(23,36):
        for x in (29,30,31): v.set(x,G+1,z,'red_carpet')
    # pilares y lámparas
    for x in (24,36):
        for z in (25,29,33):
            for y in range(G+1,G+9): v.set(x,y,z,'dark_oak_log',{'axis':'y'})
    for x in (27,33):
        for z in (26,32):
            v.set(x,G+8,z,'chain',{'axis':'y','waterlogged':'false'}); v.set(x,G+7,z,'chain',{'axis':'y','waterlogged':'false'})
            v.lantern(x,G+6,z,hang=True,soul=((x+z)%2==0))
    # mesas largas y sillas
    for tx in (26,34):
        for z in range(25,36): v.set(tx,G+1,z,'spruce_slab',{'type':'bottom','waterlogged':'false'})
    for z in (26,28,30,32,34):
        v.stairs(25,G+1,z,'dark_oak_stairs','west'); v.stairs(27,G+1,z,'dark_oak_stairs','east')
        v.stairs(33,G+1,z,'dark_oak_stairs','west'); v.stairs(35,G+1,z,'dark_oak_stairs','east')
    for z in (27,31,35): v.set(26,G+2,z,'candle',{'candles':'3','lit':'true','waterlogged':'false'}); v.set(34,G+2,z,'candle',{'candles':'3','lit':'true','waterlogged':'false'})
    # estrado y trono
    v.fill(27,G+1,35,33,G+1,38,'polished_blackstone_bricks')
    v.fill(28,G+2,37,32,G+2,38,'polished_blackstone_bricks')
    v.stairs(30,G+3,38,'dark_oak_stairs','north'); v.fill(30,G+4,38,30,G+7,38,'dark_oak_planks'); v.set(30,G+8,38,'gold_block')
    v.set(29,G+3,38,'dark_oak_stairs',{'facing':'north','half':'bottom','shape':'straight','waterlogged':'false'})
    v.set(31,G+3,38,'dark_oak_stairs',{'facing':'north','half':'bottom','shape':'straight','waterlogged':'false'})
    for x in (28,32):
        v.set(x,G+3,38,'soul_campfire',{'facing':'south','lit':'true','signal_fire':'false','waterlogged':'false'})
    # hogar
    v.air(23,G+1,28) if False else None
    # escalera 1 (x=23) de G+1 a G+9
    for i in range(8):
        z=24+i; y=G+1+i
        for yy in range(G+1,y): v.set(23,yy,z,'stone_bricks')
        v.stairs(23,y,z,'stone_brick_stairs','south')
    for z in range(24,32): v.air(23,G+9,z)
    # hogar bloqueaba x=23,z28-29 -> mover hogar al norte
    v.fill(23,G+1,28,23,G+4,29,'stone_bricks')   # (parte de escalera ya lo cubre); simplificado
    # ---- PLANTA 2: biblioteca/alquimia y cámara real ----
    for z in range(24,37):
        for x in (24,):
            for y in (G+10,G+11,G+12): 
                if z not in range(24,32) : v.set(x,y,z,'bookshelf')
    for z in range(33,37):
        for x in (36,):
            for y in (G+10,G+11,G+12): v.set(x,y,z,'bookshelf')
    v.set(30,G+10,30,'enchanting_table'); 
    for (x,z) in [(28,28),(32,28),(28,32),(32,32)]: v.set(x,G+10,z,'bookshelf'); v.set(x,G+11,z,'bookshelf')
    v.set(26,G+10,26,'brewing_stand',{'has_bottle_0':'false','has_bottle_1':'false','has_bottle_2':'false'})
    v.set(27,G+10,26,'cauldron'); v.set(25,G+10,26,'lectern',{'facing':'east','has_book':'false','powered':'false'})
    v.set(35,G+10,25,'red_bed',{'facing':'south','occupied':'false','part':'foot'}); v.set(35,G+10,26,'red_bed',{'facing':'south','occupied':'false','part':'head'})
    v.chest(35,G+10,36,'north','darkrealm:chests/castle'); v.chest(34,G+10,36,'north','darkrealm:chests/castle')
    for (x,z) in [(30,24),(30,36)]:
        v.set(x,G+16,z,'chain',{'axis':'y','waterlogged':'false'}); v.lantern(x,G+15,z,hang=True,soul=True)
    # escalera 2 (x=37) de G+10 a G+17
    for i in range(7):
        z=24+i; y=G+10+i
        for yy in range(G+10,y): v.set(37,yy,z,'stone_bricks')
        v.stairs(37,y,z,'stone_brick_stairs','south')
    for z in range(24,31): v.air(37,G+17,z)
    # ---- PLANTA 3: tesoro y armería ----
    for (x,z) in [(25,35),(26,35),(27,35)]: v.chest(x,G+18,z,'north','darkrealm:chests/castle')
    v.set(34,G+18,24,'anvil',{'facing':'east'}); v.set(35,G+18,24,'grindstone',{'face':'floor','facing':'north','powered':'false'}); v.set(36,G+18,24,'smithing_table')
    v.fill(24,G+18,24,24,G+19,30,'dark_oak_planks') if False else None
    for z in range(24,37,2): v.lantern(30,G+18,z,soul=(z%4==0))
    v.set(30,G+18,30,'gold_block'); v.set(30,G+19,30,'emerald_block')
    # ---- CRIPTA bajo el torreón ----
    cx0,cx1,cz0,cz1=24,36,24,36
    v.fill(cx0,G-8,cz0,cx1,G-3,cz1,'air')
    for x in range(cx0,cx1+1):
        for z in range(cz0,cz1+1): v.set(x,G-9,z,'polished_deepslate' if v.r.random()<.6 else 'cobbled_deepslate')
    for x in (26,30,34):
        for z in (27,33):
            for y in range(G-8,G-2): v.set(x,y,z,'polished_deepslate')
    for (x,z) in [(25,25),(35,25),(27,35),(33,35),(29,29),(31,31)]:
        v.set(x,G-8,z,'cobweb')
    for (x,z) in [(24,30),(36,30),(30,36)]:
        v.set(x,G-3,z,'cobweb')
    # sarcófagos
    for x in (27,28,32,33):
        v.set(x,G-8,30,'chiseled_stone_bricks'); v.set(x,G-7,30,'stone_brick_slab',{'type':'bottom','waterlogged':'false'})
    for (x,z) in [(28,26),(32,26),(26,31),(34,31)]:
        v.lantern(x,G-3,z,hang=True,soul=True)
    for (x,z) in [(25,35),(35,35),(30,35)]:
        v.chest(x,G-8,z,'north','darkrealm:chests/crypt')
    sp=Compound({'id':String('minecraft:mob_spawner'),'SpawnData':Compound({'entity':Compound({'id':String('darkrealm:dark_skeleton')})}),
                 'SpawnPotentials':List[Compound]([Compound({'weight':Int(1),'data':Compound({'entity':Compound({'id':String('darkrealm:dark_skeleton')})})})]),
                 'RequiredPlayerRange':nbtlib.Short(16),'SpawnRange':nbtlib.Short(4),'MaxNearbyEntities':nbtlib.Short(6),'SpawnCount':nbtlib.Short(3),
                 'MinSpawnDelay':nbtlib.Short(120),'MaxSpawnDelay':nbtlib.Short(300)})
    v.set(30,G-8,28,'spawner',None,sp)
    sp2=Compound(dict(sp)); sp2['SpawnData']=Compound({'entity':Compound({'id':String('darkrealm:dark_knight')})})
    sp2['SpawnPotentials']=List[Compound]([Compound({'weight':Int(1),'data':Compound({'entity':Compound({'id':String('darkrealm:dark_knight')})})})])
    sp2['MaxNearbyEntities']=nbtlib.Short(3); sp2['SpawnCount']=nbtlib.Short(1)
    v.set(30,G-8,33,'spawner',None,sp2)
    # acceso: escalera de mano en (30, *, 24)
    for y in range(G-8,G+1):
        v.ladder(30,y,24,'south')
    v.air(30,G,24); v.set(30,G-1,24,'air'); v.set(30,G-2,24,'air')
    for y in range(G-2,G+1): v.ladder(30,y,24,'south')
    v.air(30,G+1,24)
    # ---- NPCs ----
    ents=v.ents
    ents.append(entity('darkrealm:royal_npc',30.5,G+2,36.5,{'Variant':Int(0)},0.0))
    ents.append(entity('darkrealm:royal_npc',28.5,G+2,36.5,{'Variant':Int(1)},0.0))
    ents.append(entity('darkrealm:royal_npc',32.5,G+2,36.5,{'Variant':Int(2)},0.0))
    ents.append(entity('darkrealm:royal_npc',30.5,G+1,30.5,{'Variant':Int(3)},0.0))
    for (x,z) in [(28.5,24.5),(32.5,24.5),(28.5,33.5),(32.5,33.5),(30.5,27.5)]:
        ents.append(entity('darkrealm:royal_knight',x,G+1,z))
    ents.append(entity('darkrealm:wizard',27.5,G+10,28.5))
    for (x,z) in [(26.5,14.5),(34.5,14.5)]:
        ents.append(entity('darkrealm:royal_knight',x,G+1,z))
    ents.append(entity('darkrealm:royal_knight',30.5,G+9,6.5)) if False else None
    ents.append(entity('darkrealm:royal_npc',18.5,G+1,40.5,{'Variant':Int(2)}))
    ents.append(entity('minecraft:horse',40.5,G+1,44.5,{'Variant':Int(4)}))
    save(v,'/home/claude/mod/src/main/resources/data/darkrealm/structures/castle.nbt')

# ======================= TORRE DEL MAGO =======================
def wizard_tower():
    v=V(777); G=10; v.G=G
    cx=cz=11; r=5
    v.fill(3,0,3,19,G-1,19,v.wall)
    v.disk(cx,cz,G,8,lambda: v.floorbrick())
    # muro bajo y camino
    for a in range(0,360,12):
        x=int(round(cx+8*math.cos(math.radians(a)))); z=int(round(cz+8*math.sin(math.radians(a))))
        if z!=cz-8 or abs(x-cx)>1:
            v.set(x,G+1,z,'mossy_cobblestone_wall' if v.r.random()<.7 else 'cobblestone_wall',{'up':'true','north':'none','south':'none','east':'none','west':'none','waterlogged':'false'})
    # torre
    for y in range(G+1,G+33):
        v.ring(cx,cz,y,r,lambda: 'dark_prismarine' if v.r.random()<.08 else v.wall())
        v.disk(cx,cz,y,r-1,'air')
    v.disk(cx,cz,G,r,'dark_oak_planks')
    floors=[G+8,G+16,G+24]
    for fy in floors:
        v.disk(cx,cz,fy,r-1,'dark_oak_planks'); v.air(cx,fy,cz-r+1)
    for y in range(G+1,G+31): v.ladder(cx,y,cz-r+1,'south')
    # puerta (sur) y ventanas
    for k in range(3):
        v.air(cx,G+1+k,cz+r); v.air(cx,G+1+k,cz+r-1)
    for wy in (G+5,G+13,G+21,G+29):
        for (dx,dz) in [(r,0),(-r,0),(0,r),(0,-r)]:
            if (dx,dz)==(0,r) and wy<G+10: continue
            v.set(cx+dx,wy,cz+dz,'blue_stained_glass'); v.set(cx+dx,wy+1,cz+dz,'blue_stained_glass')
    # balcón superior abierto + techo cónico amatista
    for dx in range(-r-1,r+2):
        for dz in range(-r-1,r+2):
            if v.inc(dx,dz,r+1) and not v.inc(dx,dz,r): v.set(cx+dx,G+25,cz+dz,'dark_oak_slab',{'type':'bottom','waterlogged':'false'}) if False else None
    top=G+33
    v.disk(cx,cz,top,r,'deepslate_tiles')
    for dx in range(-r,r+1):
        for dz in range(-r,r+1):
            if v.inc(dx,dz,r) and not v.inc(dx,dz,r-1) and (dx+dz)%2==0: v.set(cx+dx,top+1,cz+dz,v.wall())
    j=v.cone(cx,cz,top+2,r-1,lambda: 'deepslate_tiles' if v.r.random()<.8 else 'amethyst_block')
    # interior
    # P0: laboratorio del mago
    v.set(cx+2,G+1,cz,'brewing_stand',{'has_bottle_0':'false','has_bottle_1':'false','has_bottle_2':'false'})
    v.set(cx+3,G+1,cz-1,'cauldron'); v.set(cx-3,G+1,cz,'lectern',{'facing':'east','has_book':'false','powered':'false'})
    v.chest(cx-3,G+1,cz+2,'east','darkrealm:chests/wizard_tower'); v.chest(cx-3,G+1,cz+1,'east','darkrealm:chests/wizard_tower')
    for y in range(G+1,G+4):
        for (dx,dz) in [(-3,-2),(-3,-3),(3,2),(3,3)]: v.set(cx+dx,y,cz+dz,'bookshelf')
    v.lantern(cx+1,G+1,cz+2,soul=True)
    # P1: biblioteca
    for a in range(0,360,20):
        x=int(round(cx+3*math.cos(math.radians(a)))); z=int(round(cz+3*math.sin(math.radians(a))))
        if (x,z)!=(cx,cz-4):
            for y in range(G+9,G+12): 
                if (x,y,z) not in v.b or v.b[(x,y,z)][0]=='minecraft:air': v.set(x,y,z,'bookshelf')
    v.lantern(cx,G+9,cz+1,soul=True)
    # P2: sala de encantamiento
    v.set(cx,G+17,cz,'enchanting_table')
    for (dx,dz) in [(-2,-2),(2,-2),(-2,2),(2,2),(0,-2),(0,2),(-2,0),(2,0)]:
        v.set(cx+dx,G+17,cz+dz,'bookshelf'); v.set(cx+dx,G+18,cz+dz,'bookshelf')
    # P3: observatorio
    v.set(cx,G+25,cz+2,'amethyst_cluster',{'facing':'up','waterlogged':'false'})
    v.set(cx+2,G+25,cz,'crying_obsidian'); v.set(cx-2,G+25,cz,'crying_obsidian')
    v.lantern(cx,G+25,cz-2,soul=True)
    v.ents.extend([entity('darkrealm:wizard',cx+0.5,G+1,cz+0.5+1)])
    v.ents.append(entity('darkrealm:dark_wizard',cx+0.5,G+25,cz+0.5+1,{'PersistenceRequired':Byte(1)}))
    save(v,'/home/claude/mod/src/main/resources/data/darkrealm/structures/wizard_tower.nbt')

castle(); wizard_tower()
