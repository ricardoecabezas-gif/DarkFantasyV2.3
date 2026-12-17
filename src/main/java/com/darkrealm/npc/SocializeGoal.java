package com.darkrealm.npc;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/** Los habitantes se buscan entre ellos para charlar un rato (y a veces se oyen rumores). */
public class SocializeGoal extends Goal {
    private final PathfinderMob mob;
    private final double speed;
    @Nullable private PathfinderMob partner;
    private int timer;
    private int cooldown;
    private boolean whispered;

    public SocializeGoal(PathfinderMob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        this.cooldown = 400 + mob.getRandom().nextInt(1200);
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (mob.level().isClientSide || mob.getTarget() != null || mob.getRandom().nextInt(400) != 0) return false;
        if (Period.of(mob.level()) == Period.NIGHT) return false;
        List<PathfinderMob> list = mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(10.0D),
                e -> e != mob && e instanceof KingdomNpc && e.isAlive() && e.getTarget() == null);
        if (list.isEmpty()) return false;
        partner = list.get(mob.getRandom().nextInt(list.size()));
        return true;
    }

    @Override
    public void start() {
        timer = 160 + mob.getRandom().nextInt(120);
        whispered = false;
        if (partner != null) mob.getNavigation().moveTo(partner, speed);
    }

    @Override
    public boolean canContinueToUse() {
        return timer > 0 && partner != null && partner.isAlive() && mob.getTarget() == null
                && mob.distanceToSqr(partner) < 400.0D;
    }

    @Override
    public void tick() {
        if (partner == null) return;
        timer--;
        mob.getLookControl().setLookAt(partner, 30.0F, 30.0F);
        if (mob.distanceToSqr(partner) > 6.5D) {
            if (timer % 20 == 0) mob.getNavigation().moveTo(partner, speed);
        } else {
            mob.getNavigation().stop();
            partner.getNavigation().stop();
            partner.getLookControl().setLookAt(mob, 30.0F, 30.0F);
            if (!whispered && timer % 40 == 0) {
                whispered = true;
                Dialogue.overheard(mob);
            }
        }
    }

    @Override
    public void stop() {
        partner = null;
        cooldown = 1200 + mob.getRandom().nextInt(1800);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
