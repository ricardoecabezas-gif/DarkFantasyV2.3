package com.darkrealm.quest;

import com.darkrealm.memory.PlayerMemory;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Lista de encargos del Mago Errante y sus recompensas. */
public final class Quests {
    private Quests() {}

    public enum Type { KILL, FETCH, DISCOVER }

    public record Def(String id, Type type, List<ResourceLocation> targets, int count, int tier) {
        public MutableComponent title() {
            return Component.translatable("quest.darkrealm.q." + id, count);
        }
    }

    private static Def kill(String id, int count, int tier, String... targets) {
        return new Def(id, Type.KILL, rls(targets), count, tier);
    }

    private static Def fetch(String id, int count, int tier, String item) {
        return new Def(id, Type.FETCH, rls(item), count, tier);
    }

    private static Def discover(String id, int tier, String structure) {
        return new Def(id, Type.DISCOVER, rls(structure), 1, tier);
    }

    private static List<ResourceLocation> rls(String... ids) {
        return Arrays.stream(ids).map(ResourceLocation::new).toList();
    }

    public static final List<Def> ALL = List.of(
            kill("zombies", 15, 1, "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager", "darkrealm:frozen_zombie"),
            kill("skeletons", 12, 1, "minecraft:skeleton", "minecraft:stray", "darkrealm:dark_skeleton"),
            kill("spiders", 10, 1, "minecraft:spider", "minecraft:cave_spider"),
            kill("creepers", 6, 2, "minecraft:creeper"),
            kill("dark_skeletons", 8, 2, "darkrealm:dark_skeleton"),
            kill("dark_knights", 4, 2, "darkrealm:dark_knight"),
            kill("frozen_zombies", 8, 2, "darkrealm:frozen_zombie"),
            kill("endermen", 4, 2, "minecraft:enderman"),
            kill("witches", 2, 2, "minecraft:witch"),
            kill("dark_wizards", 3, 3, "darkrealm:dark_wizard"),
            kill("skeleton_mages", 5, 3, "darkrealm:skeleton_mage"),
            kill("frost_king", 1, 4, "darkrealm:frost_king"),
            fetch("amethyst", 24, 1, "minecraft:amethyst_shard"),
            fetch("blaze_rods", 6, 2, "minecraft:blaze_rod"),
            fetch("phantom_membranes", 4, 2, "minecraft:phantom_membrane"),
            fetch("frost_shards", 8, 2, "darkrealm:frost_shard"),
            fetch("nautilus", 3, 2, "minecraft:nautilus_shell"),
            fetch("ghast_tears", 2, 3, "minecraft:ghast_tear"),
            fetch("echo_shards", 3, 3, "minecraft:echo_shard"),
            fetch("wither_skull", 1, 3, "minecraft:wither_skeleton_skull"),
            fetch("frost_heart", 1, 4, "darkrealm:frost_heart"),
            discover("find_ice_castle", 3, "darkrealm:ice_castle"),
            discover("find_dark_castle", 3, "darkrealm:dark_castle"),
            discover("find_dark_chapel", 2, "darkrealm:dark_chapel"),
            discover("find_ruined_fort", 1, "darkrealm:ruined_fort")
    );

    @Nullable
    public static Def byId(String id) {
        for (Def d : ALL) if (d.id().equals(id)) return d;
        return null;
    }

    public static Def randomFor(PlayerMemory m, RandomSource r, @Nullable String exclude) {
        List<Def> pool = new ArrayList<>();
        for (Def d : ALL) {
            if (d.id().equals(exclude)) continue;
            if (d.tier() >= 4 && m.questsCompleted < 2) continue;
            if (d.type() == Type.DISCOVER && m.discovered.contains(d.targets().get(0).getPath())) continue;
            int weight = switch (d.tier()) {
                case 1 -> 4;
                case 2 -> 4;
                case 3 -> 2;
                default -> 1;
            };
            for (int i = 0; i < weight; i++) pool.add(d);
        }
        if (pool.isEmpty()) return ALL.get(0);
        return pool.get(r.nextInt(pool.size()));
    }

    public static boolean matchesKill(Def d, Entity e) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return key != null && d.targets().contains(key);
    }

    private static boolean matchesItem(Def d, ItemStack s) {
        if (s.isEmpty()) return false;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(s.getItem());
        return key != null && d.targets().contains(key);
    }

    public static int countItems(ServerPlayer p, Def d) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (matchesItem(d, s)) n += s.getCount();
        if (matchesItem(d, p.getOffhandItem())) n += p.getOffhandItem().getCount();
        return n;
    }

    public static void removeItems(ServerPlayer p, Def d, int amount) {
        int left = amount;
        for (ItemStack s : p.getInventory().items) {
            if (left <= 0) break;
            if (matchesItem(d, s)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        ItemStack off = p.getOffhandItem();
        if (left > 0 && matchesItem(d, off)) off.shrink(Math.min(left, off.getCount()));
    }

    private static ItemStack book(Enchantment e, int lvl) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, lvl));
    }

    /** Recompensas "algo buenas", mejores cuanto más alto el nivel. */
    public static List<ItemStack> rewards(int tier, RandomSource r) {
        List<ItemStack> list = new ArrayList<>();
        switch (tier) {
            case 1 -> {
                int k = r.nextInt(3);
                if (k == 0) {
                    list.add(new ItemStack(Items.DIAMOND, 2 + r.nextInt(2)));
                    list.add(new ItemStack(Items.EMERALD, 8 + r.nextInt(8)));
                } else if (k == 1) {
                    Enchantment[] e = {Enchantments.UNBREAKING, Enchantments.BLOCK_EFFICIENCY, Enchantments.FALL_PROTECTION};
                    int[] lv = {3, 5, 4};
                    int i = r.nextInt(e.length);
                    list.add(book(e[i], lv[i]));
                    list.add(new ItemStack(Items.EMERALD, 6));
                } else {
                    list.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 12));
                    list.add(new ItemStack(Items.GOLDEN_APPLE, 1));
                    list.add(new ItemStack(Items.DIAMOND, 1));
                }
            }
            case 2 -> {
                int k = r.nextInt(4);
                if (k == 0) {
                    list.add(new ItemStack(Items.DIAMOND, 4 + r.nextInt(3)));
                } else if (k == 1) {
                    list.add(new ItemStack(Items.GOLDEN_APPLE, 3));
                    list.add(new ItemStack(Items.EMERALD, 12));
                } else if (k == 2) {
                    Enchantment[] e = {Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.SHARPNESS, Enchantments.POWER_ARROWS,
                            Enchantments.MOB_LOOTING, Enchantments.BLOCK_FORTUNE};
                    int[] lv = {4, 5, 5, 3, 3};
                    int i = r.nextInt(e.length);
                    list.add(book(e[i], lv[i]));
                } else {
                    list.add(EnchantmentHelper.enchantItem(r, new ItemStack(Items.DIAMOND_PICKAXE), 25, false));
                }
            }
            case 3 -> {
                int k = r.nextInt(4);
                if (k == 0) list.add(new ItemStack(Items.TOTEM_OF_UNDYING));
                else if (k == 1) list.add(book(Enchantments.MENDING, 1));
                else if (k == 2) list.add(EnchantmentHelper.enchantItem(r, new ItemStack(Items.DIAMOND_SWORD), 30, true));
                else {
                    list.add(new ItemStack(Items.NETHERITE_SCRAP, 2));
                    list.add(new ItemStack(Items.DIAMOND, 3));
                }
                list.add(new ItemStack(Items.EMERALD, 10));
            }
            default -> {
                list.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
                list.add(new ItemStack(Items.NETHERITE_INGOT));
                list.add(book(Enchantments.MENDING, 1));
                list.add(EnchantmentHelper.enchantItem(r, new ItemStack(Items.DIAMOND_CHESTPLATE), 30, true));
            }
        }
        return list;
    }
}
