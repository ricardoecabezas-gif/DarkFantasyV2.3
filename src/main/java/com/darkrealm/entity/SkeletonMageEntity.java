package com.darkrealm.entity;

import com.darkrealm.ModEntities;
import com.darkrealm.fx.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Mago esqueleto: dispara proyectiles sombríos, se teletransporta al recibir daño e invoca esqueletos. */
public class SkeletonMageEntity extends Monster implements RangedAttackMob, Caster {
    private static final EntityDataAccessor<Boolean> CASTING =
            SynchedEntityData.defineId(SkeletonMageEntity.class, EntityDataSerializers.BOOLEAN);
    private int castTicks;
    private int summonCooldown = 200;

    public SkeletonMageEntity(EntityType<? extends SkeletonMageEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 45, 18.0F));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, RoyalKnightEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, RoyalNpcEntity.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CASTING, false);
    }

    @Override
    public boolean isCasting() {
        return this.entityData.get(CASTING);
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource rnd, net.minecraft.world.DifficultyInstance diff) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BONE));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance diff,
                                        MobSpawnType type, @org.jetbrains.annotations.Nullable SpawnGroupData data,
                                        @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        this.populateDefaultEquipmentSlots(level.getRandom(), diff);
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getRandomX(0.5D), this.getY() + 0.1D, this.getRandomZ(0.5D), 0, 0.02D, 0);
            }
            if (isCasting()) {
                this.level().addParticle(ParticleTypes.SCULK_SOUL, this.getRandomX(0.6D), this.getY() + 2.1D, this.getRandomZ(0.6D), 0, 0.04D, 0);
            }
            return;
        }
        if (castTicks > 0 && --castTicks == 0) this.entityData.set(CASTING, false);
        if (summonCooldown > 0) summonCooldown--;
        LivingEntity target = this.getTarget();
        if (summonCooldown <= 0 && target != null && this.level() instanceof ServerLevel sl) {
            summonCooldown = 400 + this.random.nextInt(200);
            int near = sl.getEntitiesOfClass(DarkSkeletonEntity.class, this.getBoundingBox().inflate(16.0D)).size();
            if (near < 3 && this.random.nextFloat() < 0.4F) {
                this.castTicks = 30;
                this.entityData.set(CASTING, true);
                Vec3 at = this.position().add(this.random.nextDouble() * 4 - 2, 0, this.random.nextDouble() * 4 - 2);
                BlockPos bp = BlockPos.containing(at);
                Fx.shadowPortal(sl, Vec3.atBottomCenterOf(bp), () -> {
                    if (this.isAlive()) {
                        Mob m = ModEntities.DARK_SKELETON.get().spawn(sl, bp, MobSpawnType.MOB_SUMMONED);
                        if (m != null) m.setTarget(this.getTarget());
                    }
                });
            }
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        DarkBoltEntity bolt = new DarkBoltEntity(this.level(), this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.4D) - bolt.getY();
        double dz = target.getZ() - this.getZ();
        bolt.shoot(dx, dy, dz, 1.3F, 4.0F);
        this.level().addFreshEntity(bolt);
        this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.6F);
        this.castTicks = 15;
        this.entityData.set(CASTING, true);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean hurt = super.hurt(src, amount);
        if (hurt && this.isAlive() && !this.level().isClientSide && this.random.nextFloat() < 0.25F) blink();
        return hurt;
    }

    private void blink() {
        double ox = this.getX(), oy = this.getY(), oz = this.getZ();
        for (int i = 0; i < 8; i++) {
            double x = ox + (this.random.nextDouble() - 0.5D) * 14.0D;
            double z = oz + (this.random.nextDouble() - 0.5D) * 14.0D;
            double y = oy + (this.random.nextInt(5) - 2);
            if (this.randomTeleport(x, y, z, true)) {
                if (this.level() instanceof ServerLevel sl) {
                    Fx.particles(sl, ParticleTypes.REVERSE_PORTAL, ox, oy + 1, oz, 30, 0.3, 0.8, 0.3, 0.05);
                    Fx.particles(sl, Fx.SHADOW_DUST, this.getX(), this.getY() + 1, this.getZ(), 20, 0.3, 0.8, 0.3, 0.0);
                    sl.playSound(null, ox, oy, oz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F, 0.6F);
                }
                return;
            }
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.75F + this.random.nextFloat() * 0.1F;
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.SKELETON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.SKELETON_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SKELETON_DEATH; }
}
