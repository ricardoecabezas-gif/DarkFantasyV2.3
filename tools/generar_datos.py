import json, os, sys
R = sys.argv[1]  # src/main/resources
D = os.path.join(R, 'data/darkrealm'); A = os.path.join(R, 'assets/darkrealm')
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)

STRUCTS = {
 # id: (G, biome tag, spacing, separation, salt, spawn_overrides)
 'castle':          (14, 'has_castle', 40, 16, 1337421, None),
 'wizard_tower':    (10, 'has_wizard_tower', 32, 12, 9918231, None),
 'castle_frontier': (10, 'has_castle_frontier', 44, 18, 2024101, None),
 'dark_castle':     (12, 'has_dark_castle', 56, 22, 6660666, [('darkrealm:dark_skeleton', 3), ('darkrealm:dark_knight', 1), ('darkrealm:skeleton_mage', 1)]),
 'ice_castle':      (8, 'has_ice_castle', 52, 20, 9001900, [('darkrealm:frozen_zombie', 1)]),
 'ruined_fort':     (5, 'has_ruined_fort', 36, 14, 1313131, None),
 'watchtower':      (5, 'has_watchtower', 30, 12, 7770777, None),
 'dark_chapel':     (8, 'has_dark_chapel', 40, 16, 3133731, [('darkrealm:skeleton_mage', 1), ('darkrealm:dark_skeleton', 2)]),
}
for sid, (G, tag, sp, sep, salt, spawns) in STRUCTS.items():
    ov = {}
    if spawns:
        ov = {"monster": {"bounding_box": "piece", "spawns": [{"type": t, "weight": wgt, "minCount": 1, "maxCount": 2} for t, wgt in spawns]}}
    w(f'{D}/worldgen/structure/{sid}.json', {
        "type": "minecraft:jigsaw", "biomes": f"#darkrealm:{tag}", "step": "surface_structures",
        "spawn_overrides": ov, "terrain_adaptation": "beard_thin", "start_pool": f"darkrealm:{sid}/start",
        "size": 1, "max_distance_from_center": 80, "use_expansion_hack": False,
        "start_height": {"absolute": -(G + 1)}, "project_start_to_heightmap": "WORLD_SURFACE_WG"})
    w(f'{D}/worldgen/structure_set/{sid}.json', {
        "structures": [{"structure": f"darkrealm:{sid}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": sp, "separation": sep, "salt": salt}})
    w(f'{D}/worldgen/template_pool/{sid}/start.json', {
        "name": f"darkrealm:{sid}/start", "fallback": "minecraft:empty",
        "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": f"darkrealm:{sid}",
                                                "processors": "minecraft:empty", "projection": "rigid"}}]})

BT = {
 'has_castle_frontier': ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:forest", "minecraft:flower_forest", "minecraft:birch_forest"],
 'has_dark_castle': ["minecraft:dark_forest", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga", "minecraft:windswept_hills",
                     "minecraft:windswept_gravelly_hills", "minecraft:windswept_forest"],
 'has_ice_castle': ["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_taiga", "minecraft:grove", "minecraft:snowy_slopes"],
 'has_ruined_fort': ["minecraft:plains", "minecraft:savanna", "minecraft:meadow", "minecraft:windswept_hills", "#minecraft:is_forest", "#minecraft:is_taiga"],
 'has_watchtower': ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:savanna", "minecraft:forest", "minecraft:birch_forest", "minecraft:taiga"],
 'has_dark_chapel': ["minecraft:dark_forest", "minecraft:swamp", "minecraft:old_growth_birch_forest", "#minecraft:is_taiga"],
 'frozen_lands': ["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_taiga", "minecraft:grove", "minecraft:snowy_slopes",
                  "minecraft:frozen_peaks", "minecraft:jagged_peaks", "minecraft:frozen_river", "minecraft:snowy_beach"],
}
for t, vals in BT.items():
    w(f'{D}/tags/worldgen/biome/{t}.json', {"values": vals})
w(f'{D}/tags/worldgen/structure/kingdoms.json', {"values": ["darkrealm:castle", "darkrealm:castle_frontier", "darkrealm:watchtower"]})

def spawn_mod(name, biomes, typ, weight, mn, mx):
    w(f'{D}/forge/biome_modifier/{name}.json', {"type": "forge:add_spawns", "biomes": biomes,
      "spawners": {"type": typ, "weight": weight, "minCount": mn, "maxCount": mx}})
spawn_mod('frozen_zombie', '#darkrealm:frozen_lands', 'darkrealm:frozen_zombie', 40, 1, 3)
spawn_mod('skeleton_mage', '#darkrealm:dark_lands', 'darkrealm:skeleton_mage', 6, 1, 1)

# ---------- Loot ----------
def it(name, weight, mn=1, mx=1, extra=None):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    f = []
    if mx != 1 or mn != 1: f.append({"function": "minecraft:set_count", "count": {"min": mn, "max": mx}})
    if extra: f += extra
    if f: e["functions"] = f
    return e
ENCH = lambda lo, hi: [{"function": "minecraft:enchant_with_levels", "levels": {"min": lo, "max": hi}, "treasure": True}]
def chest(name, pools): w(f'{D}/loot_tables/chests/{name}.json', {"type": "minecraft:chest", "pools": pools})
chest('ice_castle', [
 {"rolls": {"min": 4, "max": 7}, "entries": [
   it("darkrealm:frost_shard", 20, 2, 6), it("minecraft:diamond", 8, 1, 4), it("minecraft:emerald", 14, 3, 9),
   it("minecraft:blue_ice", 10, 2, 6), it("minecraft:packed_ice", 10, 4, 12), it("minecraft:golden_apple", 6, 1, 2),
   it("minecraft:experience_bottle", 10, 3, 8), it("minecraft:snowball", 8, 4, 16), it("minecraft:prismarine_crystals", 6, 2, 6)]},
 {"rolls": {"min": 1, "max": 2}, "entries": [
   it("minecraft:book", 4, extra=ENCH(25, 39)), it("minecraft:diamond_sword", 2, extra=ENCH(20, 35)),
   it("minecraft:diamond_chestplate", 2, extra=ENCH(20, 35)), it("minecraft:totem_of_undying", 1),
   it("minecraft:enchanted_golden_apple", 1), it("minecraft:trident", 1, extra=ENCH(15, 30))]}])
chest('dark_castle', [
 {"rolls": {"min": 4, "max": 7}, "entries": [
   it("minecraft:gold_ingot", 16, 3, 9), it("minecraft:diamond", 8, 1, 4), it("minecraft:emerald", 12, 3, 9),
   it("minecraft:obsidian", 8, 2, 6), it("minecraft:ender_pearl", 8, 1, 3), it("minecraft:blaze_rod", 6, 1, 3),
   it("minecraft:experience_bottle", 10, 3, 8), it("minecraft:bone", 10, 4, 12), it("minecraft:netherite_scrap", 2, 1, 2)]},
 {"rolls": {"min": 1, "max": 2}, "entries": [
   it("minecraft:book", 4, extra=ENCH(25, 39)), it("minecraft:netherite_axe", 1, extra=ENCH(15, 30)),
   it("minecraft:diamond_helmet", 2, extra=ENCH(20, 35)), it("minecraft:wither_skeleton_skull", 1),
   it("minecraft:enchanted_golden_apple", 1), it("minecraft:crossbow", 2, extra=ENCH(15, 30))]}])
chest('ruined_fort', [
 {"rolls": {"min": 3, "max": 6}, "entries": [
   it("minecraft:iron_ingot", 18, 2, 7), it("minecraft:gold_nugget", 14, 4, 12), it("minecraft:arrow", 14, 6, 18),
   it("minecraft:bread", 12, 2, 5), it("minecraft:emerald", 8, 1, 4), it("minecraft:diamond", 2, 1, 2),
   it("minecraft:saddle", 4), it("minecraft:iron_sword", 4), it("minecraft:shield", 4), it("minecraft:name_tag", 2)]},
 {"rolls": 1, "entries": [it("minecraft:book", 1, extra=ENCH(10, 25)), {"type": "minecraft:empty", "weight": 2}]}])
chest('watchtower', [
 {"rolls": {"min": 3, "max": 5}, "entries": [
   it("minecraft:arrow", 20, 8, 24), it("minecraft:bread", 14, 2, 6), it("minecraft:cooked_beef", 10, 2, 5),
   it("minecraft:iron_ingot", 12, 1, 5), it("minecraft:emerald", 8, 1, 4), it("minecraft:spyglass", 3),
   it("minecraft:bow", 6), it("minecraft:torch", 12, 4, 12), it("minecraft:map", 3)]}])
chest('dark_chapel', [
 {"rolls": {"min": 3, "max": 6}, "entries": [
   it("minecraft:bone", 14, 3, 10), it("minecraft:candle", 10, 1, 4), it("minecraft:gold_ingot", 10, 1, 5),
   it("minecraft:lapis_lazuli", 12, 3, 10), it("minecraft:experience_bottle", 10, 2, 6), it("minecraft:emerald", 8, 2, 6),
   it("minecraft:ender_pearl", 6, 1, 2), it("minecraft:echo_shard", 2, 1, 2), it("minecraft:soul_lantern", 6, 1, 2)]},
 {"rolls": {"min": 0, "max": 1}, "entries": [
   it("minecraft:book", 3, extra=ENCH(20, 35)), it("minecraft:totem_of_undying", 1), it("minecraft:golden_apple", 3, 1, 2)]}])

def ent(name, pools): w(f'{D}/loot_tables/entities/{name}.json', {"type": "minecraft:entity", "pools": pools})
LOOT = lambda: [{"function": "minecraft:looting_enchant", "count": {"min": 0, "max": 1}}]
ent('frost_king', [
 {"rolls": 1, "entries": [it("darkrealm:frost_heart", 1)]},
 {"rolls": 1, "entries": [it("darkrealm:frost_shard", 1, 4, 8)]},
 {"rolls": 1, "entries": [it("minecraft:diamond", 1, 2, 5)]},
 {"rolls": 1, "entries": [it("minecraft:blue_ice", 1, 4, 10)]}])
ent('frozen_zombie', [
 {"rolls": 1, "entries": [it("minecraft:rotten_flesh", 1, 0, 2, LOOT())]},
 {"rolls": 1, "entries": [it("darkrealm:frost_shard", 1, 0, 1, LOOT())]},
 {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance_with_looting", "chance": 0.05, "looting_multiplier": 0.02}],
  "entries": [it("minecraft:packed_ice", 1, 1, 2)]}])
ent('skeleton_mage', [
 {"rolls": 1, "entries": [it("minecraft:bone", 1, 0, 3, LOOT())]},
 {"rolls": 1, "entries": [it("minecraft:lapis_lazuli", 1, 0, 3, LOOT())]},
 {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance_with_looting", "chance": 0.08, "looting_multiplier": 0.02}],
  "entries": [it("minecraft:ender_pearl", 1)]}])

# ---------- Modelos de ítems ----------
for name in ['frost_heart', 'frost_shard']:
    w(f'{A}/models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"darkrealm:item/{name}"}})
for egg in ['skeleton_mage', 'frozen_zombie', 'frost_king']:
    w(f'{A}/models/item/{egg}_spawn_egg.json', {"parent": "minecraft:item/template_spawn_egg"})
print('data ok')
