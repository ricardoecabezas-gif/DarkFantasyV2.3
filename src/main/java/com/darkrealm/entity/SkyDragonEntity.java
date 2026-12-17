package com.darkrealm.entity;

import com.darkrealm.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Dragón carmesí de la luna de sangre: un espectáculo en el cielo.
 * No ataca: cruza por encima del jugador y se aleja hacia el horizonte mientras ruge.
 */
public class SkyDragonEntity extends Entity {
    private static final EntityDataAccessor<Boolean> ROARING =
            SynchedEntityData.defineId(SkyDragonEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int LIFETIME = 560;
    private int roarTicks;

    public SkyDragonEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(ROARING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public boolean isRoaring() {
        return this.entityData.get(ROARING);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = this.getDeltaMovement();
        this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
        if (v.horizontalDistanceSqr() > 1.0E-4D) {
            this.setYRot((float) (Mth.atan2(v.z, v.x) * (180.0D / Math.PI)) - 90.0F);
        }
        if (this.level().isClientSide) {
            clientEffects(v);
        } else {
            if (roarTicks > 0 && --roarTicks == 0) this.entityData.set(ROARING, false);
            if (this.tickCount == 25 || this.tickCount == 140 || this.tickCount == 290 || this.tickCount == 450) roar();
            if (this.tickCount > LIFETIME) this.discard();
        }
    }

    private void roar() {
        roarTicks = 45;
        this.entityData.set(ROARING, true);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE,
                16.0F, 0.5F + this.random.nextFloat() * 0.1F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE,
                10.0F, 0.45F);
    }

    private void clientEffects(Vec3 v) {
        Vec3 fwd = v.lengthSqr() > 1.0E-4D ? v.normalize() : new Vec3(0, 0, 1);
        // Estela de humo y brasas tras la cola
        if (this.tickCount % 2 == 0) {
            Vec3 tail = this.position().subtract(fwd.scale(9.0D)).add(0, 1.5D, 0);
            this.level().addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, true, tail.x, tail.y, tail.z, 0, 0.02D, 0);
            if (this.random.nextInt(3) == 0) {
                this.level().addAlwaysVisibleParticle(ParticleTypes.LAVA, true, tail.x, tail.y, tail.z, 0, 0, 0);
            }
        }
        // Fuego al rugir
        if (isRoaring()) {
            Vec3 head = this.position().add(fwd.scale(11.0D)).add(0, 2.0D, 0);
            for (int i = 0; i < 4; i++) {
                double s = 0.5D + this.random.nextDouble() * 0.6D;
                this.level().addAlwaysVisibleParticle(ParticleTypes.FLAME, true, head.x, head.y, head.z,
                        fwd.x * s + (this.random.nextDouble() - 0.5D) * 0.3D, -0.05D + (this.random.nextDouble() - 0.5D) * 0.2D,
                        fwd.z * s + (this.random.nextDouble() - 0.5D) * 0.3D);
            }
        }
        // Aleteo
        if (this.tickCount % 22 == 0) {
            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE,
                    6.0F, 0.6F + this.random.nextFloat() * 0.1F, false);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSq) {
        return distSq < 640.0D * 640.0D;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    /** Hace que un dragón cruce el cielo sobre el jugador y se aleje. */
    public static void spawnFor(ServerLevel level, ServerPlayer player) {
        if (!level.getEntitiesOfClass(SkyDragonEntity.class, player.getBoundingBox().inflate(300.0D)).isEmpty()) return;
        SkyDragonEntity d = ModEntities.SKY_DRAGON.get().create(level);
        if (d == null) return;
        double ang = level.random.nextDouble() * Math.PI * 2;
        Vec3 dir = new Vec3(Math.cos(ang), 0, Math.sin(ang));
        double y = Math.min(player.getY() + 55 + level.random.nextInt(15), level.getMaxBuildHeight() - 20);
        Vec3 start = player.position().subtract(dir.scale(35.0D));
        d.moveTo(start.x, y, start.z, (float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0F, 0.0F);
        d.setDeltaMovement(dir.x * 1.0D, 0.06D, dir.z * 1.0D);
        level.addFreshEntity(d);
        player.sendSystemMessage(Component.translatable("event.darkrealm.sky_dragon").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }
}
