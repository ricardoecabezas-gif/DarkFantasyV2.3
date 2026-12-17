package com.darkrealm.npc;

import com.darkrealm.BloodMoonHandler;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.memory.PlayerMemory;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Elige qué dice cada NPC según la hora, la luna, los rumores y la memoria del jugador. */
public final class Dialogue {
    private Dialogue() {}

    private static final Map<UUID, Long> LAST_GREET = new HashMap<>();

    public static void reset() {
        LAST_GREET.clear();
    }

    public static String role(Mob mob) {
        return mob instanceof KingdomNpc k ? k.roleKey() : "knight";
    }

    private static ChatFormatting color(String role) {
        return switch (role) {
            case "king" -> ChatFormatting.GOLD;
            case "queen" -> ChatFormatting.LIGHT_PURPLE;
            case "princess" -> ChatFormatting.LIGHT_PURPLE;
            case "prince" -> ChatFormatting.YELLOW;
            case "wizard" -> ChatFormatting.DARK_PURPLE;
            default -> ChatFormatting.AQUA;
        };
    }

    private static SoundEvent voice(String role) {
        return switch (role) {
            case "knight" -> SoundEvents.VINDICATOR_AMBIENT;
            case "wizard" -> SoundEvents.ILLUSIONER_AMBIENT;
            default -> SoundEvents.VILLAGER_AMBIENT;
        };
    }

    private static float pitch(String role) {
        return switch (role) {
            case "king" -> 0.7F;
            case "queen" -> 1.05F;
            case "princess" -> 1.4F;
            case "prince" -> 1.2F;
            case "knight" -> 1.1F;
            default -> 1.0F;
        };
    }

    public static MutableComponent speaker(Mob npc) {
        return npc.getDisplayName().copy().withStyle(color(role(npc)), ChatFormatting.BOLD);
    }

    /** Envía una línea del NPC al jugador con voz y partículas. */
    public static void say(Mob npc, ServerPlayer player, Component line, @Nullable ParticleOptions particle) {
        MutableComponent msg = Component.empty()
                .append(speaker(npc))
                .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                .append(line.copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.WHITE));
        player.sendSystemMessage(msg);
        String role = role(npc);
        float p = pitch(role) + (npc.getRandom().nextFloat() - 0.5F) * 0.1F;
        npc.level().playSound(null, npc.getX(), npc.getY(), npc.getZ(), voice(role), SoundSource.NEUTRAL, 0.8F, p);
        npc.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (particle != null && npc.level() instanceof ServerLevel sl) {
            sl.sendParticles(particle, npc.getX(), npc.getEyeY() + 0.6D, npc.getZ(), 5, 0.35D, 0.2D, 0.35D, 0.02D);
        }
    }

    private static String name(ServerPlayer p) {
        return p.getName().getString();
    }

    /** Clic derecho del jugador sobre un NPC del reino. */
    public static void talk(Mob npc, ServerPlayer player) {
        String role = role(npc);
        RandomSource r = npc.getRandom();
        DarkRealmData data = DarkRealmData.get(player.server);
        PlayerMemory m = data.of(player);
        String id = npc.getUUID().toString();
        String name = name(player);

        if ("princess".equals(role) && !m.flowerGiven.contains(id) && r.nextFloat() < 0.35F) {
            say(npc, player, Lines.random("dialog.darkrealm.princess.flower_ask", r), null);
            player.sendSystemMessage(Component.translatable("quest.darkrealm.princess.hint").withStyle(ChatFormatting.LIGHT_PURPLE));
            m.princessAsked = true;
            return;
        }

        Component line = null;
        ParticleOptions part = null;
        if (BloodMoonHandler.active && r.nextFloat() < 0.5F) {
            line = Lines.random("dialog.darkrealm.bloodmoon", r);
        } else if (m.helped.contains(id) && r.nextFloat() < 0.45F) {
            line = Lines.random("dialog.darkrealm.memory.helped", r, name);
            part = ParticleTypes.HEART;
        } else if (!data.frostKingSlayer.isEmpty() && r.nextFloat() < 0.35F) {
            line = m.bosses.contains("frost_king")
                    ? Lines.random("dialog.darkrealm.memory.boss_self", r, name)
                    : Lines.random("dialog.darkrealm.memory.boss_other", r, data.frostKingSlayer);
            part = ParticleTypes.HAPPY_VILLAGER;
        } else if (m.discovered.contains("ice_castle") && r.nextFloat() < 0.3F) {
            line = Lines.random("dialog.darkrealm.memory.found_ice", r);
        } else if (m.discovered.contains("dark_castle") && r.nextFloat() < 0.25F) {
            line = Lines.random("dialog.darkrealm.memory.found_dark", r);
        } else if (m.questsAbandoned > 0 && r.nextFloat() < ("wizard".equals(role) ? 0.6F : 0.2F)) {
            line = Lines.random("wizard".equals(role) ? "dialog.darkrealm.memory.abandon_wizard" : "dialog.darkrealm.memory.abandon", r);
        } else if (m.npcAttacks > 0 && r.nextFloat() < 0.3F) {
            line = Lines.random("dialog.darkrealm.memory.attacker", r);
            part = ParticleTypes.ANGRY_VILLAGER;
        } else if (m.invasionsDefended > 0 && r.nextFloat() < 0.3F) {
            line = Lines.random("dialog.darkrealm.memory.defender", r);
            part = ParticleTypes.HAPPY_VILLAGER;
        } else if (m.questsCompleted >= 3 && r.nextFloat() < 0.2F) {
            line = Lines.random("dialog.darkrealm.memory.renown", r, name);
        } else if (r.nextFloat() < 0.22F) {
            line = Lines.random(m.discovered.contains("ice_castle") ? "dialog.darkrealm.rumor_known" : "dialog.darkrealm.rumor", r);
        }
        if (line == null) {
            line = Lines.random("dialog.darkrealm." + role + "." + Period.of(npc.level()).key(), r);
        }
        say(npc, player, line, part);
    }

    public static boolean canBeGreeted(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long last = LAST_GREET.get(p.getUUID());
        return last == null || now < last || now - last > 1800L;
    }

    /** El NPC se acercó por su cuenta: saluda o critica según la reputación y el aspecto del jugador. */
    public static void approach(Mob npc, ServerPlayer player) {
        LAST_GREET.put(player.getUUID(), player.level().getGameTime());
        String role = role(npc);
        RandomSource r = npc.getRandom();
        PlayerMemory m = DarkRealmData.get(player.server).of(player);
        String name = name(player);
        int rep = m.reputation();

        if (m.helped.contains(npc.getUUID().toString()) && r.nextBoolean()) {
            say(npc, player, Lines.random("dialog.darkrealm.memory.helped", r, name), ParticleTypes.HEART);
        } else if (rep >= 6) {
            say(npc, player, Lines.random("dialog.darkrealm.greet.hero", r, name), ParticleTypes.HAPPY_VILLAGER);
        } else if (rep <= -3) {
            say(npc, player, Lines.random("dialog.darkrealm.critic.bad_rep", r), ParticleTypes.ANGRY_VILLAGER);
        } else if (r.nextFloat() < 0.55F) {
            say(npc, player, Lines.random("dialog.darkrealm.greet." + role, r, name), null);
        } else {
            say(npc, player, critique(npc, player, role, r), ParticleTypes.ANGRY_VILLAGER);
        }
    }

    private static Component critique(Mob npc, ServerPlayer p, String role, RandomSource r) {
        boolean noArmor = true;
        for (ItemStack s : p.getArmorSlots()) {
            if (!s.isEmpty()) {
                noArmor = false;
                break;
            }
        }
        if (noArmor && r.nextFloat() < 0.7F) return Lines.random("dialog.darkrealm.critic.no_armor", r);
        if (p.getHealth() < p.getMaxHealth() * 0.4F) return Lines.random("dialog.darkrealm.critic.wounded", r);
        if (p.getInventory().contains(new ItemStack(Items.ROTTEN_FLESH)) && r.nextFloat() < 0.6F)
            return Lines.random("dialog.darkrealm.critic.stench", r);
        ItemStack held = p.getMainHandItem();
        if (!"knight".equals(role) && (held.getItem() instanceof SwordItem || held.getItem() instanceof AxeItem) && r.nextFloat() < 0.6F)
            return Lines.random("dialog.darkrealm.critic.weapon", r);
        if (Period.of(npc.level()) == Period.NIGHT && r.nextFloat() < 0.6F)
            return Lines.random("dialog.darkrealm.critic.night", r);
        return Lines.random("dialog.darkrealm.critic.generic", r);
    }

    /** El NPC da las gracias por haberle salvado de un monstruo. */
    public static void thank(Mob npc, ServerPlayer player) {
        say(npc, player, Lines.random("dialog.darkrealm.thanks", npc.getRandom(), name(player)), ParticleTypes.HEART);
    }

    /** Dos NPCs charlando: los jugadores cercanos escuchan rumores. */
    public static void overheard(Mob npc) {
        if (!(npc.level() instanceof ServerLevel sl)) return;
        RandomSource r = npc.getRandom();
        if (r.nextFloat() > 0.5F) return;
        List<ServerPlayer> near = sl.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(npc) < 64.0D);
        if (near.isEmpty()) return;
        Component line = r.nextFloat() < 0.6F
                ? Lines.random("dialog.darkrealm.rumor", r)
                : Lines.random("dialog.darkrealm." + role(npc) + "." + Period.of(npc.level()).key(), r);
        MutableComponent msg = Component.translatable("dialog.darkrealm.overheard").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                .append(npc.getDisplayName().copy().withStyle(ChatFormatting.GRAY))
                .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                .append(line.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        for (ServerPlayer p : near) p.sendSystemMessage(msg);
    }
}
