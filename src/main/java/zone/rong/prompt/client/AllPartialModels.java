/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import com.google.common.collect.ImmutableMap;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.PartialModel;

/**
 * Models a renderer draws itself. Mirrors Create's own {@code AllPartialModels}.
 *
 * <p>Their textures are listed here too, because nothing else asks the atlas for them. A model the
 * chunk renderer never picks is never scanned for textures, so the stitch has to be told.
 */
@SideOnly(Side.CLIENT)
public final class AllPartialModels {

    public static final PartialModel BELT_START = block("belt/start");
    public static final PartialModel BELT_MIDDLE = block("belt/middle");
    public static final PartialModel BELT_END = block("belt/end");
    public static final PartialModel BELT_START_BOTTOM = block("belt/start_bottom");
    public static final PartialModel BELT_MIDDLE_BOTTOM = block("belt/middle_bottom");
    public static final PartialModel BELT_END_BOTTOM = block("belt/end_bottom");
    public static final PartialModel BELT_DIAGONAL_START = block("belt/diagonal_start");
    public static final PartialModel BELT_DIAGONAL_MIDDLE = block("belt/diagonal_middle");
    public static final PartialModel BELT_DIAGONAL_END = block("belt/diagonal_end");
    public static final PartialModel BELT_PULLEY = block("belt_pulley");

    /**
     * An OBJ, so it is loaded by file path and its materials are wired to textures here rather
     * than through a model JSON. {@code flip-v} matches the exporter's texture origin, and the
     * keys carry the material file's own {@code #} prefix, which is what the loader matches on.
     */
    public static final PartialModel WATER_WHEEL =
        wheel("block/water_wheel/water_wheel.obj");

    public static final PartialModel LARGE_WATER_WHEEL =
        wheel("block/large_water_wheel/waterwheel_large.obj");

    public static final PartialModel LARGE_WATER_WHEEL_EXTENSION =
        wheel("block/large_water_wheel/waterwheel_large_extension.obj");

    private static final ResourceLocation[] TEXTURES = {
        texture("belt"),
        texture("belt_offset"),
        texture("belt_diagonal"),
        texture("axis"),
        texture("axis_top"),
        texture("waterwheel_metal"),
        new ResourceLocation("block/oak_log"),
        new ResourceLocation("block/oak_log_top"),
        new ResourceLocation("block/oak_planks"),
        new ResourceLocation("block/dark_oak_log"),
        new ResourceLocation("block/dark_oak_log_top"),
    };

    private AllPartialModels() {}

    public static ResourceLocation[] textures() {
        return TEXTURES.clone();
    }

    /**
     * Both wheels share one material file, so they share one texture wiring.
     */
    private static PartialModel wheel(String path) {
        return PartialModel.of(Prompt.NAMESPACE, path, model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.<String, String>builder()
                .put("#axis", "create:block/axis")
                .put("#axis_top", "create:block/axis_top")
                .put("#metal", "create:block/waterwheel_metal")
                .put("#log", "minecraft:block/oak_log")
                .put("#log_top", "minecraft:block/oak_log_top")
                .put("#planks", "minecraft:block/oak_planks")
                .build()));
    }

    private static PartialModel block(String path) {
        return PartialModel.of(Prompt.NAMESPACE, "block/" + path);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Prompt.NAMESPACE, "block/" + name);
    }
}
