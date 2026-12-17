package com.darkrealm.entity;

import com.darkrealm.npc.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Realeza pasiva: 0 = rey, 1 = reina, 2 = princesa, 3 = príncipe. Tiene rutina diaria, memoria y diálogos. */
public class RoyalNpcEntity extends PathfinderMob implements KingdomNpc, SkinnedMob {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(RoyalNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(RoyalNpcEntity.class, EntityDataSerializers.INT);
    public static final String[] NAMES = {"king", "queen", "princess", "prince"};

    private WaterAvoidingRandomStrollGoal stroll;
    private NpcRoutine routine;

    public RoyalNpcEntity(EntityType<? extends RoyalNpcEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.stroll = new WaterAvoidingRandomStrollGoal(this, 0.45D);
        this.routine = new NpcRoutine(this, this.stroll, 20, 5);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 0.6D, 0.9D));
        this.goalSelector.addGoal(3, new GreetPlayerGoal(this, 0.55D));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.6D));
        this.goalSelector.addGoal(5, new SocializeGoal(this, 0.5D));
        this.goalSelector.addGoal(6, this.stroll);
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(VARIANT, 0);
        this.entityData.define(SKIN, -1);
    }

    public int getVariant() {
        return Math.floorMod(this.entityData.get(VARIANT), NAMES.length);
    }

    public void setVariant(int v) {
        this.entityData.set(VARIANT, Math.floorMod(v, NAMES.length));
    }

    @Override
    public int getSkin() {
        return this.entityData.get(SKIN);
    }

    @Override
    public String roleKey() {
        return NAMES[getVariant()];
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
        tag.putInt("Variant", getVariant());
        tag.putInt("Skin", getSkin());
        if (routine != null) routine.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("Skin")) this.entityData.set(SKIN, tag.getInt("Skin"));
        if (routine != null) routine.load(tag);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        if (tag == null || !tag.contains("Variant")) {
            int r = this.random.nextInt(100);
            setVariant(r < 12 ? 0 : r < 45 ? 1 : r < 80 ? 2 : 3);
        }
        return data;
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.darkrealm.royal_npc." + NAMES[getVariant()]);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean hurt = super.hurt(src, amount);
        if (hurt && !this.level().isClientSide && src.getEntity() instanceof Player p && !p.isCreative()) {
            // Los caballeros cercanos defienden a la realeza
            for (RoyalKnightEntity k : this.level().getEntitiesOfClass(RoyalKnightEntity.class, this.getBoundingBox().inflate(20.0D))) {
                k.setTarget(p);
            }
        }
        return hurt;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
            ItemStack held = player.getItemInHand(hand);
            if (getVariant() == 2 && PrincessQuest.isBlueFlower(held)) {
                PrincessQuest.giveFlower(this, sp, held);
            } else {
                Dialogue.talk(this, sp);
            }
            this.getNavigation().stop();
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }
}
