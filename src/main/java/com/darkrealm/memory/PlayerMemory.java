package com.darkrealm.memory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/** Lo que el mundo recuerda de un jugador: encargos, ayudas, hazañas, lugares descubiertos... */
public class PlayerMemory {
    public String questId = "";
    public int questProgress = 0;
    public String offered = "";
    public long offeredTime = 0L;

    public int questsCompleted = 0;
    public int questsAbandoned = 0;
    public int npcAttacks = 0;
    public int invasionsDefended = 0;
    public boolean princessAsked = false;

    /** UUIDs de NPCs a los que el jugador ayudó. */
    public final Set<String> helped = new LinkedHashSet<>();
    /** UUIDs de princesas que recibieron una flor. */
    public final Set<String> flowerGiven = new LinkedHashSet<>();
    /** Estructuras descubiertas (ice_castle, dark_castle, ...). */
    public final Set<String> discovered = new LinkedHashSet<>();
    /** Jefes derrotados (frost_king). */
    public final Set<String> bosses = new LinkedHashSet<>();

    public int reputation() {
        return questsCompleted * 2 + Math.min(helped.size(), 10) * 2 + flowerGiven.size() * 2
                + bosses.size() * 5 + invasionsDefended * 3 - questsAbandoned * 2 - npcAttacks * 3;
    }

    public boolean hasQuest() {
        return !questId.isEmpty();
    }

    public void clearQuest() {
        questId = "";
        questProgress = 0;
    }

    public void addHelped(String id) {
        helped.add(id);
        trim(helped, 64);
    }

    public void addFlower(String id) {
        flowerGiven.add(id);
        trim(flowerGiven, 64);
    }

    private static void trim(Set<String> set, int max) {
        Iterator<String> it = set.iterator();
        while (set.size() > max && it.hasNext()) {
            it.next();
            it.remove();
        }
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Quest", questId);
        t.putInt("Progress", questProgress);
        t.putString("Offered", offered);
        t.putLong("OfferedTime", offeredTime);
        t.putInt("Completed", questsCompleted);
        t.putInt("Abandoned", questsAbandoned);
        t.putInt("NpcAttacks", npcAttacks);
        t.putInt("Invasions", invasionsDefended);
        t.putBoolean("PrincessAsked", princessAsked);
        writeSet(t, "Helped", helped);
        writeSet(t, "Flowers", flowerGiven);
        writeSet(t, "Discovered", discovered);
        writeSet(t, "Bosses", bosses);
        return t;
    }

    public static PlayerMemory load(CompoundTag t) {
        PlayerMemory m = new PlayerMemory();
        m.questId = t.getString("Quest");
        m.questProgress = t.getInt("Progress");
        m.offered = t.getString("Offered");
        m.offeredTime = t.getLong("OfferedTime");
        m.questsCompleted = t.getInt("Completed");
        m.questsAbandoned = t.getInt("Abandoned");
        m.npcAttacks = t.getInt("NpcAttacks");
        m.invasionsDefended = t.getInt("Invasions");
        m.princessAsked = t.getBoolean("PrincessAsked");
        readSet(t, "Helped", m.helped);
        readSet(t, "Flowers", m.flowerGiven);
        readSet(t, "Discovered", m.discovered);
        readSet(t, "Bosses", m.bosses);
        return m;
    }

    private static void writeSet(CompoundTag t, String key, Set<String> set) {
        ListTag list = new ListTag();
        for (String s : set) list.add(StringTag.valueOf(s));
        t.put(key, list);
    }

    private static void readSet(CompoundTag t, String key, Set<String> set) {
        ListTag list = t.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) set.add(list.getString(i));
    }
}
