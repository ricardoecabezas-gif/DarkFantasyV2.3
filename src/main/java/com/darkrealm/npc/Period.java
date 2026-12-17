package com.darkrealm.npc;

import net.minecraft.world.level.Level;

import java.util.Locale;

/** Momento del día usado por los diálogos y las rutinas. */
public enum Period {
    DAWN, DAY, NIGHT;

    public static Period of(Level level) {
        long t = level.getDayTime() % 24000L;
        if (t >= 22800L || t < 1000L) return DAWN;
        if (t < 12500L) return DAY;
        return NIGHT;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
