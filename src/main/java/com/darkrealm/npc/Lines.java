package com.darkrealm.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;

import java.util.Map;

/** GENERADO por tools/generar_lang.py: cuántas líneas hay de cada tipo de diálogo. */
public final class Lines {
    private Lines() {}

    public static final Map<String, Integer> COUNTS = Map.ofEntries(
            Map.entry("dialog.darkrealm.bloodmoon", 5),
            Map.entry("dialog.darkrealm.critic.bad_rep", 3),
            Map.entry("dialog.darkrealm.critic.generic", 4),
            Map.entry("dialog.darkrealm.critic.night", 2),
            Map.entry("dialog.darkrealm.critic.no_armor", 3),
            Map.entry("dialog.darkrealm.critic.stench", 2),
            Map.entry("dialog.darkrealm.critic.weapon", 2),
            Map.entry("dialog.darkrealm.critic.wounded", 2),
            Map.entry("dialog.darkrealm.greet.hero", 4),
            Map.entry("dialog.darkrealm.greet.king", 3),
            Map.entry("dialog.darkrealm.greet.knight", 3),
            Map.entry("dialog.darkrealm.greet.prince", 3),
            Map.entry("dialog.darkrealm.greet.princess", 3),
            Map.entry("dialog.darkrealm.greet.queen", 3),
            Map.entry("dialog.darkrealm.greet.wizard", 3),
            Map.entry("dialog.darkrealm.king.dawn", 3),
            Map.entry("dialog.darkrealm.king.day", 3),
            Map.entry("dialog.darkrealm.king.night", 3),
            Map.entry("dialog.darkrealm.knight.dawn", 3),
            Map.entry("dialog.darkrealm.knight.day", 3),
            Map.entry("dialog.darkrealm.knight.night", 3),
            Map.entry("dialog.darkrealm.memory.abandon", 3),
            Map.entry("dialog.darkrealm.memory.abandon_wizard", 3),
            Map.entry("dialog.darkrealm.memory.attacker", 3),
            Map.entry("dialog.darkrealm.memory.boss_other", 3),
            Map.entry("dialog.darkrealm.memory.boss_self", 4),
            Map.entry("dialog.darkrealm.memory.defender", 3),
            Map.entry("dialog.darkrealm.memory.found_dark", 3),
            Map.entry("dialog.darkrealm.memory.found_ice", 3),
            Map.entry("dialog.darkrealm.memory.helped", 4),
            Map.entry("dialog.darkrealm.memory.renown", 3),
            Map.entry("dialog.darkrealm.prince.dawn", 3),
            Map.entry("dialog.darkrealm.prince.day", 3),
            Map.entry("dialog.darkrealm.prince.night", 3),
            Map.entry("dialog.darkrealm.princess.dawn", 3),
            Map.entry("dialog.darkrealm.princess.day", 3),
            Map.entry("dialog.darkrealm.princess.flower_again", 2),
            Map.entry("dialog.darkrealm.princess.flower_ask", 2),
            Map.entry("dialog.darkrealm.princess.flower_thanks", 4),
            Map.entry("dialog.darkrealm.princess.night", 3),
            Map.entry("dialog.darkrealm.queen.dawn", 3),
            Map.entry("dialog.darkrealm.queen.day", 3),
            Map.entry("dialog.darkrealm.queen.night", 3),
            Map.entry("dialog.darkrealm.rumor", 8),
            Map.entry("dialog.darkrealm.rumor_known", 3),
            Map.entry("dialog.darkrealm.thanks", 3),
            Map.entry("dialog.darkrealm.wizard.dawn", 3),
            Map.entry("dialog.darkrealm.wizard.day", 3),
            Map.entry("dialog.darkrealm.wizard.night", 3),
            Map.entry("dialog.darkrealm.wizard.quest_intro", 3),
            Map.entry("dialog.darkrealm.wizard.thanks", 3)
    );

    public static int count(String prefix) {
        return COUNTS.getOrDefault(prefix, 0);
    }

    /** Devuelve una línea al azar del tipo indicado, por ejemplo "dialog.darkrealm.king.day". */
    public static MutableComponent random(String prefix, RandomSource rnd, Object... args) {
        int n = Math.max(1, count(prefix));
        return Component.translatable(prefix + "." + rnd.nextInt(n), args);
    }
}
