package com.darkrealm.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.level.Level;

/** Esqueleto oscuro (2 skins), más resistente; también ataca a la gente del reino. */
public class DarkSkeletonEntity extends AbstractSkeleton implements SkinnedMob {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(DarkSkeletonEntity.class, EntityDataSerializers.INT);

    public DarkSkeletonEntity(EntityType<? extends AbstractSkeleton> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ARMOR, 6.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, RoyalKnightEntity.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, RoyalNpcEntity.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKIN, -1);
    }

    @Override
    public int getSkin() {
        return this.entityData.get(SKIN);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide && getSkin() < 0) this.entityData.set(SKIN, this.random.nextInt(1000));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Skin", getSkin());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Skin")) this.entityData.set(SKIN, tag.getInt("Skin"));
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.SKELETON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.SKELETON_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SKELETON_DEATH; }

    @Override
    protected SoundEvent getStepSound() { return SoundEvents.SKELETON_STEP; }
}
