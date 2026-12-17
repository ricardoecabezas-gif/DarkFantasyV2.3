package com.darkrealm.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Mago maligno (4 skins): lanza bolas de fuego oscuras y maldice con Oscuridad/Debilidad. */
public class DarkWizardEntity extends Monster implements RangedAttackMob, SkinnedMob, Caster {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(DarkWizardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CASTING =
            SynchedEntityData.defineId(DarkWizardEntity.class, EntityDataSerializers.BOOLEAN);
    private int castTicks;

    public DarkWizardEntity(EntityType<? extends DarkWizardEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 34.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 40, 16.0F));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, RoyalKnightEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, RoyalNpcEntity.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKIN, -1);
        this.entityData.define(CASTING, false);
    }

    @Override
    public int getSkin() {
        return this.entityData.get(SKIN);
    }

    @Override
    public boolean isCasting() {
        return this.entityData.get(CASTING);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            if (isCasting()) {
                for (int i = 0; i < 2; i++) {
                    this.level().addParticle(ParticleTypes.WITCH, this.getRandomX(0.6D), this.getY() + 2.1D, this.getRandomZ(0.6D), 0, 0.05D, 0);
                }
            }
        } else {
            if (getSkin() < 0) this.entityData.set(SKIN, this.random.nextInt(1000));
            if (castTicks > 0 && --castTicks == 0) this.entityData.set(CASTING, false);
        }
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
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource rnd, net.minecraft.world.DifficultyInstance diff) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BLAZE_ROD));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.5D) - this.getY(0.5D);
        double dz = target.getZ() - this.getZ();
        SmallFireball fb = new SmallFireball(this.level(), this, dx, dy, dz);
        fb.setPos(fb.getX(), this.getY(0.5D) + 0.5D, fb.getZ());
        this.level().addFreshEntity(fb);
        this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.6F);
        this.castTicks = 20;
        this.entityData.set(CASTING, true);
        if (this.random.nextInt(3) == 0) {
            target.addEffect(new MobEffectInstance(this.random.nextBoolean() ? MobEffects.DARKNESS : MobEffects.WEAKNESS, 100));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }
}
