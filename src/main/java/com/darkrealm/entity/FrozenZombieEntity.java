package com.darkrealm.entity;

import com.darkrealm.fx.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/** Zombi congelado: no arde al sol, congela con cada golpe y estalla en hielo al morir. */
public class FrozenZombieEntity extends Zombie {

    public FrozenZombieEntity(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D);
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(false);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return 0.65F + this.random.nextFloat() * 0.1F;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            le.setTicksFrozen(Math.min(le.getTicksFrozen() + 60, le.getTicksRequiredToFreeze() + 120));
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(4) == 0) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0, 0.01D, 0);
        }
    }

    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (this.level() instanceof ServerLevel sl) {
            Fx.particles(sl, Fx.ICE_BLOCK, this.getX(), this.getY() + 1.0D, this.getZ(), 30, 0.3, 0.6, 0.3, 0.15);
            Fx.particles(sl, ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0D, this.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
            this.playSound(SoundEvents.GLASS_BREAK, 1.0F, 0.7F);
        }
    }
}
