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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Esquirla de hielo del Rey Helado: daña, congela y ralentiza. */
public class IceShardEntity extends ThrowableItemProjectile {

    public IceShardEntity(EntityType<? extends IceShardEntity> type, Level level) {
        super(type, level);
    }

    public IceShardEntity(Level level, LivingEntity owner) {
        super(ModEntities.ICE_SHARD.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModEntities.FROST_SHARD.get();
    }

    @Override
    protected float getGravity() {
        return 0.005F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else if (this.tickCount > 100) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity e = result.getEntity();
        if (e == this.getOwner() || e instanceof FrozenZombieEntity || e instanceof FrostKingEntity) return;
        e.hurt(this.damageSources().thrown(this, this.getOwner()), 6.0F);
        if (e instanceof LivingEntity le) {
            le.setTicksFrozen(Math.min(le.getTicksFrozen() + 80, le.getTicksRequiredToFreeze() + 160));
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            if (this.level() instanceof ServerLevel sl) {
                Fx.particles(sl, Fx.ICE_BLOCK, this.getX(), this.getY(), this.getZ(), 12, 0.2, 0.2, 0.2, 0.1);
            }
            this.playSound(SoundEvents.GLASS_BREAK, 0.6F, 1.4F);
            this.discard();
        }
    }
}
