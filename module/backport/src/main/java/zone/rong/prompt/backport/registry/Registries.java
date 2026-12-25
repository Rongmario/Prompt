/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registry;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.GameData;

/**
 * The names of the registries, as modern Minecraft's {@code Registries} holds them. 1.12.2's
 * registries are Forge's, and {@code IForgeRegistry} does not know its own name, so a
 * {@link ResourceKey} or a {@link Holder.Reference} needs one of these.
 *
 * <p>These are Forge's own constants rather than copies of the strings, so they cannot drift.
 * Registries 1.12.2 does not have, block entity types and recipe types among them, are absent until
 * the backport layer provides them.
 */
public final class Registries {

    public static final ResourceLocation BLOCK = GameData.BLOCKS;
    public static final ResourceLocation ITEM = GameData.ITEMS;
    public static final ResourceLocation POTION = GameData.POTIONS;
    public static final ResourceLocation POTION_TYPE = GameData.POTIONTYPES;
    public static final ResourceLocation BIOME = GameData.BIOMES;
    public static final ResourceLocation SOUND_EVENT = GameData.SOUNDEVENTS;
    public static final ResourceLocation ENCHANTMENT = GameData.ENCHANTMENTS;
    public static final ResourceLocation ENTITY_TYPE = GameData.ENTITIES;
    public static final ResourceLocation RECIPE = GameData.RECIPES;
    public static final ResourceLocation VILLAGER_PROFESSION = GameData.PROFESSIONS;
    public static final ResourceLocation DATA_SERIALIZER = GameData.SERIALIZERS;

    private Registries() {}
}
