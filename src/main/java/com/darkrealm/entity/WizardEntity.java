package com.darkrealm.entity;

import com.darkrealm.ModEntities;
import com.darkrealm.npc.GreetPlayerGoal;
import com.darkrealm.npc.KingdomNpc;
import com.darkrealm.quest.QuestHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/**
 * Mago Errante: comerciante y dador de encargos.
 * Clic derecho = comerciar (o entregar un encargo cumplido). Agachado + clic derecho = pedir un encargo.
 */
public class WizardEntity extends AbstractVillager implements KingdomNpc {

    public WizardEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    public String roleKey() {
        return "wizard";
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        this.goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(3, new GreetPlayerGoal(this, 0.4D));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.4D));
        this.goalSelector.addGoal(5, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.NAME_TAG) || !this.isAlive() || this.isTrading() || this.isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.awardStat(Stats.TALKED_TO_VILLAGER);

        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer sp) QuestHandler.openBoard(this, sp);
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (player instanceof ServerPlayer sp && QuestHandler.tryTurnIn(this, sp)) {
            return InteractionResult.SUCCESS;
        }
        if (!this.getOffers().isEmpty()) {
            if (!this.level().isClientSide) {
                if (player instanceof ServerPlayer sp && this.random.nextInt(3) == 0) QuestHandler.hint(this, sp);
                this.setTradingPlayer(player);
                this.openTradingScreen(player, this.getDisplayName(), 1);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private static ItemStack potion(Potion p) {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), p);
    }

    private static ItemStack splash(Potion p) {
        return PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), p);
    }

    private static ItemStack book(Enchantment e, int lvl) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, lvl));
    }

    private void add(MerchantOffers offers, ItemStack a, ItemStack result, int uses, int xp) {
        offers.add(new MerchantOffer(a, result, uses, xp, 0.05F));
    }

    private void add(MerchantOffers offers, ItemStack a, ItemStack b, ItemStack result, int uses, int xp) {
        offers.add(new MerchantOffer(a, b, result, uses, xp, 0.05F));
    }

    @Override
    protected void updateTrades() {
        MerchantOffers o = this.getOffers();
        ItemStack em = new ItemStack(Items.EMERALD);
        // Pociones
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.STRONG_HEALING), 12, 4);
        add(o, new ItemStack(Items.EMERALD, 4), potion(Potions.STRONG_REGENERATION), 10, 5);
        add(o, new ItemStack(Items.EMERALD, 5), potion(Potions.STRONG_STRENGTH), 8, 6);
        add(o, new ItemStack(Items.EMERALD, 4), potion(Potions.STRONG_SWIFTNESS), 8, 5);
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.LONG_NIGHT_VISION), 12, 3);
        add(o, new ItemStack(Items.EMERALD, 4), potion(Potions.LONG_FIRE_RESISTANCE), 10, 4);
        add(o, new ItemStack(Items.EMERALD, 5), potion(Potions.LONG_INVISIBILITY), 8, 5);
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.LONG_SLOW_FALLING), 10, 4);
        add(o, new ItemStack(Items.EMERALD, 3), potion(Potions.LONG_WATER_BREATHING), 10, 3);
        add(o, new ItemStack(Items.EMERALD, 6), splash(Potions.STRONG_HARMING), 8, 6);
        add(o, new ItemStack(Items.EMERALD, 6), splash(Potions.LONG_POISON), 8, 6);
        // Objetos mágicos
        add(o, new ItemStack(Items.EMERALD, 4), new ItemStack(Items.ENDER_PEARL, 3), 8, 6);
        add(o, new ItemStack(Items.EMERALD, 8), new ItemStack(Items.EXPERIENCE_BOTTLE, 8), 8, 8);
        add(o, new ItemStack(Items.EMERALD, 10), new ItemStack(Items.GOLDEN_APPLE), 6, 8);
        add(o, new ItemStack(Items.EMERALD, 14), new ItemStack(Items.ENDER_EYE, 2), 6, 10);
        add(o, new ItemStack(Items.EMERALD, 24), new ItemStack(Items.TOTEM_OF_UNDYING), 2, 25);
        add(o, new ItemStack(Items.EMERALD, 40), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), 1, 30);
        // Libros encantados (necesitan un libro)
        add(o, new ItemStack(Items.EMERALD, 24), new ItemStack(Items.BOOK), book(Enchantments.MENDING, 1), 2, 20);
        add(o, new ItemStack(Items.EMERALD, 18), new ItemStack(Items.BOOK), book(Enchantments.UNBREAKING, 3), 3, 15);
        add(o, new ItemStack(Items.EMERALD, 20), new ItemStack(Items.BOOK), book(Enchantments.SHARPNESS, 5), 2, 15);
        add(o, new ItemStack(Items.EMERALD, 20), new ItemStack(Items.BOOK), book(Enchantments.ALL_DAMAGE_PROTECTION, 4), 2, 15);
        add(o, new ItemStack(Items.EMERALD, 16), new ItemStack(Items.BOOK), book(Enchantments.FIRE_ASPECT, 2), 3, 12);
        // Tesoros del norte helado
        add(o, new ItemStack(ModEntities.FROST_SHARD.get(), 6), new ItemStack(Items.EMERALD, 5), 12, 5);
        add(o, new ItemStack(ModEntities.FROST_HEART.get()), new ItemStack(Items.NETHERITE_INGOT, 2), 2, 40);
        // Compra ingredientes mágicos
        add(o, new ItemStack(Items.AMETHYST_SHARD, 8), em.copy(), 16, 2);
        add(o, new ItemStack(Items.NETHER_WART, 12), em.copy(), 16, 2);
        add(o, new ItemStack(Items.BLAZE_ROD, 3), em.copy(), 12, 3);
        add(o, new ItemStack(Items.ROTTEN_FLESH, 32), em.copy(), 12, 1);
        add(o, new ItemStack(Items.BONE, 16), em.copy(), 12, 1);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int xp = 3 + this.random.nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5D, this.getZ(), xp));
        }
    }

    @Override
    public AgeableMob getBreedOffspring(net.minecraft.server.level.ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTrading() ? SoundEvents.ILLUSIONER_CAST_SPELL : SoundEvents.ILLUSIONER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ILLUSIONER_DEATH;
    }
}
