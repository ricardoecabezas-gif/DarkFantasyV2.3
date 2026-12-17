package com.darkrealm;

import com.darkrealm.entity.SkyDragonEntity;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.net.BloodMoonPacket;
import com.darkrealm.net.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Luna de sangre: aparece al azar al anochecer, tiñe el cielo, invoca hordas oscuras,
 * tiene un 50% de que un dragón carmesí cruce el cielo rugiendo y, si Ice and Fire está instalado, dragones reales.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public class BloodMoonHandler {
    /** Probabilidad por noche (0.0 - 1.0). */
    public static final float CHANCE_PER_NIGHT = 0.20F;
    /** Probabilidad de que el dragón carmesí cruce el cielo durante la luna de sangre (50/50). */
    public static final float SKY_DRAGON_CHANCE = 0.50F;
    /** Probabilidad de un dragón real de Ice and Fire (solo si ese mod está instalado). */
    public static final float DRAGON_CHANCE = 0.35F;

    private static final String[] DRAGON_IDS = {
            "iceandfire:fire_dragon", "iceandfire:ice_dragon", "iceandfire:lightning_dragon"
    };

    public static boolean active = false;
    private static long lastRollDay = -1;
    private static boolean dragonSpawned = false;
    private static boolean skyDragonPending = false;
    private static boolean loaded = false;

    public static void reset() {
        active = false;
        lastRollDay = -1;
        dragonSpawned = false;
        skyDragonPending = false;
        loaded = false;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.level.isClientSide || !(e.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        if (!loaded) {
            loaded = true;
            active = DarkRealmData.get(level.getServer()).bloodMoonActive;
            if (active) broadcast(true);
        }

        long dayTime = level.getDayTime();
        long t = dayTime % 24000L;
        long day = dayTime / 24000L;

        if (!active) {
            if (t >= 13000 && t < 13300 && day != lastRollDay) {
                lastRollDay = day;
                if (level.random.nextFloat() < CHANCE_PER_NIGHT) start(level);
            }
            return;
        }

        if (t < 12900 || t >= 23500) {
            stop(level);
            return;
        }

        if (level.getGameTime() % 100 == 0) {
            spawnHorde(level);
        }
        if (skyDragonPending && t > 14800 && level.getGameTime() % 40 == 0) {
            skyDragonPending = false;
            for (ServerPlayer p : level.players()) {
                if (!p.isSpectator()) SkyDragonEntity.spawnFor(level, p);
            }
        }
        if (!dragonSpawned && t > 14500 && level.getGameTime() % 200 == 0) {
            dragonSpawned = true;
            if (level.random.nextFloat() < DRAGON_CHANCE) spawnDragon(level);
        }
    }

    public static void start(ServerLevel level) {
        active = true;
        dragonSpawned = false;
        skyDragonPending = level.random.nextFloat() < SKY_DRAGON_CHANCE;
        DarkRealmData data = DarkRealmData.get(level.getServer());
        data.bloodMoonActive = true;
        data.setDirty();
        broadcast(true);
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.start")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            p.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 0.5F, 0.5F);
            p.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.0F, 0.6F);
        }
    }

    public static void stop(ServerLevel level) {
        active = false;
        skyDragonPending = false;
        DarkRealmData data = DarkRealmData.get(level.getServer());
        data.bloodMoonActive = false;
        data.setDirty();
        broadcast(false);
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.end")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    private static void broadcast(boolean state) {
        ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new BloodMoonPacket(state));
    }

    private static void spawnHorde(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            AABB box = p.getBoundingBox().inflate(40);
            List<Monster> near = level.getEntitiesOfClass(Monster.class, box);
            if (near.size() > 14) continue;
            for (int i = 0; i < 2; i++) {
                double ang = level.random.nextDouble() * Math.PI * 2;
                double dist = 20 + level.random.nextDouble() * 14;
                BlockPos base = BlockPos.containing(p.getX() + Math.cos(ang) * dist, 0, p.getZ() + Math.sin(ang) * dist);
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
                int r = level.random.nextInt(12);
                EntityType<?> type = r < 5 ? ModEntities.DARK_SKELETON.get()
                        : r < 8 ? ModEntities.DARK_KNIGHT.get()
                        : r < 10 ? ModEntities.SKELETON_MAGE.get()
                        : ModEntities.DARK_WIZARD.get();
                type.spawn(level, pos, MobSpawnType.EVENT);
            }
        }
    }

    private static void spawnDragon(ServerLevel level) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        ServerPlayer target = players.get(level.random.nextInt(players.size()));
        for (int tries = 0; tries < 6; tries++) {
            String id = DRAGON_IDS[level.random.nextInt(DRAGON_IDS.length)];
            ResourceLocation rl = new ResourceLocation(id);
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(rl)) continue;
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
            double ang = level.random.nextDouble() * Math.PI * 2;
            BlockPos base = BlockPos.containing(target.getX() + Math.cos(ang) * 50, 0, target.getZ() + Math.sin(ang) * 50);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base).above(25);
            if (type != null && type.spawn(level, pos, MobSpawnType.EVENT) != null) {
                target.sendSystemMessage(Component.translatable("event.darkrealm.blood_moon.dragon")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new BloodMoonPacket(active));
        }
    }

    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent e) {
        if (active) {
            e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
            e.getEntity().displayClientMessage(Component.translatable("event.darkrealm.blood_moon.no_sleep"), true);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("bloodmoon").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> {
                    start(c.getSource().getServer().overworld());
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    stop(c.getSource().getServer().overworld());
                    return 1;
                }))
                .then(Commands.literal("dragon").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    SkyDragonEntity.spawnFor(p.serverLevel(), p);
                    return 1;
                })));
    }
}
