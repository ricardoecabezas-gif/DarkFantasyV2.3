package com.darkrealm.npc;

import com.darkrealm.fx.Fx;
import com.darkrealm.memory.DarkRealmData;
import com.darkrealm.memory.PlayerMemory;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Misión de la princesa: llevarle una flor azul. A cambio dice algo profundo y te entrega una carta. */
public final class PrincessQuest {
    private PrincessQuest() {}

    public static boolean isBlueFlower(ItemStack s) {
        return s.is(Items.BLUE_ORCHID) || s.is(Items.CORNFLOWER);
    }

    public static void giveFlower(Mob princess, ServerPlayer player, ItemStack held) {
        PlayerMemory m = DarkRealmData.get(player.server).of(player);
        String id = princess.getUUID().toString();
        if (m.flowerGiven.contains(id)) {
            Dialogue.say(princess, player, Lines.random("dialog.darkrealm.princess.flower_again", princess.getRandom()), ParticleTypes.HEART);
            return;
        }
        Item flower = held.getItem();
        if (!player.getAbilities().instabuild) held.shrink(1);
        m.addFlower(id);
        m.addHelped(id);
        m.princessAsked = false;

        // La princesa sostiene la flor
        princess.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(flower));
        princess.setDropChance(EquipmentSlot.OFFHAND, 0.0F);

        Dialogue.say(princess, player, Lines.random("dialog.darkrealm.princess.flower_thanks", princess.getRandom()), null);

        if (princess.level() instanceof ServerLevel sl) {
            Vec3 c = princess.position();
            Fx.particles(sl, ParticleTypes.HEART, c.x, c.y + 2.1, c.z, 10, 0.5, 0.3, 0.5, 0.02);
            Fx.particles(sl, ParticleTypes.CHERRY_LEAVES, c.x, c.y + 2.6, c.z, 40, 1.4, 0.6, 1.4, 0.01);
            Fx.particles(sl, ParticleTypes.END_ROD, c.x, c.y + 1.2, c.z, 14, 0.6, 0.8, 0.6, 0.02);
            Fx.ring(sl, ParticleTypes.GLOW, c.add(0, 0.2, 0), 1.2, 16, 0);
            Fx.sound(sl, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 1.2F);
            Fx.sound(sl, c, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.NEUTRAL, 0.8F, 1.3F);
            Fx.sound(sl, c, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.4F, 1.6F);
        }
        player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 12000, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 0));
        ItemStack letter = letter();
        if (!player.getInventory().add(letter)) player.drop(letter, false);
        player.giveExperiencePoints(30);
    }

    /** Libro escrito con la carta de la princesa (se traduce en el cliente). */
    public static ItemStack letter() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Carta de la Princesa");
        tag.putString("author", "La Princesa");
        ListTag pages = new ListTag();
        for (int i = 0; i < 3; i++) {
            pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("book.darkrealm.letter.p" + i))));
        }
        tag.put("pages", pages);
        tag.putBoolean("resolved", true);
        book.setHoverName(Component.translatable("book.darkrealm.letter.title").withStyle(ChatFormatting.LIGHT_PURPLE));
        return book;
    }
}
