package com.darkrealm.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Objeto simple con descripción y (opcional) brillo de encantamiento. */
public class LoreItem extends Item {
    private final String tooltipKey;
    private final boolean foil;

    public LoreItem(Item.Properties props, String tooltipKey, boolean foil) {
        super(props);
        this.tooltipKey = tooltipKey;
        this.foil = foil;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return this.foil || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.tooltipKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
