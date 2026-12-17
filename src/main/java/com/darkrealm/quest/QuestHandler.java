package com.darkrealm.quest;

import com.darkrealm.fx.Fx;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.memory.PlayerMemory;
import com.darkrealm.npc.Dialogue;
import com.darkrealm.npc.Lines;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Lógica de los encargos: ofrecer, aceptar, progreso, entregar y abandonar. */
public final class QuestHandler {
    private QuestHandler() {}

    private static final long OFFER_TIMEOUT = 20L * 60L * 5L;

    private static PlayerMemory mem(ServerPlayer p) {
        return DarkRealmData.get(p.server).of(p);
    }

    private static ChatFormatting tierColor(int tier) {
        return switch (tier) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.AQUA;
            case 3 -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.GOLD;
        };
    }

    private static MutableComponent button(String key, ChatFormatting color, String command, String hoverKey) {
        return Component.translatable(key).withStyle(s -> s.withColor(color).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(hoverKey))));
    }

    /** Agachado + clic derecho sobre el Mago Errante. */
    public static void openBoard(Mob wizard, ServerPlayer p) {
        PlayerMemory m = mem(p);
        if (m.hasQuest()) {
            Quests.Def d = Quests.byId(m.questId);
            if (d != null) {
                if (tryTurnIn(wizard, p)) return;
                showStatus(p, d, m);
                return;
            }
            m.clearQuest();
        }
        Quests.Def d = Quests.randomFor(m, p.getRandom(), null);
        m.offered = d.id();
        m.offeredTime = p.level().getGameTime();
        Dialogue.say(wizard, p, Lines.random("dialog.darkrealm.wizard.quest_intro", p.getRandom()), ParticleTypes.ENCHANT);
        sendOffer(p, d);
    }

    private static void sendOffer(ServerPlayer p, Quests.Def d) {
        p.sendSystemMessage(Component.translatable("quest.darkrealm.header").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        p.sendSystemMessage(Component.literal(" » ").withStyle(ChatFormatting.DARK_GRAY).append(d.title().withStyle(ChatFormatting.GOLD)));
        p.sendSystemMessage(Component.literal("   ").append(Component.translatable("quest.darkrealm.reward_tier." + d.tier()).withStyle(tierColor(d.tier()))));
        p.sendSystemMessage(Component.literal("   ")
                .append(button("quest.darkrealm.accept", ChatFormatting.GREEN, "/darkrealm mision aceptar", "quest.darkrealm.accept.hover"))
                .append(Component.literal("  "))
                .append(button("quest.darkrealm.reroll", ChatFormatting.YELLOW, "/darkrealm mision otra", "quest.darkrealm.reroll.hover")));
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    public static void showStatus(ServerPlayer p, Quests.Def d, PlayerMemory m) {
        int progress = d.type() == Quests.Type.FETCH ? Math.min(Quests.countItems(p, d), d.count()) : m.questProgress;
        p.sendSystemMessage(Component.translatable("quest.darkrealm.status", d.title().withStyle(ChatFormatting.GOLD), progress, d.count())
                .withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.literal("   ")
                .append(button("quest.darkrealm.abandon", ChatFormatting.RED, "/darkrealm mision abandonar", "quest.darkrealm.abandon.hover")));
    }

    /** Pequeña pista al comerciar. */
    public static void hint(Mob wizard, ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("dialog.darkrealm.wizard.hint").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }

    /** Si el encargo está cumplido, entrega la recompensa. */
    public static boolean tryTurnIn(Mob wizard, ServerPlayer p) {
        PlayerMemory m = mem(p);
        if (!m.hasQuest()) return false;
        Quests.Def d = Quests.byId(m.questId);
        if (d == null) {
            m.clearQuest();
            return false;
        }
        boolean ready = d.type() == Quests.Type.FETCH ? Quests.countItems(p, d) >= d.count() : m.questProgress >= d.count();
        if (!ready) return false;
        if (d.type() == Quests.Type.FETCH) Quests.removeItems(p, d, d.count());

        for (ItemStack s : Quests.rewards(d.tier(), p.getRandom())) {
            if (!p.getInventory().add(s)) p.drop(s, false);
        }
        p.giveExperiencePoints(25 * d.tier());
        m.questsCompleted++;
        m.addHelped(wizard.getUUID().toString());
        m.clearQuest();

        Dialogue.say(wizard, p, Lines.random("dialog.darkrealm.wizard.thanks", p.getRandom()), ParticleTypes.HAPPY_VILLAGER);
        p.sendSystemMessage(Component.translatable("quest.darkrealm.turned_in").withStyle(ChatFormatting.GREEN));
        if (wizard.level() instanceof ServerLevel sl) {
            Vec3 w = wizard.position();
            Fx.particles(sl, ParticleTypes.ENCHANT, w.x, w.y + 1.5, w.z, 80, 0.6, 1.0, 0.6, 0.6);
            Fx.particles(sl, ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.5, 0.8, 0.5, 0.25);
            Fx.ring(sl, ParticleTypes.WITCH, w.add(0, 0.1, 0), 1.3, 18, 0);
            Fx.sound(sl, w, SoundEvents.EVOKER_CAST_SPELL, SoundSource.NEUTRAL, 0.8F, 1.3F);
        }
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        return true;
    }

    // ---------------- Comandos ----------------
    public static void accept(ServerPlayer p) {
        PlayerMemory m = mem(p);
        if (m.hasQuest()) {
            Quests.Def cur = Quests.byId(m.questId);
            if (cur != null) {
                p.sendSystemMessage(Component.translatable("quest.darkrealm.already", cur.title()).withStyle(ChatFormatting.YELLOW));
                return;
            }
        }
        Quests.Def d = Quests.byId(m.offered);
        if (d == null || p.level().getGameTime() - m.offeredTime > OFFER_TIMEOUT || p.level().getGameTime() < m.offeredTime) {
            p.sendSystemMessage(Component.translatable("quest.darkrealm.no_offer").withStyle(ChatFormatting.GRAY));
            return;
        }
        m.questId = d.id();
        m.questProgress = 0;
        m.offered = "";
        p.sendSystemMessage(Component.translatable("quest.darkrealm.accepted", d.title().withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.GREEN));
        p.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1.1F);
    }

    public static void reroll(ServerPlayer p) {
        PlayerMemory m = mem(p);
        if (m.offered.isEmpty() || p.level().getGameTime() - m.offeredTime > OFFER_TIMEOUT) {
            p.sendSystemMessage(Component.translatable("quest.darkrealm.no_offer").withStyle(ChatFormatting.GRAY));
            return;
        }
        Quests.Def d = Quests.randomFor(m, p.getRandom(), m.offered);
        m.offered = d.id();
        m.offeredTime = p.level().getGameTime();
        sendOffer(p, d);
    }

    public static void abandon(ServerPlayer p) {
        PlayerMemory m = mem(p);
        if (!m.hasQuest()) {
            p.sendSystemMessage(Component.translatable("quest.darkrealm.none").withStyle(ChatFormatting.GRAY));
            return;
        }
        m.clearQuest();
        m.questsAbandoned++;
        p.sendSystemMessage(Component.translatable("quest.darkrealm.abandoned").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8F, 0.8F);
    }

    public static void status(ServerPlayer p) {
        PlayerMemory m = mem(p);
        Quests.Def d = Quests.byId(m.questId);
        if (d == null) {
            p.sendSystemMessage(Component.translatable("quest.darkrealm.none").withStyle(ChatFormatting.GRAY));
            return;
        }
        showStatus(p, d, m);
    }

    // ---------------- Progreso ----------------
    public static void onKill(ServerPlayer p, LivingEntity dead) {
        PlayerMemory m = mem(p);
        if (!m.hasQuest()) return;
        Quests.Def d = Quests.byId(m.questId);
        if (d == null || d.type() != Quests.Type.KILL || m.questProgress >= d.count() || !Quests.matchesKill(d, dead)) return;
        m.questProgress++;
        p.displayClientMessage(Component.translatable("quest.darkrealm.progress", d.title(), m.questProgress, d.count())
                .withStyle(ChatFormatting.GOLD), true);
        if (m.questProgress >= d.count()) complete(p);
    }

    public static void onDiscover(ServerPlayer p, String structureId) {
        PlayerMemory m = mem(p);
        if (!m.hasQuest()) return;
        Quests.Def d = Quests.byId(m.questId);
        if (d == null || d.type() != Quests.Type.DISCOVER || m.questProgress >= d.count()) return;
        if (!d.targets().get(0).getPath().equals(structureId)) return;
        m.questProgress = d.count();
        complete(p);
    }

    private static void complete(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("quest.darkrealm.complete").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
    }
}
