package com.darkrealm.invasion;

import com.darkrealm.BloodMoonHandler;
import com.darkrealm.DarkRealm;
import com.darkrealm.ModEntities;
import com.darkrealm.fx.Fx;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.npc.Dialogue;
import com.darkrealm.npc.KingdomNpc;
import com.darkrealm.npc.Lines;
import com.darkrealm.npc.Period;
import com.darkrealm.quest.Quests;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Invasiones de magos esqueleto (y compañía) cuando el jugador está en un reino o una aldea. */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public final class InvasionManager {
    private InvasionManager() {}

    public static final String TAG = "darkrealm_invader";
    private static final TagKey<Structure> KINGDOMS = TagKey.create(Registries.STRUCTURE, DarkRealm.id("kingdoms"));
    private static final List<Invasion> ACTIVE = new ArrayList<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    public enum Settlement { KINGDOM, VILLAGE }

    private static final class Invasion {
        final ServerLevel level;
        final BlockPos center;
        final Settlement type;
        final ServerBossEvent bar;
        final Set<UUID> mobs = new HashSet<>();
        final Set<UUID> participants = new HashSet<>();
        int wave = 0;
        final int totalWaves = 3;
        int waveTotal = 1;
        int pending = 0;
        int nextWaveDelay = 80;
        long age = 0;
        boolean finished = false;

        Invasion(ServerLevel level, BlockPos center, Settlement type) {
            this.level = level;
            this.center = center;
            this.type = type;
            this.bar = new ServerBossEvent(Component.translatable("invasion.darkrealm.bar", 1, 3),
                    BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
            this.bar.setDarkenScreen(true);
        }
    }

    public static void clear() {
        for (Invasion inv : ACTIVE) inv.bar.removeAllPlayers();
        ACTIVE.clear();
        COOLDOWN.clear();
    }

    @Nullable
    public static Settlement settlementAt(ServerLevel sl, BlockPos pos) {
        if (sl.structureManager().getStructureWithPieceAt(pos, KINGDOMS).isValid()) return Settlement.KINGDOM;
        if (sl.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE).isValid()) return Settlement.VILLAGE;
        AABB box = new AABB(pos).inflate(40.0D);
        if (sl.getEntitiesOfClass(Mob.class, box, m -> m instanceof KingdomNpc).size() >= 3) return Settlement.KINGDOM;
        if (sl.getEntitiesOfClass(AbstractVillager.class, box).size() >= 3) return Settlement.VILLAGE;
        return null;
    }

    private static boolean nearInvasion(BlockPos pos, double dist) {
        for (Invasion inv : ACTIVE) if (inv.center.distSqr(pos) < dist * dist) return true;
        return false;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp) || sp.tickCount % 1200 != 600) return;
        ServerLevel sl = sp.serverLevel();
        if (sl.dimension() != Level.OVERWORLD || sp.isSpectator() || sp.isCreative()) return;
        long now = sl.getGameTime();
        Long cd = COOLDOWN.get(sp.getUUID());
        if (cd != null && now < cd) return;
        if (nearInvasion(sp.blockPosition(), 160)) return;
        Settlement s = settlementAt(sl, sp.blockPosition());
        if (s == null) return;
        float chance = BloodMoonHandler.active ? 0.30F : (Period.of(sl) == Period.NIGHT ? 0.07F : 0.025F);
        if (sl.random.nextFloat() < chance) {
            start(sl, sp.blockPosition(), s);
            COOLDOWN.put(sp.getUUID(), now + 24000L);
        }
    }

    /** Usado por el comando /darkrealm invasion. */
    public static void startNear(ServerLevel sl, BlockPos pos) {
        Settlement s = settlementAt(sl, pos);
        start(sl, pos, s == null ? Settlement.KINGDOM : s);
    }

    public static void start(ServerLevel sl, BlockPos center, Settlement type) {
        Invasion inv = new Invasion(sl, center, type);
        ACTIVE.add(inv);
        updatePlayers(inv);
        Component sub = Component.translatable(type == Settlement.KINGDOM ? "invasion.darkrealm.subtitle.kingdom" : "invasion.darkrealm.subtitle.village")
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        for (ServerPlayer p : players(inv, 96)) {
            Fx.title(p, Component.translatable("invasion.darkrealm.title").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), sub, 10, 70, 20);
        }
        Vec3 c = Vec3.atCenterOf(center);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 64.0F, 0.8F);
        Fx.sound(sl, c, SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private static List<ServerPlayer> players(Invasion inv, double radius) {
        Vec3 c = Vec3.atCenterOf(inv.center);
        return inv.level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(c) < radius * radius);
    }

    private static void updatePlayers(Invasion inv) {
        Set<ServerPlayer> near = new HashSet<>(players(inv, 96));
        for (ServerPlayer p : near) {
            inv.bar.addPlayer(p);
            inv.participants.add(p.getUUID());
        }
        for (ServerPlayer p : new ArrayList<>(inv.bar.getPlayers())) {
            if (!near.contains(p)) inv.bar.removePlayer(p);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        for (Invasion inv : new ArrayList<>(ACTIVE)) {
            try {
                tick(inv);
            } catch (Exception ex) {
                inv.finished = true;
                inv.bar.removeAllPlayers();
            }
            if (inv.finished) ACTIVE.remove(inv);
        }
    }

    private static void tick(Invasion inv) {
        inv.age++;
        if (inv.age % 20 == 0) updatePlayers(inv);
        if (inv.age % 10 == 0) {
            inv.mobs.removeIf(id -> {
                Entity en = inv.level.getEntity(id);
                return en == null || !en.isAlive();
            });
        }
        if (inv.mobs.isEmpty() && inv.pending == 0) {
            if (inv.wave >= inv.totalWaves) {
                victory(inv);
                return;
            }
            if (--inv.nextWaveDelay <= 0) {
                spawnWave(inv);
                inv.nextWaveDelay = 100;
            }
        }
        float left = inv.mobs.size() + inv.pending;
        inv.bar.setProgress(Math.max(0.0F, Math.min(1.0F, left / Math.max(1, inv.waveTotal))));
        if (inv.age > 20L * 60L * 7L) retreat(inv);
    }

    private static void spawnWave(Invasion inv) {
        inv.wave++;
        List<EntityType<? extends Mob>> list = new ArrayList<>();
        int extra = Math.max(0, Math.min(3, players(inv, 96).size() - 1));
        switch (inv.wave) {
            case 1 -> {
                add(list, ModEntities.SKELETON_MAGE.get(), 2 + extra);
                add(list, ModEntities.DARK_SKELETON.get(), 3 + extra);
            }
            case 2 -> {
                add(list, ModEntities.SKELETON_MAGE.get(), 3 + extra);
                add(list, ModEntities.DARK_SKELETON.get(), 2 + extra);
                add(list, ModEntities.DARK_KNIGHT.get(), 1);
            }
            default -> {
                add(list, ModEntities.SKELETON_MAGE.get(), 2 + extra);
                add(list, ModEntities.DARK_WIZARD.get(), 1);
                add(list, ModEntities.DARK_KNIGHT.get(), 2);
            }
        }
        if (BloodMoonHandler.active) add(list, ModEntities.DARK_SKELETON.get(), 2);
        inv.waveTotal = list.size();
        inv.bar.setName(Component.translatable("invasion.darkrealm.bar", inv.wave, inv.totalWaves));
        for (ServerPlayer p : players(inv, 96)) {
            p.displayClientMessage(Component.translatable("invasion.darkrealm.wave", inv.wave).withStyle(ChatFormatting.DARK_PURPLE), true);
        }
        Vec3 c = Vec3.atCenterOf(inv.center);
        Fx.sound(inv.level, c, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 32.0F, 1.0F);

        for (EntityType<? extends Mob> type : list) {
            BlockPos pos = findSpawn(inv);
            if (pos == null) continue;
            inv.pending++;
            Vec3 at = Vec3.atBottomCenterOf(pos);
            Fx.shadowPortal(inv.level, at, () -> {
                inv.pending = Math.max(0, inv.pending - 1);
                if (inv.finished) return;
                Mob mob = type.spawn(inv.level, pos, MobSpawnType.EVENT);
                if (mob != null) {
                    mob.setPersistenceRequired();
                    mob.addTag(TAG);
                    mob.restrictTo(inv.center, 40);
                    mob.getNavigation().moveTo(inv.center.getX() + 0.5D, inv.center.getY(), inv.center.getZ() + 0.5D, 1.0D);
                    inv.mobs.add(mob.getUUID());
                }
            });
        }
    }

    private static void add(List<EntityType<? extends Mob>> list, EntityType<? extends Mob> type, int n) {
        for (int i = 0; i < n; i++) list.add(type);
    }

    @Nullable
    private static BlockPos findSpawn(Invasion inv) {
        for (int tries = 0; tries < 10; tries++) {
            double ang = inv.level.random.nextDouble() * Math.PI * 2;
            double dist = 20 + inv.level.random.nextDouble() * 12;
            BlockPos base = BlockPos.containing(inv.center.getX() + Math.cos(ang) * dist, 0, inv.center.getZ() + Math.sin(ang) * dist);
            BlockPos pos = inv.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
            if (!inv.level.getFluidState(pos.below()).isEmpty() || !inv.level.getFluidState(pos).isEmpty()) continue;
            if (!inv.level.isLoaded(pos)) continue;
            return pos;
        }
        return null;
    }

    private static void victory(Invasion inv) {
        inv.finished = true;
        inv.bar.removeAllPlayers();
        DarkRealmData data = DarkRealmData.get(inv.level.getServer());
        Vec3 c = Vec3.atCenterOf(inv.center);
        for (ServerPlayer p : players(inv, 128)) {
            if (!inv.participants.contains(p.getUUID())) continue;
            data.of(p).invasionsDefended++;
            Fx.title(p, Component.translatable("invasion.darkrealm.victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("invasion.darkrealm.victory_sub").withStyle(ChatFormatting.YELLOW), 10, 60, 20);
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 12000, 0));
            Fx.particles(inv.level, ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 50, 0.6, 1.0, 0.6, 0.3);
            List<ItemStack> loot = new ArrayList<>(Quests.rewards(1, p.getRandom()));
            loot.add(new ItemStack(Items.EMERALD, 6 + p.getRandom().nextInt(9)));
            for (ItemStack s : loot) if (!p.getInventory().add(s)) p.drop(s, false);
            // Un habitante cercano celebra la victoria
            List<Mob> npcs = inv.level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32.0D), m -> m instanceof KingdomNpc);
            if (!npcs.isEmpty()) {
                Mob npc = npcs.get(p.getRandom().nextInt(npcs.size()));
                Dialogue.say(npc, p, Lines.random("dialog.darkrealm.memory.defender", p.getRandom()), ParticleTypes.HAPPY_VILLAGER);
            }
        }
        data.setDirty();
        Fx.sound(inv.level, c, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3.0F, 1.0F);
    }

    private static void retreat(Invasion inv) {
        inv.finished = true;
        inv.bar.removeAllPlayers();
        for (UUID id : inv.mobs) {
            Entity en = inv.level.getEntity(id);
            if (en != null) {
                Fx.particles(inv.level, ParticleTypes.LARGE_SMOKE, en.getX(), en.getY() + 1, en.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                en.discard();
            }
        }
        for (ServerPlayer p : players(inv, 128)) {
            p.sendSystemMessage(Component.translatable("invasion.darkrealm.retreat").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
