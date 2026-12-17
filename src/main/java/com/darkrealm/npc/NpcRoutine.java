package com.darkrealm.npc;

import com.darkrealm.BloodMoonHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import org.jetbrains.annotations.Nullable;

/**
 * Rutina diaria: de día pasean lejos de su hogar, al amanecer se reúnen cerca,
 * de noche (o con luna de sangre) vuelven a casa y apenas se mueven.
 */
public class NpcRoutine {
    private final PathfinderMob mob;
    @Nullable private final RandomStrollGoal stroll;
    private final int dayRadius;
    private final int nightRadius;
    @Nullable private BlockPos home;

    public NpcRoutine(PathfinderMob mob, @Nullable RandomStrollGoal stroll, int dayRadius, int nightRadius) {
        this.mob = mob;
        this.stroll = stroll;
        this.dayRadius = dayRadius;
        this.nightRadius = nightRadius;
    }

    public void tick() {
        if (mob.tickCount % 40 != 0) return;
        if (home == null) home = mob.blockPosition();
        Period p = Period.of(mob.level());
        int r = switch (p) {
            case DAY -> dayRadius;
            case DAWN -> (dayRadius + nightRadius) / 2;
            case NIGHT -> nightRadius;
        };
        if (BloodMoonHandler.active) r = Math.min(r, nightRadius);
        mob.restrictTo(home, r);
        if (stroll != null) stroll.setInterval(p == Period.NIGHT ? 400 : (p == Period.DAWN ? 180 : 90));
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    public void save(CompoundTag tag) {
        if (home != null) {
            tag.putInt("HomeX", home.getX());
            tag.putInt("HomeY", home.getY());
            tag.putInt("HomeZ", home.getZ());
        }
    }

    public void load(CompoundTag tag) {
        if (tag.contains("HomeX")) {
            home = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }
}
