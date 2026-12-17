package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import net.minecraft.resources.ResourceLocation;

/** Textura de NPC + si usa brazos finos (modelo "slim" de Alex). */
public record Skin(ResourceLocation texture, boolean slim) {
    public static Skin of(String name, boolean slim) {
        return new Skin(new ResourceLocation(DarkRealm.MODID, "textures/entity/" + name + ".png"), slim);
    }

    public static Skin pick(Skin[] skins, int index) {
        return skins[Math.floorMod(index, skins.length)];
    }

    // Variantes (las de la carpeta NpcsSkins)
    public static final Skin[] KING = {of("king", false)};
    public static final Skin[] QUEEN = {of("queen", true)};
    public static final Skin[] PRINCESS = {of("princess_1", true), of("princess_2", true)};
    public static final Skin[] PRINCE = {of("prince", false)};
    public static final Skin[][] ROYALS = {KING, QUEEN, PRINCESS, PRINCE};
    public static final Skin[] ROYAL_KNIGHT = {of("royal_knight_1", false), of("royal_knight_2", false)};
    public static final Skin[] DARK_KNIGHT = {of("dark_knight_1", false), of("dark_knight_2", false), of("dark_knight_3", false)};
    public static final Skin[] DARK_WIZARD = {of("dark_wizard_1", false), of("dark_wizard_2", false),
            of("dark_wizard_3", true), of("dark_wizard_4", false)};
    public static final Skin[] DARK_SKELETON = {of("dark_skeleton_1", false), of("dark_skeleton_2", false)};
    public static final Skin WIZARD = of("wizard", false);
    public static final Skin SKELETON_MAGE = of("skeleton_mage", false);
    public static final Skin FROST_KING = of("frost_king", false);
    public static final Skin FROZEN_ZOMBIE = of("frozen_zombie", false);
}
