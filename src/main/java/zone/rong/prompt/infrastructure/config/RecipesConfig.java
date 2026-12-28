/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The recipe settings, with Create's names, defaults and ranges. */
public final class RecipesConfig {

    private static final String RECIPES = "recipes";

    public static boolean ALLOW_SHAPELESS_IN_MIXER;
    public static boolean ALLOW_BREWING_IN_MIXER;
    public static boolean ALLOW_REGULAR_CRAFTING_IN_CRAFTER;
    public static int LIGHT_SOURCE_COUNT_FOR_REFINED_RADIANCE;
    public static boolean ALLOW_CASTING_BY_SPOUT;

    public static boolean REFINED_RADIANCE_RECIPE;

    public static boolean SHADOW_STEEL_RECIPE;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private RecipesConfig() {}

    static void load(Configuration config) {
        ALLOW_SHAPELESS_IN_MIXER = config.getBoolean("allowShapelessInMixer", RECIPES, true,
            "Allow any shapeless crafting recipes to be processed by a Mechanical Mixer + Basin. "
                + "Needs a restart.");
        ALLOW_BREWING_IN_MIXER = config.getBoolean("allowBrewingInMixer", RECIPES, true,
            "Allow any brewing recipes to be processed by a Mechanical Mixer + Basin. Needs a restart.");
        ALLOW_REGULAR_CRAFTING_IN_CRAFTER = config.getBoolean("allowRegularCraftingInCrafter", RECIPES,
            true,
            "Allow any standard crafting recipes to be processed by Mechanical Crafters.");
        ALLOW_CASTING_BY_SPOUT = config.getBoolean("allowCastingBySpout", RECIPES, true,
            "Allow Spouts to interact with Casting Tables and Basins from Tinkers' Construct.");
        LIGHT_SOURCE_COUNT_FOR_REFINED_RADIANCE = config.getInt("lightSourceCountForRefinedRadiance", RECIPES,
            10, 1, Integer.MAX_VALUE,
            "The amount of Light sources destroyed before Chromatic Compound turns into Refined Radiance.");
        REFINED_RADIANCE_RECIPE = config.getBoolean("enableRefinedRadianceRecipe", RECIPES, true,
            "Allow the standard in-world Refined Radiance recipes.");
        SHADOW_STEEL_RECIPE = config.getBoolean("enableShadowSteelRecipe", RECIPES, true,
            "Allow the standard in-world Shadow Steel recipes.");
    }
}
