package com.darkrealm.entity;

import com.darkrealm.npc.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Caballero del reino: patrulla de día, monta guardia de noche, protege a la gente y ataca monstruos. */
public class RoyalKnightEntity extends PathfinderMob implements KingdomNpc, SkinnedMob {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(RoyalKnightEntity.class, EntityDataSerializers.INT);

    private WaterAvoidingRandomStrollGoal stroll;
    private NpcRoutine routine;

    public RoyalKnightEntity(EntityType<? extends RoyalKnightEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D);
    }

    @Override
    protected void registerGoals() {
        this.stroll = new WaterAvoidingRandomStrollGoal(this, 0.6D);
        this.routine = new NpcRoutine(this, this.stroll, 24, 10);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, false));
        this.goalSelector.addGoal(3, new GreetPlayerGoal(this, 0.6D));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.7D));
        this.goalSelector.addGoal(5, new SocializeGoal(this, 0.55D));
        this.goalSelector.addGoal(6, this.stroll);
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                le -> le instanceof Enemy && !(le instanceof Creeper)));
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
    public String roleKey() {
        return "knight";
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            if (getSkin() < 0) this.entityData.set(SKIN, this.random.nextInt(1000));
            if (routine != null) routine.tick();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Skin", getSkin());
        if (routine != null) routine.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Skin")) this.entityData.set(SKIN, tag.getInt("Skin"));
        if (routine != null) routine.load(tag);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        // La armadura ya está pintada en la skin: solo llevan arma.
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(this.random.nextInt(4) == 0 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
        if (this.random.nextInt(3) == 0) this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.05F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.05F);
        return data;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide && player instanceof ServerPlayer sp && this.getTarget() == null) {
            Dialogue.talk(this, sp);
            this.getNavigation().stop();
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }
}
