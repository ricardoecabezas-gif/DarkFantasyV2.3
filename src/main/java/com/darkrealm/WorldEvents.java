package com.darkrealm;

import com.darkrealm.entity.SkyDragonEntity;
import com.darkrealm.fx.Fx;
import com.darkrealm.invasion.InvasionManager;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.memory.PlayerMemory;
import com.darkrealm.npc.Dialogue;
import com.darkrealm.npc.KingdomNpc;
import com.darkrealm.quest.QuestHandler;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Eventos del mundo: memoria de los NPCs, progreso de encargos, descubrimientos y comandos. */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public final class WorldEvents {
    private WorldEvents() {}

    /** Estructuras que el jugador puede "descubrir" al entrar en ellas. */
    private static final String[] DISCOVERABLE = {"ice_castle", "dark_castle", "castle", "castle_frontier",
            "ruined_fort", "dark_chapel", "watchtower", "wizard_tower"};
    private static final Map<UUID, Long> ATTACK_COOLDOWN = new HashMap<>();

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide) return;
        Entity src = e.getSource().getEntity();
        if (src instanceof ServerPlayer p) {
            QuestHandler.onKill(p, dead);
            // Si el monstruo estaba atacando a un habitante del reino, ese habitante lo recordará.
            if (dead instanceof Mob mob && mob.getTarget() instanceof Mob victim && victim instanceof KingdomNpc && victim.isAlive()) {
                PlayerMemory m = DarkRealmData.get(p.server).of(p);
                String id = victim.getUUID().toString();
                if (!m.helped.contains(id)) {
                    m.addHelped(id);
                    Dialogue.thank(victim, p);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide || !(target instanceof KingdomNpc)) return;
        if (e.getSource().getEntity() instanceof ServerPlayer p && !p.isCreative()) {
            long now = p.level().getGameTime();
            Long last = ATTACK_COOLDOWN.get(p.getUUID());
            if (last == null || now - last > 200L || now < last) {
                ATTACK_COOLDOWN.put(p.getUUID(), now);
                DarkRealmData.get(p.server).of(p).npcAttacks++;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp) || sp.tickCount % 40 != 7) return;
        ServerLevel sl = sp.serverLevel();
        if (sl.dimension() != Level.OVERWORLD || sp.isSpectator()) return;
        PlayerMemory m = DarkRealmData.get(sp.server).of(sp);
        Registry<Structure> reg = sl.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String id : DISCOVERABLE) {
            Structure s = reg.get(DarkRealm.id(id));
            if (s == null) continue;
            if (!sl.structureManager().getStructureWithPieceAt(sp.blockPosition(), s).isValid()) continue;
            if (!m.discovered.contains(id)) {
                m.discovered.add(id);
                boolean legendary = id.equals("ice_castle") || id.equals("dark_castle");
                Fx.title(sp, Component.translatable("structure.darkrealm." + id).withStyle(legendary ? ChatFormatting.AQUA : ChatFormatting.GOLD),
                        Component.translatable("discover.darkrealm.found").withStyle(ChatFormatting.GRAY), 10, 60, 20);
                if (legendary) {
                    sp.sendSystemMessage(Component.translatable("discover.darkrealm.legendary").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
                    sp.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.7F, 0.8F);
                } else {
                    sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.MASTER, 1.0F, 0.8F);
                }
            }
            QuestHandler.onDiscover(sp, id);
            break;
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        ATTACK_COOLDOWN.clear();
        Dialogue.reset();
        BloodMoonHandler.reset();
        InvasionManager.clear();
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("darkrealm")
                .then(Commands.literal("mision")
                        .then(Commands.literal("aceptar").executes(c -> {
                            QuestHandler.accept(c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("otra").executes(c -> {
                            QuestHandler.reroll(c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("abandonar").executes(c -> {
                            QuestHandler.abandon(c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("estado").executes(c -> {
                            QuestHandler.status(c.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("reputacion").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    PlayerMemory m = DarkRealmData.get(p.server).of(p);
                    p.sendSystemMessage(Component.translatable("rep.darkrealm.header").withStyle(ChatFormatting.GOLD));
                    p.sendSystemMessage(Component.translatable("rep.darkrealm.line", m.reputation(), m.questsCompleted,
                            m.questsAbandoned, m.helped.size(), m.invasionsDefended, m.bosses.size(), m.discovered.size())
                            .withStyle(ChatFormatting.GRAY));
                    return 1;
                }))
                .then(Commands.literal("invasion").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    InvasionManager.startNear(p.serverLevel(), p.blockPosition());
                    return 1;
                }))
                .then(Commands.literal("dragon").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    SkyDragonEntity.spawnFor(p.serverLevel(), p);
                    return 1;
                })));
    }
}
