package com.darkrealm.entity;

import com.darkrealm.ModEntities;
import com.darkrealm.fx.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Proyectil sombrío del mago esqueleto (solo partículas): daño mágico + Wither. */
public class DarkBoltEntity extends ThrowableItemProjectile {

    public DarkBoltEntity(EntityType<? extends DarkBoltEntity> type, Level level) {
        super(type, level);
    }

    public DarkBoltEntity(Level level, LivingEntity owner) {
        super(ModEntities.DARK_BOLT.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.ECHO_SHARD;
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            this.level().addParticle(ParticleTypes.WITCH, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            }
        } else if (this.tickCount > 80) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity e = result.getEntity();
        if (e == this.getOwner() || e instanceof SkeletonMageEntity) return;
        e.hurt(this.damageSources().indirectMagic(this, this.getOwner()), 5.0F);
        if (e instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            if (this.level() instanceof ServerLevel sl) {
                Fx.particles(sl, ParticleTypes.SOUL, this.getX(), this.getY(), this.getZ(), 8, 0.2, 0.2, 0.2, 0.05);
                Fx.particles(sl, Fx.SHADOW_DUST, this.getX(), this.getY(), this.getZ(), 10, 0.3, 0.3, 0.3, 0.0);
            }
            this.playSound(SoundEvents.SOUL_ESCAPE, 1.0F, 0.8F);
            this.discard();
        }
    }
}
