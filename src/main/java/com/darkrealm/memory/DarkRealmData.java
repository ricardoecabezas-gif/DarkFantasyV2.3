package com.darkrealm.memory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Memoria persistente del mundo (se guarda en data/darkrealm_memory.dat del Overworld). */
public class DarkRealmData extends SavedData {
    public static final String NAME = "darkrealm_memory";

    private final Map<UUID, PlayerMemory> players = new HashMap<>();
    /** Nombre del último jugador que derrotó al Rey Helado (vacío si nadie). */
    public String frostKingSlayer = "";
    public int frostKingKills = 0;
    public boolean bloodMoonActive = false;

    public static DarkRealmData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DarkRealmData::load, DarkRealmData::new, NAME);
    }

    public PlayerMemory of(Player player) {
        this.setDirty();
        return players.computeIfAbsent(player.getUUID(), u -> new PlayerMemory());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag ps = new CompoundTag();
        for (Map.Entry<UUID, PlayerMemory> e : players.entrySet()) {
            ps.put(e.getKey().toString(), e.getValue().save());
        }
        tag.put("Players", ps);
        tag.putString("FrostKingSlayer", frostKingSlayer);
        tag.putInt("FrostKingKills", frostKingKills);
        tag.putBoolean("BloodMoon", bloodMoonActive);
        return tag;
    }

    public static DarkRealmData load(CompoundTag tag) {
        DarkRealmData d = new DarkRealmData();
        CompoundTag ps = tag.getCompound("Players");
        for (String key : ps.getAllKeys()) {
            try {
                d.players.put(UUID.fromString(key), PlayerMemory.load(ps.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        d.frostKingSlayer = tag.getString("FrostKingSlayer");
        d.frostKingKills = tag.getInt("FrostKingKills");
        d.bloodMoonActive = tag.getBoolean("BloodMoon");
        return d;
    }
}
