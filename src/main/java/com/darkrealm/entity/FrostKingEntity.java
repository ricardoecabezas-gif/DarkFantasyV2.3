package com.darkrealm.entity;

import com.darkrealm.ModEntities;
import com.darkrealm.fx.Fx;
import com.darkrealm.fx.FxScheduler;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.memory.PlayerMemory;
import com.darkrealm.quest.QuestHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * El Rey Helado: duerme en su trono hasta que un jugador se acerca, pronuncia un diálogo épico,
 * invoca zombis congelados con círculos mágicos y lucha con esquirlas, ondas de choque y ventiscas.
 */
public class FrostKingEntity extends Monster implements Caster {
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(FrostKingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CASTING =
            SynchedEntityData.defineId(FrostKingEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int DORMANT = 0, SPEAKING = 1, FIGHTING = 2, ENRAGED = 3;

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.darkrealm.frost_king"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> minions = new HashSet<>();
    private final Set<UUID> participants = new HashSet<>();
    private int dialogueTick;
    private int abilityCooldown = 60;
    private int slamWindup;
    private int blizzardTicks;
    private int castTicks;

    public FrostKingEntity(EntityType<? extends FrostKingEntity> type, Level level) {
        super(type, level);
        this.xpReward = 400;
        this.setPersistenceRequired();
        this.bossEvent.setDarkenScreen(true);
        this.bossEvent.setCreateWorldFog(true);
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true) {
            @Override
            public boolean canUse() {
                return isAwake() && slamWindup <= 0 && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isAwake() && slamWindup <= 0 && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, DORMANT);
        this.entityData.define(CASTING, false);
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    private void setPhase(int p) {
        this.entityData.set(PHASE, p);
        this.bossEvent.setVisible(p >= SPEAKING);
    }

    public boolean isAwake() {
        return getPhase() >= FIGHTING;
    }

    @Override
    public boolean isCasting() {
        return this.entityData.get(CASTING) || getPhase() == SPEAKING;
    }

    private void cast(int ticks) {
        this.castTicks = Math.max(this.castTicks, ticks);
        this.entityData.set(CASTING, true);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, diff, type, data, tag);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setHoverName(Component.literal("Glaciar Eterno").withStyle(ChatFormatting.AQUA));
        this.setItemSlot(EquipmentSlot.MAINHAND, sword);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        return data;
    }

    // ---------------- Barra de jefe ----------------
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    // ---------------- Inmunidades ----------------
    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        if (getPhase() == DORMANT) {
            if (!this.level().isClientSide && src.getEntity() instanceof Player) beginDialogue();
            return false;
        }
        if (getPhase() == SPEAKING) return false;
        if (src.is(DamageTypes.FREEZE)) return false;
        if (src.getEntity() instanceof FrozenZombieEntity) return false;
        if (src.is(DamageTypeTags.IS_FIRE)) amount *= 1.6F;
        if (src.getEntity() instanceof ServerPlayer sp) participants.add(sp.getUUID());
        return super.hurt(src, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            le.setTicksFrozen(Math.min(le.getTicksFrozen() + 100, le.getTicksRequiredToFreeze() + 200));
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            if (this.level() instanceof ServerLevel sl) {
                Fx.particles(sl, Fx.ICE_BLOCK, le.getX(), le.getY() + 1, le.getZ(), 15, 0.3, 0.5, 0.3, 0.1);
            }
        }
        return hit;
    }

    // ---------------- Lógica principal ----------------
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            int n = getPhase() == DORMANT ? 1 : 3;
            for (int i = 0; i < n; i++) {
                this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(1.2D), this.getRandomY(), this.getRandomZ(1.2D), 0, -0.02D, 0);
            }
            if (isCasting() && this.random.nextInt(2) == 0) {
                this.level().addParticle(ParticleTypes.END_ROD, this.getRandomX(0.8D), this.getY() + 2.8D, this.getRandomZ(0.8D), 0, 0.03D, 0);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (castTicks > 0 && --castTicks == 0) this.entityData.set(CASTING, false);

        int phase = getPhase();
        if (phase == DORMANT) {
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            this.getNavigation().stop();
            if (this.tickCount % 10 == 0) {
                Player p = this.level().getNearestPlayer(this, 13.0D);
                if (p != null && !p.isSpectator() && this.hasLineOfSight(p)) beginDialogue();
            }
            return;
        }
        if (phase == SPEAKING) {
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            this.getNavigation().stop();
            this.setTarget(null);
            Player p = this.level().getNearestPlayer(this, 40.0D);
            if (p != null) this.getLookControl().setLookAt(p, 30.0F, 30.0F);
            tickDialogue(sl);
            return;
        }

        if (phase == FIGHTING && this.getHealth() < this.getMaxHealth() * 0.5F) enrage(sl);
        if (this.tickCount % 40 == 0) minions.removeIf(id -> {
            Entity en = sl.getEntity(id);
            return en == null || !en.isAlive();
        });

        if (slamWindup > 0) {
            tickSlam(sl);
            return;
        }
        if (blizzardTicks > 0) tickBlizzard(sl);
        if (abilityCooldown > 0) {
            abilityCooldown--;
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;
        int roll = this.random.nextInt(getPhase() == ENRAGED ? 5 : 4);
        double d = this.distanceToSqr(target);
        if (d > 144.0D || roll == 0) {
            iceShards(sl, target);
            abilityCooldown = getPhase() == ENRAGED ? 50 : 70;
        } else if (roll == 1 || roll == 4) {
            slamWindup = 24;
            cast(24);
            this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 0.6F, 1.8F);
            abilityCooldown = 100;
        } else if (roll == 2 && minions.size() < 6) {
            summonMinions(sl, 2 + this.random.nextInt(2));
            abilityCooldown = 160;
        } else if (blizzardTicks <= 0) {
            blizzardTicks = 100;
            cast(30);
            Fx.sound(sl, this.position(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.8F, 0.6F);
            abilityCooldown = 140;
        } else {
            iceShards(sl, target);
            abilityCooldown = 60;
        }
    }

    // ---------------- Diálogo épico ----------------
    private List<ServerPlayer> audience(ServerLevel sl, double radius) {
        return sl.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(this) < radius * radius);
    }

    public void beginDialogue() {
        if (getPhase() != DORMANT || !(this.level() instanceof ServerLevel sl)) return;
        setPhase(SPEAKING);
        dialogueTick = 0;
        for (ServerPlayer p : audience(sl, 64)) this.bossEvent.addPlayer(p);
        Fx.sound(sl, this.position(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void line(ServerLevel sl, int i, boolean title) {
        MutableComponent text = Component.translatable("boss.darkrealm.frost_king.line." + i);
        for (ServerPlayer p : audience(sl, 48)) {
            p.sendSystemMessage(Component.empty()
                    .append(this.getDisplayName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(text.copy().withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC)));
            if (title) Fx.title(p, Component.literal(""), text.copy().withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC), 5, 60, 10);
        }
    }

    private void tickDialogue(ServerLevel sl) {
        int t = dialogueTick++;
        Vec3 c = this.position();
        // Espiral de nieve que envuelve al rey mientras habla
        double a = t * 0.3;
        for (int k = 0; k < 3; k++) {
            double ang = a + k * (Math.PI * 2 / 3);
            double h = (t % 40) / 40.0 * 3.0;
            Fx.particles(sl, ParticleTypes.SNOWFLAKE, c.x + Math.cos(ang) * 1.6, c.y + h, c.z + Math.sin(ang) * 1.6, 1, 0, 0, 0, 0);
        }
        if (t % 4 == 0) Fx.ring(sl, Fx.ICE_DUST, c.add(0, 0.1, 0), 2.5, 20, a * 0.5);

        switch (t) {
            case 0 -> line(sl, 0, true);
            case 70 -> {
                line(sl, 1, true);
                Fx.sound(sl, c, SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.5F);
            }
            case 150 -> {
                line(sl, 2, true);
                Fx.sound(sl, c, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.5F, 0.5F);
            }
            case 225 -> {
                line(sl, 3, true);
                cast(80);
                Fx.sound(sl, c, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0F, 0.6F);
                summonMinions(sl, 4);
            }
            case 275 -> awaken(sl);
            default -> {
            }
        }
    }

    private void awaken(ServerLevel sl) {
        setPhase(FIGHTING);
        Vec3 c = this.position();
        for (ServerPlayer p : audience(sl, 64)) {
            Fx.title(p, Component.translatable("boss.darkrealm.frost_king.title").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    Component.translatable("boss.darkrealm.frost_king.subtitle").withStyle(ChatFormatting.DARK_AQUA), 10, 70, 20);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
            this.bossEvent.addPlayer(p);
        }
        Fx.particles(sl, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        Fx.particles(sl, ParticleTypes.FLASH, c.x, c.y + 1.5, c.z, 2, 0, 0, 0, 0);
        Fx.particles(sl, Fx.ICE_BLOCK, c.x, c.y + 1.5, c.z, 160, 1.5, 1.5, 1.5, 0.35);
        Fx.particles(sl, ParticleTypes.SNOWFLAKE, c.x, c.y + 1.5, c.z, 220, 3.0, 2.0, 3.0, 0.15);
        expandingRing(sl, c, 10, 12, Fx.ICE_DUST);
        Fx.sound(sl, c, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4F, 0.7F);
        Fx.sound(sl, c, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        Fx.sound(sl, c, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 0.8F, 1.5F);
        // Empuja a los jugadores cercanos
        for (ServerPlayer p : audience(sl, 7)) {
            Vec3 away = p.position().subtract(c).normalize().scale(1.4D);
            p.setDeltaMovement(away.x, 0.6D, away.z);
            p.hurtMarked = true;
        }
    }

    private void enrage(ServerLevel sl) {
        setPhase(ENRAGED);
        Vec3 c = this.position();
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.33D);
        for (ServerPlayer p : audience(sl, 48)) {
            p.sendSystemMessage(Component.empty()
                    .append(this.getDisplayName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("boss.darkrealm.frost_king.enrage").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
            Fx.title(p, Component.literal(""), Component.translatable("boss.darkrealm.frost_king.enrage").withStyle(ChatFormatting.RED), 5, 50, 10);
        }
        this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
        cast(40);
        Fx.sound(sl, c, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.6F);
        Fx.sound(sl, c, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.9F);
        Fx.particles(sl, ParticleTypes.SNOWFLAKE, c.x, c.y + 1.5, c.z, 200, 2.5, 2.0, 2.5, 0.2);
        expandingRing(sl, c, 12, 14, ParticleTypes.SNOWFLAKE);
        summonMinions(sl, 4);
        blizzardTicks = 120;
    }

    // ---------------- Habilidades ----------------
    private void iceShards(ServerLevel sl, LivingEntity target) {
        cast(15);
        Vec3 eye = this.getEyePosition();
        Vec3 dir = target.getEyePosition().subtract(eye).normalize();
        int count = getPhase() == ENRAGED ? 7 : 5;
        for (int i = 0; i < count; i++) {
            double off = (i - (count - 1) / 2.0) * 0.18;
            double cos = Math.cos(off), sin = Math.sin(off);
            double dx = dir.x * cos - dir.z * sin;
            double dz = dir.x * sin + dir.z * cos;
            IceShardEntity shard = new IceShardEntity(this.level(), this);
            shard.setPos(eye.x, eye.y - 0.2, eye.z);
            shard.shoot(dx, dir.y, dz, 1.5F, 1.0F);
            this.level().addFreshEntity(shard);
        }
        Fx.sound(sl, this.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.5F, 1.5F);
        Fx.sound(sl, this.position(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 1.4F);
    }

    private void tickSlam(ServerLevel sl) {
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        Vec3 c = this.position();
        // Energía helada que se concentra en el rey
        for (int i = 0; i < 6; i++) {
            double ang = this.random.nextDouble() * Math.PI * 2;
            double r = 4.0 + this.random.nextDouble() * 2;
            Fx.moving(sl, Fx.FROST_DUST, c.x + Math.cos(ang) * r, c.y + 0.3, c.z + Math.sin(ang) * r,
                    -Math.cos(ang), 0.05, -Math.sin(ang), 0.35);
        }
        if (--slamWindup > 0) return;
        // ¡Golpe glacial!
        Fx.particles(sl, ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 3, 1.0, 0.2, 1.0, 0);
        expandingRing(sl, c, 8, 10, Fx.ICE_BLOCK);
        Fx.sound(sl, c, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5F, 0.5F);
        Fx.sound(sl, c, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
        Fx.sound(sl, c, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.6F, 1.4F);
        for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(7.0D, 3.0D, 7.0D))) {
            if (le == this || le instanceof FrozenZombieEntity) continue;
            if (le instanceof Player pl && (pl.isCreative() || pl.isSpectator())) continue;
            le.hurt(this.damageSources().mobAttack(this), 10.0F);
            le.setTicksFrozen(Math.min(le.getTicksFrozen() + 160, le.getTicksRequiredToFreeze() + 200));
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            Vec3 away = le.position().subtract(c);
            Vec3 push = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 0) : away.normalize().scale(1.1D);
            le.setDeltaMovement(push.x, 0.65D, push.z);
            le.hurtMarked = true;
        }
    }

    private void tickBlizzard(ServerLevel sl) {
        blizzardTicks--;
        Vec3 c = this.position();
        if (blizzardTicks % 2 == 0) {
            for (int i = 0; i < 25; i++) {
                double ang = this.random.nextDouble() * Math.PI * 2;
                double r = this.random.nextDouble() * 14;
                Fx.moving(sl, ParticleTypes.SNOWFLAKE, c.x + Math.cos(ang) * r, c.y + 4 + this.random.nextDouble() * 3, c.z + Math.sin(ang) * r,
                        0.6, -0.5, 0.2, 0.6);
            }
            Fx.particles(sl, ParticleTypes.CLOUD, c.x, c.y + 0.3, c.z, 6, 6, 0.2, 6, 0.02);
        }
        if (blizzardTicks % 20 == 0) {
            Fx.sound(sl, c, SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
            for (ServerPlayer p : audience(sl, 14)) {
                if (p.isCreative()) continue;
                p.setTicksFrozen(Math.min(p.getTicksFrozen() + 60, p.getTicksRequiredToFreeze() + 160));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                p.hurt(this.damageSources().freeze(), 2.0F);
            }
        }
    }

    private void summonMinions(ServerLevel sl, int count) {
        cast(40);
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2 * i) / count + this.random.nextDouble() * 0.5;
            double r = 3.5 + this.random.nextDouble() * 2.5;
            BlockPos base = BlockPos.containing(this.getX() + Math.cos(ang) * r, this.getY(), this.getZ() + Math.sin(ang) * r);
            BlockPos pos = findGround(sl, base);
            Vec3 at = Vec3.atBottomCenterOf(pos);
            int delay = i * 6;
            FxScheduler.schedule(delay + 1, t -> {
            }, () -> Fx.iceSummonCircle(sl, at, () -> {
                if (!this.isAlive()) return;
                FrozenZombieEntity z = ModEntities.FROZEN_ZOMBIE.get().spawn(sl, pos, MobSpawnType.MOB_SUMMONED);
                if (z != null) {
                    z.setPersistenceRequired();
                    LivingEntity tgt = this.getTarget();
                    if (tgt == null) tgt = sl.getNearestPlayer(this, 32.0D);
                    if (tgt != null && !(tgt instanceof Player pl && (pl.isCreative() || pl.isSpectator()))) z.setTarget(tgt);
                    minions.add(z.getUUID());
                }
            }));
        }
    }

    private BlockPos findGround(ServerLevel sl, BlockPos base) {
        BlockPos.MutableBlockPos m = base.mutable();
        for (int dy = 3; dy >= -4; dy--) {
            m.set(base.getX(), base.getY() + dy, base.getZ());
            if (sl.getBlockState(m).isAir() && sl.getBlockState(m.above()).isAir() && !sl.getBlockState(m.below()).isAir()) {
                return m.immutable();
            }
        }
        BlockPos top = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
        return Math.abs(top.getY() - base.getY()) < 8 ? top : base;
    }

    /** Onda expansiva de partículas durante varios ticks. */
    private void expandingRing(ServerLevel sl, Vec3 c, int ticks, double maxRadius, net.minecraft.core.particles.ParticleOptions p) {
        FxScheduler.schedule(ticks, t -> {
            double r = 0.8 + maxRadius * (t + 1) / (double) ticks;
            Fx.ring(sl, p, c.add(0, 0.2, 0), r, Mth.clamp((int) (r * 7), 12, 90), 0);
        }, null);
    }

    // ---------------- Muerte ----------------
    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (!(this.level() instanceof ServerLevel sl)) return;
        Vec3 c = this.position();
        for (ServerPlayer p : audience(sl, 48)) {
            p.sendSystemMessage(Component.empty()
                    .append(this.getDisplayName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("boss.darkrealm.frost_king.death").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
        }
        Fx.particles(sl, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        Fx.particles(sl, Fx.ICE_BLOCK, c.x, c.y + 1.5, c.z, 200, 1.5, 1.5, 1.5, 0.4);
        Fx.particles(sl, ParticleTypes.END_ROD, c.x, c.y + 1.5, c.z, 80, 1.0, 2.0, 1.0, 0.2);
        expandingRing(sl, c, 14, 16, ParticleTypes.SNOWFLAKE);
        Fx.sound(sl, c, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 1.2F, 0.6F);
        Fx.sound(sl, c, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.4F);
        Fx.sound(sl, c, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.8F);
        // Sus siervos se hacen añicos
        for (UUID id : minions) {
            Entity en = sl.getEntity(id);
            if (en instanceof FrozenZombieEntity z && z.isAlive()) {
                Fx.particles(sl, Fx.ICE_BLOCK, z.getX(), z.getY() + 1, z.getZ(), 25, 0.3, 0.6, 0.3, 0.15);
                z.discard();
            }
        }
        minions.clear();
        // Memoria del reino
        DarkRealmData data = DarkRealmData.get(sl.getServer());
        ServerPlayer killer = src.getEntity() instanceof ServerPlayer sp ? sp : null;
        Set<ServerPlayer> heroes = new HashSet<>(audience(sl, 64));
        if (killer != null) heroes.add(killer);
        for (ServerPlayer p : heroes) {
            if (!participants.contains(p.getUUID()) && p != killer) continue;
            PlayerMemory m = data.of(p);
            m.bosses.add("frost_king");
            if (p != killer) QuestHandler.onKill(p, this);
        }
        data.frostKingKills++;
        if (killer != null) data.frostKingSlayer = killer.getName().getString();
        else if (!participants.isEmpty()) {
            for (ServerPlayer p : heroes) {
                if (participants.contains(p.getUUID())) {
                    data.frostKingSlayer = p.getName().getString();
                    break;
                }
            }
        }
        data.setDirty();
        Component msg = data.frostKingSlayer.isEmpty()
                ? Component.translatable("boss.darkrealm.frost_king.slain_anon")
                : Component.translatable("boss.darkrealm.frost_king.slain", data.frostKingSlayer);
        for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(msg.copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.6F, 0.8F);
        }
        this.bossEvent.removeAllPlayers();
    }

    // ---------------- Guardado ----------------
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase() == SPEAKING ? DORMANT : getPhase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPhase(tag.getInt("Phase"));
        if (this.hasCustomName()) this.bossEvent.setName(this.getDisplayName());
        if (getPhase() == ENRAGED) this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
    }

    // ---------------- Sonidos ----------------
    @Override
    public float getVoicePitch() {
        return 0.55F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getPhase() == DORMANT ? null : SoundEvents.STRAY_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.STRAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STRAY_DEATH;
    }
}
