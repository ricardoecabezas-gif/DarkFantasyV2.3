"""Genera las estructuras nuevas de DarkRealm (NBT). Uso: python generar_estructuras_v2.py <carpeta structures>"""
import random, math, sys, os
import nbtlib
from nbtlib import Compound, List, Int, String, Byte, Double, Float, Short

OUT = sys.argv[1] if len(sys.argv) > 1 else '.'

class V:
    def __init__(s, seed, G, pal=None, floor=None):
        s.b = {}; s.ents = []; s.r = random.Random(seed); s.G = G
        s.pal = pal or [('stone_bricks', 34), ('deepslate_bricks', 24), ('mossy_stone_bricks', 14), ('cracked_stone_bricks', 12),
                        ('polished_blackstone_bricks', 8), ('cobbled_deepslate', 8)]
        s.tfloor = 'spruce_planks'
        s.floorpal = floor or [('stone_bricks', 35), ('cobblestone', 20), ('mossy_cobblestone', 15), ('gravel', 10), ('coarse_dirt', 10), ('cobbled_deepslate', 10)]
    def pick(s, pal):
        tot = sum(w for _, w in pal); x = s.r.uniform(0, tot)
        for n, w in pal:
            x -= w
            if x <= 0: return n
        return pal[-1][0]
    def wall(s): return s.pick(s.pal)
    def floorbrick(s): return s.pick(s.floorpal)
    def set(s, x, y, z, name, props=None, nbt=None):
        if not name.startswith('minecraft:'): name = 'minecraft:' + name
        s.b[(x, y, z)] = (name, props or {}, nbt)
    def get(s, x, y, z):
        v = s.b.get((x, y, z)); return v[0] if v else None
    def air(s, x, y, z): s.set(x, y, z, 'air')
    def fill(s, x1, y1, z1, x2, y2, z2, m, props=None):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    s.set(x, y, z, m() if callable(m) else m, props)
    def inc(s, dx, dz, r): return dx * dx + dz * dz <= r * r + 0.8 * r
    def disk(s, cx, cz, y, r, m):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if s.inc(dx, dz, r): s.set(cx + dx, y, cz + dz, m() if callable(m) else m)
    def ring(s, cx, cz, y, r, m):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if s.inc(dx, dz, r) and not s.inc(dx, dz, r - 1): s.set(cx + dx, y, cz + dz, m() if callable(m) else m)
    def cone(s, cx, cz, y, r, m, spire=True):
        j = 0; rad = r + 1
        while rad >= 0:
            for _ in range(2):
                s.disk(cx, cz, y + j, rad, m); j += 1
            rad -= 1
        if spire:
            for k in range(3): s.set(cx, y + j + k, cz, 'iron_bars')
            s.set(cx, y + j + 3, cz, 'lightning_rod', {'facing': 'up', 'powered': 'false', 'waterlogged': 'false'})
        return j
    def stairs(s, x, y, z, mat, facing, half='bottom'):
        s.set(x, y, z, mat, {'facing': facing, 'half': half, 'shape': 'straight', 'waterlogged': 'false'})
    def slab(s, x, y, z, mat, t='bottom'): s.set(x, y, z, mat, {'type': t, 'waterlogged': 'false'})
    def ladder(s, x, y, z, facing): s.set(x, y, z, 'ladder', {'facing': facing, 'waterlogged': 'false'})
    def lantern(s, x, y, z, hang=False, soul=False):
        s.set(x, y, z, 'soul_lantern' if soul else 'lantern', {'hanging': str(hang).lower(), 'waterlogged': 'false'})
    def hanging(s, x, y, z, soul=True, chain=1):
        for k in range(chain): s.set(x, y + 1 + k, z, 'chain', {'axis': 'y', 'waterlogged': 'false'})
        s.lantern(x, y, z, hang=True, soul=soul)
    def candle(s, x, y, z, color='', n=3, lit=True):
        s.set(x, y, z, (color + '_candle') if color else 'candle', {'candles': str(n), 'lit': str(lit).lower(), 'waterlogged': 'false'})
    def chest(s, x, y, z, facing, loot):
        s.set(x, y, z, 'chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'},
              Compound({'id': String('minecraft:chest'), 'LootTable': String(loot)}))
    def barrel(s, x, y, z, loot):
        s.set(x, y, z, 'barrel', {'facing': 'up', 'open': 'false'}, Compound({'id': String('minecraft:barrel'), 'LootTable': String(loot)}))
    def spawner(s, x, y, z, mob, maxnear=4, count=2):
        e = Compound({'entity': Compound({'id': String(mob)})})
        s.set(x, y, z, 'spawner', None, Compound({'id': String('minecraft:mob_spawner'), 'SpawnData': e,
              'SpawnPotentials': List[Compound]([Compound({'weight': Int(1), 'data': Compound({'entity': Compound({'id': String(mob)})})})]),
              'RequiredPlayerRange': Short(16), 'SpawnRange': Short(4), 'MaxNearbyEntities': Short(maxnear),
              'SpawnCount': Short(count), 'MinSpawnDelay': Short(160), 'MaxSpawnDelay': Short(400)}))
    def tower(s, cx, cz, r, y0, h, floors, door=None, roof=None, batt=False, jagged=0, windows=True):
        for y in range(y0, y0 + h + 1):
            s.ring(cx, cz, y, r, s.wall)
            if y > y0: s.disk(cx, cz, y, r - 1, 'air')
        s.disk(cx, cz, y0, r, s.wall)
        if windows:
            for wy in range(y0 + 4, y0 + h - 2, 6):
                for (dx, dz) in [(r, 0), (-r, 0), (0, r), (0, -r)]:
                    s.air(cx + dx, wy, cz + dz); s.air(cx + dx, wy + 1, cz + dz)
        for fy in floors:
            s.disk(cx, cz, fy, r - 1, s.tfloor); s.air(cx, fy, cz - r + 1)
        for y in range(y0 + 1, y0 + h): s.ladder(cx, y, cz - r + 1, 'south')
        if door:
            dx, dz = door
            for k in range(0, 3):
                s.air(cx + dx * r, y0 + 1 + k, cz + dz * r); s.air(cx + dx * (r - 1), y0 + 1 + k, cz + dz * (r - 1))
        if batt:
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    if s.inc(dx, dz, r) and not s.inc(dx, dz, r - 1) and (dx + dz) % 2 == 0:
                        s.set(cx + dx, y0 + h + 1, cz + dz, s.wall())
        if roof and not jagged: s.cone(cx, cz, y0 + h + 1, r, roof)
        if jagged:
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    if s.inc(dx, dz, r):
                        cut = s.r.randint(0, jagged)
                        for y in range(y0 + h - cut + 1, y0 + h + 2): s.air(cx + dx, y, cz + dz)
    def rubble(s, cx, cz, rad, n, mats):
        for _ in range(n):
            x = cx + s.r.randint(-rad, rad); z = cz + s.r.randint(-rad, rad)
            h = s.r.choice([1, 1, 1, 2])
            for k in range(h): s.set(x, s.G + 1 + k, z, s.r.choice(mats))

def entity(id_, x, y, z, extra=None, rot=0.0):
    c = Compound({'id': String(id_), 'Pos': List[Double]([Double(x), Double(y), Double(z)]),
                  'Rotation': List[Float]([Float(rot), Float(0)]), 'PersistenceRequired': Byte(1)})
    if extra:
        for k, v in extra.items(): c[k] = v
    return Compound({'pos': List[Double]([Double(x), Double(y), Double(z)]),
                     'blockPos': List[Int]([Int(int(math.floor(x))), Int(int(math.floor(y))), Int(int(math.floor(z)))]), 'nbt': c})

def save(v, name):
    xs = [k[0] for k in v.b]; ys = [k[1] for k in v.b]; zs = [k[2] for k in v.b]
    sx, sy, sz = max(xs) + 1, max(ys) + 2, max(zs) + 1
    assert min(xs) >= 0 and min(ys) >= 0 and min(zs) >= 0, (name, min(xs), min(ys), min(zs))
    for x in range(sx):
        for z in range(sz):
            for y in range(v.G + 1, sy):
                if (x, y, z) not in v.b: v.air(x, y, z)
    pal = {}; palist = []; blocks = []
    for (x, y, z), (bname, props, nbt) in sorted(v.b.items()):
        key = (bname, tuple(sorted(props.items())))
        if key not in pal:
            pal[key] = len(palist)
            e = Compound({'Name': String(bname)})
            if props: e['Properties'] = Compound({k: String(val) for k, val in props.items()})
            palist.append(e)
        b = Compound({'pos': List[Int]([Int(x), Int(y), Int(z)]), 'state': Int(pal[key])})
        if nbt is not None: b['nbt'] = nbt
        blocks.append(b)
    root = Compound({'size': List[Int]([Int(sx), Int(sy), Int(sz)]), 'palette': List[Compound](palist),
                     'blocks': List[Compound](blocks), 'entities': List[Compound](v.ents), 'DataVersion': Int(3465)})
    path = os.path.join(OUT, name + '.nbt')
    nbtlib.File(root, gzipped=True).save(path)
    print(path, (sx, sy, sz), len(blocks), 'bloques', len(v.ents), 'entidades')

ICE = [('packed_ice', 45), ('snow_block', 20), ('polished_diorite', 15), ('blue_ice', 10), ('diorite', 10)]
ICE_FLOOR = [('snow_block', 40), ('packed_ice', 30), ('blue_ice', 10), ('polished_diorite', 12), ('powder_snow', 4), ('calcite', 4)]

# ======================= RUINAS DEL CASTILLO DE HIELO =======================
def ice_castle():
    G = 8; v = V(9001, G, ICE, ICE_FLOOR); v.tfloor = 'packed_ice'
    v.fill(2, 0, 2, 52, G - 1, 52, v.wall)
    v.fill(3, G, 3, 51, G, 51, v.floorbrick)
    for x in range(4, 51):
        for z in range(4, 51):
            if v.r.random() < 0.45 and v.get(x, G, z) != 'minecraft:powder_snow':
                v.set(x, G + 1, z, 'snow', {'layers': str(v.r.choice([1, 1, 2, 3]))})
    # muralla en ruinas (alturas irregulares y brechas)
    def ruined_wall(xa, za, xb, zb):
        n = 0
        for x in range(min(xa, xb), max(xa, xb) + 1):
            for z in range(min(za, zb), max(za, zb) + 1):
                n += 1
                h = int(5 + 4 * math.sin(n * 0.35) + v.r.randint(-2, 2))
                if v.r.random() < 0.08: h = v.r.randint(0, 2)
                for y in range(G + 1, G + 1 + max(0, h)): v.set(x, y, z, v.wall())
    ruined_wall(4, 4, 50, 5); ruined_wall(4, 49, 50, 50); ruined_wall(4, 4, 5, 50); ruined_wall(49, 4, 50, 50)
    # portón sur
    v.fill(23, G + 1, 4, 31, G + 9, 5, 'air')
    for x in (23, 31):
        for y in range(G + 1, G + 9): v.set(x, y, 4, 'packed_ice'); v.set(x, y, 5, 'packed_ice')
    for x in range(24, 31): v.set(x, G + 8, 4, 'blue_ice')
    for x in (25, 27, 29): v.set(x, G + 7, 4, 'iron_bars', {'east': 'false', 'west': 'false', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
    # torres de las esquinas (una entera, las demás rotas)
    v.tower(7, 7, 4, G, 20, [G + 7, G + 14], door=(1, 0), roof='blue_ice', batt=True)
    v.tower(47, 7, 4, G, 14, [G + 7], door=(-1, 0), jagged=5)
    v.tower(7, 47, 4, G, 7, [], door=(1, 0), jagged=4, windows=False)
    v.tower(47, 47, 4, G, 17, [G + 7, G + 14], door=(-1, 0), jagged=4)
    v.rubble(7, 47, 6, 30, ['packed_ice', 'snow_block', 'polished_diorite'])
    v.rubble(47, 7, 5, 14, ['packed_ice', 'snow_block'])
    v.spawner(7, G + 1, 47, 'darkrealm:frozen_zombie', 4, 2)
    v.chest(9, G + 1, 47, 'west', 'darkrealm:chests/ice_castle')
    for (lx, lz) in [(7, 9), (47, 9)]: v.lantern(lx, G + 1, lz, soul=True)
    # picos de hielo en el patio
    for (px, pz, h) in [(12, 18, 9), (40, 15, 7), (14, 34, 6), (41, 33, 10), (35, 10, 5)]:
        for y in range(G + 1, G + 1 + h):
            r = 1 if y < G + 1 + h * 0.6 else 0
            v.disk(px, pz, y, r, 'packed_ice')
        v.set(px, G + 1 + h, pz, 'blue_ice')
    # fuente congelada
    fx, fz = 27, 15
    v.ring(fx, fz, G + 1, 3, 'polished_diorite'); v.disk(fx, fz, G + 1, 2, 'blue_ice')
    for y in range(G + 2, G + 6): v.set(fx, y, fz, 'packed_ice')
    v.set(fx, G + 6, fz, 'sea_lantern')
    for (a, b) in [(-1, 0), (1, 0), (0, -1), (0, 1)]: v.set(fx + a, G + 5, fz + b, 'ice')
    # camino de la puerta al salón
    for z in range(6, 26):
        for x in range(25, 30):
            v.set(x, G, z, 'blue_ice' if (x + z) % 3 == 0 else 'polished_diorite')
            v.air(x, G + 1, z)
    # ===== SALÓN DEL TRONO (sin techo) =====
    x0, x1, z0, z1 = 16, 38, 26, 48
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x0 + 1, x1 - 1, x1) or z in (z0, z0 + 1, z1 - 1, z1)
            if edge:
                h = 12 - (abs(x - 27) // 4) - v.r.randint(0, 4)
                if v.r.random() < 0.07: h = v.r.randint(2, 4)
                for y in range(G + 1, G + 1 + max(3, h)): v.set(x, y, z, v.wall())
            else:
                v.set(x, G, z, 'polished_diorite' if (x + z) % 2 == 0 else 'packed_ice')
                for y in range(G + 1, G + 14): v.air(x, y, z)
    # ventanales de hielo
    for z in range(30, 46, 4):
        for x in (x0, x0 + 1, x1 - 1, x1):
            for y in range(G + 4, G + 8): v.set(x, y, z, 'ice' if v.r.random() < 0.6 else 'air')
    # entrada
    for x in range(25, 30):
        for y in range(G + 1, G + 7):
            v.air(x, y, z0); v.air(x, y, z0 + 1)
    for x in (24, 30):
        for y in range(G + 1, G + 8): v.set(x, y, z0, 'blue_ice')
    # alfombra
    for z in range(z0 + 2, 43):
        for x in (26, 27, 28): v.set(x, G + 1, z, 'light_blue_carpet')
    # pilares (algunos rotos)
    for x in (20, 34):
        for z in (30, 35, 40):
            h = 10 if v.r.random() < 0.6 else v.r.randint(3, 6)
            for y in range(G + 1, G + 1 + h): v.set(x, y, z, 'packed_ice' if y % 3 else 'polished_diorite')
            if h >= 10: v.set(x, G + 1 + h, z, 'sea_lantern')
            else: v.rubble(x, z, 2, 4, ['packed_ice', 'snow_block'])
    # postes con farolas de alma
    for z in (32, 38):
        for x in (23, 31):
            v.set(x, G + 1, z, 'packed_ice'); v.set(x, G + 2, z, 'packed_ice'); v.lantern(x, G + 3, z, soul=True)
    # estrado y trono
    v.fill(21, G + 1, 42, 33, G + 1, 46, 'blue_ice')
    v.fill(23, G + 2, 44, 31, G + 2, 46, 'packed_ice')
    v.stairs(27, G + 3, 46, 'quartz_stairs', 'south')
    v.fill(26, G + 3, 47, 28, G + 7, 47, 'blue_ice')
    v.fill(27, G + 8, 47, 27, G + 9, 47, 'packed_ice')
    v.set(27, G + 10, 47, 'sea_lantern')
    v.set(26, G + 8, 47, 'packed_ice'); v.set(28, G + 8, 47, 'packed_ice')
    for x in (24, 30):
        v.set(x, G + 3, 46, 'packed_ice'); v.lantern(x, G + 4, 46, soul=True)
    v.chest(22, G + 2, 46, 'north', 'darkrealm:chests/ice_castle')
    v.chest(32, G + 2, 46, 'north', 'darkrealm:chests/ice_castle')
    v.chest(27, G + 1, 20, 'south', 'darkrealm:chests/ice_castle')
    # Jefe y siervos
    v.ents.append(entity('darkrealm:frost_king', 27.5, G + 3, 45.5, None, 180.0))
    for (x, z) in [(24.5, 40.5), (30.5, 40.5)]:
        v.ents.append(entity('darkrealm:frozen_zombie', x, G + 1, z, None, 180.0))
    for (x, z) in [(22.5, 10.5), (32.5, 10.5), (15.5, 24.5), (39.5, 24.5)]:
        v.ents.append(entity('darkrealm:frozen_zombie', x, G + 1, z))
    save(v, 'ice_castle')

# ======================= FORTALEZA DEL CABALLERO CAÍDO =======================
DARK = [('polished_blackstone_bricks', 35), ('cracked_polished_blackstone_bricks', 20), ('blackstone', 18),
        ('deepslate_bricks', 15), ('cobbled_deepslate', 10), ('gilded_blackstone', 2)]
DARK_FLOOR = [('blackstone', 30), ('soul_soil', 20), ('gravel', 15), ('coarse_dirt', 15), ('polished_blackstone', 15), ('soul_sand', 5)]
def dark_castle():
    G = 12; v = V(6666, G, DARK, DARK_FLOOR); v.tfloor = 'crimson_planks'
    v.fill(3, 0, 3, 43, G - 1, 43, v.wall)
    v.fill(5, G, 5, 41, G, 41, v.floorbrick)
    for x in range(7, 40):
        for z in range(7, 40):
            if v.get(x, G, z) == 'minecraft:soul_soil' and v.r.random() < 0.12: v.set(x, G + 1, z, 'soul_fire')
    for (a, b, c, d) in [(5, 5, 41, 6), (5, 40, 41, 41), (5, 5, 6, 41), (40, 5, 41, 41)]:
        v.fill(a, G + 1, b, c, G + 10, d, v.wall)
    for i in range(5, 42):
        if i % 2 == 0:
            for (x, z) in [(i, 5), (i, 41), (5, i), (41, i)]: v.set(x, G + 11, z, v.wall())
    for (cx, cz) in [(7, 7), (39, 7), (7, 39), (39, 39)]:
        v.tower(cx, cz, 4, G, 22, [G + 8, G + 15], door=(1 if cx < 23 else -1, 0), roof='red_nether_bricks', batt=False)
    v.spawner(7, G + 9, 7, 'darkrealm:dark_skeleton', 4, 2)
    v.spawner(39, G + 9, 39, 'darkrealm:dark_skeleton', 4, 2)
    v.chest(39, G + 16, 7, 'south', 'darkrealm:chests/dark_castle')
    # portón sur con rastrillo medio bajado
    v.fill(20, G + 1, 5, 26, G + 7, 6, 'air')
    for x in range(20, 27):
        v.set(x, G + 7, 5, 'iron_bars', {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
        v.set(x, G + 6, 5, 'iron_bars', {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
    for x in (19, 27):
        for y in range(G + 1, G + 9): v.set(x, y, 4, 'polished_blackstone_bricks')
        v.lantern(x, G + 9, 4, soul=True)
    # árboles muertos
    for (tx, tz) in [(12, 14), (33, 30)]:
        for y in range(G + 1, G + 7): v.set(tx, y, tz, 'dark_oak_log', {'axis': 'y'})
        for (dx, dz, dy) in [(1, 0, 5), (2, 0, 6), (-1, 0, 4), (0, 1, 6), (0, -1, 5), (0, -2, 6)]:
            v.set(tx + dx, G + dy, tz + dz, 'dark_oak_log', {'axis': 'x' if dx else 'z'})
    # camino
    for z in range(7, 16):
        for x in range(21, 26): v.set(x, G, z, 'polished_blackstone' if v.r.random() < 0.7 else 'gravel'); v.air(x, G + 1, z)
    # ===== TORREÓN =====
    k0, k1 = 15, 31
    v.fill(k0, G + 1, k0, k1, G + 20, k1, v.wall)
    v.fill(k0 + 2, G + 1, k0 + 2, k1 - 2, G + 19, k1 - 2, 'air')
    for fy in (G, G + 10):
        v.fill(k0 + 2, fy, k0 + 2, k1 - 2, fy, k1 - 2, 'crimson_planks')
    v.fill(k0 + 2, G + 20, k0 + 2, k1 - 2, G + 20, k1 - 2, v.wall)
    half = 9; y = G + 21
    while half >= 0:
        v.fill(23 - half, y, 23 - half, 23 + half, y, 23 + half, 'nether_bricks'); half -= 1; y += 1
    for k in range(4): v.set(23, y + k, 23, 'iron_bars')
    # puerta
    for x in range(22, 25):
        for yy in range(G + 1, G + 5): v.air(x, yy, k0); v.air(x, yy, k0 + 1)
    # ventanas
    for fy in (G + 4, G + 14):
        for i in range(18, 30, 3):
            for (x, z) in [(i, k0), (i, k1), (k0, i), (k1, i)]:
                for yy in (fy, fy + 1):
                    v.set(x, yy, z, 'red_stained_glass' if v.r.random() < 0.6 else 'air')
    # salón del trono
    for z in range(k0 + 2, 28):
        for x in (22, 23, 24): v.set(x, G + 1, z, 'red_carpet')
    for x in (18, 28):
        for z in (19, 23, 27):
            for yy in range(G + 1, G + 10): v.set(x, yy, z, 'polished_basalt', {'axis': 'y'})
    for (x, z) in [(20, 20), (26, 20), (20, 26), (26, 26)]: v.hanging(x, G + 7, z, soul=True, chain=2)
    v.fill(19, G + 1, 27, 27, G + 1, 29, 'polished_blackstone')
    v.fill(21, G + 2, 28, 25, G + 2, 29, 'polished_blackstone_bricks')
    v.stairs(23, G + 3, 29, 'polished_blackstone_stairs', 'south')
    v.fill(23, G + 4, 29, 23, G + 7, 29, 'crying_obsidian')
    v.set(23, G + 8, 29, 'gilded_blackstone')
    for x in (21, 25):
        v.set(x, G + 3, 29, 'polished_blackstone_bricks'); v.candle(x, G + 4, 29, 'red', 4)
    v.chest(19, G + 2, 28, 'east', 'darkrealm:chests/dark_castle')
    v.chest(27, G + 2, 28, 'west', 'darkrealm:chests/dark_castle')
    # escalera interior
    for i in range(9):
        z = 18 + i; yy = G + 1 + i
        for y2 in range(G + 1, yy): v.set(29, y2, z, 'polished_blackstone_bricks')
        v.stairs(29, yy, z, 'polished_blackstone_brick_stairs', 'south')
    for z in range(18, 28): v.air(29, G + 10, z)
    # planta alta: sala de los magos oscuros
    v.set(23, G + 11, 23, 'enchanting_table')
    for (x, z) in [(19, 19), (27, 19), (19, 27)]: v.set(x, G + 11, z, 'bookshelf'); v.set(x, G + 12, z, 'bookshelf')
    v.set(20, G + 11, 22, 'brewing_stand', {'has_bottle_0': 'false', 'has_bottle_1': 'false', 'has_bottle_2': 'false'})
    v.chest(26, G + 11, 27, 'west', 'darkrealm:chests/dark_castle')
    for (x, z) in [(21, 21), (25, 25)]: v.hanging(x, G + 17, z, soul=True, chain=2)
    # Habitantes
    v.ents.append(entity('darkrealm:dark_knight', 23.5, G + 3, 28.5, {'Skin': Int(2)}, 180.0))  # el Caballero Caído
    for (x, z) in [(20.5, 22.5), (26.5, 22.5), (21.5, 12.5), (25.5, 12.5)]:
        v.ents.append(entity('darkrealm:dark_knight', x, G + 1, z))
    v.ents.append(entity('darkrealm:dark_wizard', 22.5, G + 11, 21.5))
    v.ents.append(entity('darkrealm:dark_wizard', 24.5, G + 11, 25.5))
    v.ents.append(entity('darkrealm:skeleton_mage', 12.5, G + 1, 30.5))
    save(v, 'dark_castle')

# ======================= CASTILLO FRONTERIZO =======================
FRONT = [('stone_bricks', 40), ('andesite', 15), ('polished_andesite', 15), ('mossy_stone_bricks', 10), ('cracked_stone_bricks', 10), ('cobblestone', 10)]
FRONT_FLOOR = [('gravel', 20), ('coarse_dirt', 20), ('cobblestone', 25), ('grass_block', 20), ('dirt_path', 15)]
def castle_frontier():
    G = 10; v = V(4242, G, FRONT, FRONT_FLOOR)
    v.fill(3, 0, 3, 39, G - 1, 39, v.wall)
    v.fill(4, G, 4, 38, G, 38, v.floorbrick)
    for (a, b, c, d) in [(5, 5, 37, 6), (5, 36, 37, 37), (5, 5, 6, 37), (36, 5, 37, 37)]:
        v.fill(a, G + 1, b, c, G + 7, d, v.wall)
    for i in range(5, 38):
        if i % 2 == 1:
            for (x, z) in [(i, 5), (i, 37), (5, i), (37, i)]: v.set(x, G + 8, z, v.wall())
    for (cx, cz) in [(7, 7), (35, 7), (7, 35), (35, 35)]:
        v.tower(cx, cz, 3, G, 13, [G + 7], door=(1 if cx < 21 else -1, 0), roof='spruce_planks')
    # puerta
    v.fill(19, G + 1, 5, 23, G + 5, 6, 'air')
    for x in (18, 24):
        for y in range(G + 1, G + 7): v.set(x, y, 4, 'stone_bricks')
        v.lantern(x, G + 7, 4)
    for z in range(7, 16):
        for x in range(19, 24): v.set(x, G, z, 'dirt_path'); v.air(x, G + 1, z)
    # salón central
    h0x, h1x, h0z, h1z = 13, 29, 16, 30
    v.fill(h0x, G + 1, h0z, h1x, G + 12, h1z, v.wall)
    v.fill(h0x + 1, G + 1, h0z + 1, h1x - 1, G + 11, h1z - 1, 'air')
    v.fill(h0x + 1, G, h0z + 1, h1x - 1, G, h1z - 1, 'spruce_planks')
    v.fill(h0x + 1, G + 6, h0z + 1, h1x - 1, G + 6, h1z - 1, 'spruce_planks')
    v.fill(h0x + 1, G + 12, h0z + 1, h1x - 1, G + 12, h1z - 1, 'spruce_planks')
    # tejado escalonado
    y = G + 13; lo, hi = h0x - 1, h1x + 1
    while lo <= hi:
        for z in range(h0z - 1, h1z + 2):
            v.stairs(lo, y, z, 'spruce_stairs', 'east'); v.stairs(hi, y, z, 'spruce_stairs', 'west')
            if lo + 1 >= hi - 1:
                for x in range(lo + 1, hi): v.set(x, y, z, 'spruce_planks')
        for x in range(lo + 1, hi):
            v.set(x, y, h0z, v.wall()); v.set(x, y, h1z, v.wall())
        lo += 1; hi -= 1; y += 1
    # puerta del salón
    for x in range(20, 23):
        for yy in range(G + 1, G + 4): v.air(x, yy, h0z)
    v.lantern(19, G + 4, h0z - 1); v.lantern(23, G + 4, h0z - 1)
    # ventanas
    for i in range(16, 28, 3):
        for yy in (G + 3, G + 4, G + 9, G + 10):
            v.set(h0x, yy, i + 2, 'glass_pane', {'east': 'false', 'west': 'false', 'north': 'true', 'south': 'true', 'waterlogged': 'false'})
            v.set(h1x, yy, i + 2, 'glass_pane', {'east': 'false', 'west': 'false', 'north': 'true', 'south': 'true', 'waterlogged': 'false'})
    # interior planta baja
    for z in range(h0z + 1, h1z - 2):
        for x in (20, 21, 22): v.set(x, G + 1, z, 'red_carpet')
    v.fill(18, G + 1, 27, 24, G + 1, 29, 'polished_andesite')
    v.stairs(21, G + 2, 29, 'spruce_stairs', 'north'); v.set(21, G + 3, 29, 'spruce_planks'); v.set(21, G + 4, 29, 'gold_block')
    for x in (18, 24): v.set(x, G + 2, 29, 'campfire', {'facing': 'south', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    for z in range(19, 26): v.slab(16, G + 1, z, 'spruce_slab'); v.slab(26, G + 1, z, 'spruce_slab')
    for z in (20, 23): v.candle(16, G + 2, z, '', 3); v.candle(26, G + 2, z, '', 3)
    for (x, z) in [(17, 20), (25, 20), (17, 26), (25, 26)]: v.hanging(x, G + 4, z, soul=False, chain=1)
    for i in range(5):
        z = h0z + 2 + i; yy = G + 1 + i
        for y2 in range(G + 1, yy): v.set(h1x - 1, y2, z, 'stone_bricks')
        v.stairs(h1x - 1, yy, z, 'stone_brick_stairs', 'south')
    for z in range(h0z + 2, h0z + 8): v.air(h1x - 1, G + 6, z)
    # planta alta: dormitorios y tesoro
    for (bx, bz) in [(15, 20), (15, 24)]:
        v.set(bx, G + 7, bz, 'red_bed', {'facing': 'south', 'occupied': 'false', 'part': 'foot'})
        v.set(bx, G + 7, bz + 1, 'red_bed', {'facing': 'south', 'occupied': 'false', 'part': 'head'})
    for z in range(18, 29):
        for yy in (G + 7, G + 8): v.set(h0x + 1, yy, z, 'bookshelf') if z % 3 else None
    v.chest(20, G + 7, h1z - 1, 'north', 'darkrealm:chests/castle'); v.chest(22, G + 7, h1z - 1, 'north', 'darkrealm:chests/castle')
    v.lantern(21, G + 7, 22)
    # mercado y pozo
    for (mx, mz, wool) in [(9, 12, 'red_wool'), (9, 20, 'blue_wool'), (31, 13, 'yellow_wool')]:
        for (dx, dz) in [(0, 0), (2, 0), (0, 2), (2, 2)]:
            v.set(mx + dx, G + 1, mz + dz, 'spruce_fence'); v.set(mx + dx, G + 2, mz + dz, 'spruce_fence')
        v.fill(mx, G + 3, mz, mx + 2, G + 3, mz + 2, wool)
        v.barrel(mx + 1, G + 1, mz + 1, 'darkrealm:chests/castle')
    v.ring(31, 26, G + 1, 1, 'cobblestone'); v.set(31, G, 26, 'water', {'level': '0'}); v.air(31, G + 1, 26)
    for (hx, hz) in [(9, 30), (10, 30), (9, 31)]: v.set(hx, G + 1, hz, 'hay_block', {'axis': 'y'})
    # habitantes
    v.ents.append(entity('darkrealm:royal_npc', 21.5, G + 2, 28.5, {'Variant': Int(0)}, 0.0))
    v.ents.append(entity('darkrealm:royal_npc', 19.5, G + 1, 26.5, {'Variant': Int(1)}))
    v.ents.append(entity('darkrealm:royal_npc', 23.5, G + 1, 26.5, {'Variant': Int(2)}))
    v.ents.append(entity('darkrealm:royal_npc', 16.5, G + 7, 22.5, {'Variant': Int(3)}))
    for (x, z) in [(18.5, 9.5), (24.5, 9.5), (19.5, 18.5), (23.5, 18.5)]:
        v.ents.append(entity('darkrealm:royal_knight', x, G + 1, z))
    v.ents.append(entity('darkrealm:wizard', 32.5, G + 1, 17.5))
    for (x, z, var) in [(11.5, 32.5, 3), (13.5, 33.5, 1)]:
        v.ents.append(entity('minecraft:horse', x, G + 1, z, {'Variant': Int(var), 'Tame': Byte(0)}))
    save(v, 'castle_frontier')

# ======================= FUERTE EN RUINAS =======================
def ruined_fort():
    G = 5; v = V(1313, G, [('cobblestone', 30), ('mossy_cobblestone', 30), ('stone_bricks', 15), ('mossy_stone_bricks', 15), ('cracked_stone_bricks', 10)],
             [('grass_block', 40), ('coarse_dirt', 25), ('gravel', 15), ('mossy_cobblestone', 10), ('podzol', 10)])
    v.fill(2, 0, 2, 26, G - 1, 26, v.wall)
    v.fill(3, G, 3, 25, G, 25, v.floorbrick)
    n = 0
    for (a, b, c, d) in [(4, 4, 24, 5), (4, 23, 24, 24), (4, 4, 5, 24), (23, 4, 24, 24)]:
        for x in range(a, c + 1):
            for z in range(b, d + 1):
                n += 1
                h = int(3 + 2.5 * math.sin(n * 0.5) + v.r.randint(-1, 2))
                if v.r.random() < 0.12: h = 0
                for y in range(G + 1, G + 1 + max(0, h)): v.set(x, y, z, v.wall())
    v.fill(12, G + 1, 4, 16, G + 6, 5, 'air')
    v.tower(21, 21, 3, G, 10, [G + 6], door=(-1, 0), jagged=4)
    v.rubble(21, 21, 4, 16, ['cobblestone', 'mossy_cobblestone', 'gravel'])
    v.tower(7, 21, 2, G, 5, [], jagged=3, windows=False)
    # campamento
    v.set(14, G + 1, 14, 'campfire', {'facing': 'north', 'lit': 'false', 'signal_fire': 'false', 'waterlogged': 'false'})
    for (x, z, f) in [(12, 14, 'east'), (16, 14, 'west')]: v.stairs(x, G + 1, z, 'spruce_stairs', f)
    for x in range(8, 12):
        v.set(x, G + 1, 10, 'white_wool' if x % 2 else 'gray_wool')
        v.set(x, G + 2, 11, 'white_wool' if x % 2 else 'gray_wool')
        v.set(x, G + 1, 12, 'white_wool' if x % 2 else 'gray_wool')
    v.chest(9, G + 1, 11, 'south', 'darkrealm:chests/ruined_fort')
    v.chest(21, G + 7, 21, 'south', 'darkrealm:chests/ruined_fort')
    v.set(18, G + 1, 8, 'cobweb'); v.set(6, G + 1, 17, 'cobweb')
    v.ents.append(entity('darkrealm:dark_knight', 14.5, G + 1, 17.5))
    v.ents.append(entity('darkrealm:dark_skeleton', 10.5, G + 1, 18.5))
    v.ents.append(entity('darkrealm:dark_skeleton', 18.5, G + 1, 12.5))
    save(v, 'ruined_fort')

# ======================= ATALAYA =======================
def watchtower():
    G = 5; v = V(777, G, FRONT, [('grass_block', 50), ('coarse_dirt', 25), ('gravel', 25)])
    cx = cz = 7
    v.fill(2, 0, 2, 12, G - 1, 12, v.wall)
    v.disk(cx, cz, G, 5, v.floorbrick)
    v.tower(cx, cz, 3, G, 17, [G + 8], door=(0, 1), batt=False)
    top = G + 18
    v.disk(cx, cz, top, 4, 'spruce_planks')
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if v.inc(dx, dz, 4) and not v.inc(dx, dz, 3):
                v.set(cx + dx, top + 1, cz + dz, 'spruce_fence')
    v.air(cx, top, cz - 2)
    v.ladder(cx, top, cz - 2, 'south')
    for (x, z) in [(cx - 3, cz), (cx + 3, cz)]:
        v.set(x, top + 1, z, 'spruce_fence'); v.set(x, top + 2, z, 'spruce_fence'); v.lantern(x, top + 3, z)
    v.set(cx + 1, top + 1, cz + 1, 'campfire', {'facing': 'north', 'lit': 'false', 'signal_fire': 'false', 'waterlogged': 'false'})
    v.chest(cx + 2, G + 1, cz, 'west', 'darkrealm:chests/watchtower')
    v.set(cx - 2, G + 1, cz + 1, 'barrel', {'facing': 'up', 'open': 'false'})
    for (x, z) in [(cx + 5, cz + 3), (cx + 5, cz + 4)]: v.set(x, G + 1, z, 'hay_block', {'axis': 'y'})
    v.set(cx - 4, G + 1, cz + 4, 'campfire', {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})
    v.ents.append(entity('darkrealm:royal_knight', cx + 0.5, top + 1, cz + 1.5))
    v.ents.append(entity('darkrealm:royal_knight', cx + 2.5, G + 1, cz + 5.5))
    save(v, 'watchtower')

# ======================= CAPILLA PROFANADA =======================
def dark_chapel():
    G = 8; v = V(31337, G, [('deepslate_bricks', 30), ('cracked_deepslate_bricks', 20), ('polished_blackstone_bricks', 20),
                             ('cobbled_deepslate', 15), ('deepslate_tiles', 15)],
             [('podzol', 30), ('coarse_dirt', 30), ('gravel', 20), ('soul_soil', 10), ('mud', 10)])
    v.fill(1, 0, 1, 21, G - 1, 31, v.wall)
    v.fill(2, G, 2, 20, G, 30, v.floorbrick)
    x0, x1, z0, z1 = 4, 18, 6, 28
    v.fill(x0, G + 1, z0, x1, G + 9, z1, v.wall)
    v.fill(x0 + 1, G + 1, z0 + 1, x1 - 1, G + 8, z1 - 1, 'air')
    v.fill(x0 + 1, G, z0 + 1, x1 - 1, G, z1 - 1, 'polished_deepslate')
    # tejado a dos aguas
    y = G + 10; lo, hi = x0 - 1, x1 + 1
    while lo < hi:
        for z in range(z0 - 1, z1 + 2):
            v.stairs(lo, y, z, 'deepslate_tile_stairs', 'east'); v.stairs(hi, y, z, 'deepslate_tile_stairs', 'west')
        for x in range(lo + 1, hi):
            v.set(x, y, z0, v.wall()); v.set(x, y, z1, v.wall())
        lo += 1; hi -= 1; y += 1
    for z in range(z0 - 1, z1 + 2): v.set(lo, y, z, 'deepslate_tiles')
    for i in range(z0 + 3, z1 - 1, 4):
        for yy in range(G + 3, G + 7):
            for x in (x0, x1):
                v.set(x, yy, i, 'black_stained_glass' if v.r.random() < 0.5 else ('red_stained_glass' if v.r.random() < 0.6 else 'air'))
    # puerta (sur) y campanario
    for x in range(10, 13):
        for yy in range(G + 1, G + 5): v.air(x, yy, z1)
    v.tower(11, z1 + 2, 2, G, 14, [G + 7], windows=True, roof='deepslate_tiles')
    for yy in range(G + 1, G + 4): v.air(11, yy, z1 + 1); v.air(11, yy, z1)
    # bancos
    for z in range(z0 + 6, z1 - 2, 2):
        for x in (6, 7, 8, 14, 15, 16): v.stairs(x, G + 1, z, 'dark_oak_stairs', 'south')
    # altar
    v.fill(8, G + 1, z0 + 1, 14, G + 1, z0 + 3, 'polished_blackstone')
    v.fill(10, G + 2, z0 + 1, 12, G + 2, z0 + 2, 'crying_obsidian')
    for x in (10, 12): v.candle(x, G + 3, z0 + 1, 'black', 3)
    v.candle(11, G + 3, z0 + 1, 'red', 4)
    v.set(11, G + 3, z0 + 2, 'wither_skeleton_skull', {'rotation': '8'})
    for (x, z) in [(7, 12), (15, 12), (7, 20), (15, 20)]: v.hanging(x, G + 6, z, soul=True, chain=2)
    for (x, z) in [(5, 7), (17, 7), (5, 27), (17, 27), (9, 15), (13, 22)]: v.set(x, G + 1, z, 'cobweb')
    v.chest(6, G + 1, z0 + 1, 'east', 'darkrealm:chests/dark_chapel')
    # cripta bajo el altar
    v.fill(7, G - 6, z0 + 4, 15, G - 2, z0 + 12, 'air')
    v.fill(7, G - 7, z0 + 4, 15, G - 7, z0 + 12, 'polished_deepslate')
    for yy in range(G - 6, G + 1): v.ladder(11, yy, z0 + 4, 'south')
    v.air(11, G, z0 + 4)
    v.spawner(11, G - 6, z0 + 9, 'darkrealm:dark_skeleton', 4, 2)
    v.chest(8, G - 6, z0 + 11, 'east', 'darkrealm:chests/dark_chapel')
    v.chest(14, G - 6, z0 + 11, 'west', 'darkrealm:chests/dark_chapel')
    for (x, z) in [(8, z0 + 6), (14, z0 + 6)]: v.hanging(x, G - 3, z, soul=True, chain=1)
    v.ents.append(entity('darkrealm:dark_wizard', 11.5, G + 1, z0 + 4.5, None, 180.0))
    v.ents.append(entity('darkrealm:skeleton_mage', 7.5, G + 1, 16.5))
    v.ents.append(entity('darkrealm:skeleton_mage', 15.5, G + 1, 22.5))
    save(v, 'dark_chapel')

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    ice_castle(); dark_castle(); castle_frontier(); ruined_fort(); watchtower(); dark_chapel()
