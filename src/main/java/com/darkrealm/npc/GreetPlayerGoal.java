package com.darkrealm.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** De vez en cuando un NPC ve al jugador, camina hacia él y lo saluda... o lo critica. */
public class GreetPlayerGoal extends Goal {
    private final PathfinderMob mob;
    private final double speed;
    @Nullable private ServerPlayer target;
    private int timer;
    private int repath;
    private int cooldown;
    private boolean done;

    public GreetPlayerGoal(PathfinderMob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        this.cooldown = 600 + mob.getRandom().nextInt(1800);
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (mob.getTarget() != null || mob.level().isClientSide || mob.getRandom().nextInt(700) != 0) return false;
        Player p = mob.level().getNearestPlayer(mob, 14.0D);
        if (!(p instanceof ServerPlayer sp) || sp.isSpectator() || !mob.hasLineOfSight(sp)) return false;
        if (Period.of(mob.level()) == Period.NIGHT && mob.getRandom().nextFloat() < 0.6F) return false;
        if (!Dialogue.canBeGreeted(sp)) return false;
        this.target = sp;
        return true;
    }

    @Override
    public void start() {
        timer = 260;
        repath = 0;
        done = false;
        if (target != null) mob.getNavigation().moveTo(target, speed);
    }

    @Override
    public boolean canContinueToUse() {
        return !done && timer > 0 && target != null && target.isAlive() && !target.isSpectator()
                && mob.getTarget() == null && mob.distanceToSqr(target) < 900.0D;
    }

    @Override
    public void tick() {
        if (target == null) return;
        timer--;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (mob.distanceToSqr(target) < 10.0D) {
            mob.getNavigation().stop();
            Dialogue.approach(mob, target);
            done = true;
        } else if (--repath <= 0) {
            repath = 15;
            mob.getNavigation().moveTo(target, speed);
        }
    }

    @Override
    public void stop() {
        target = null;
        cooldown = 2400 + mob.getRandom().nextInt(3600);
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
