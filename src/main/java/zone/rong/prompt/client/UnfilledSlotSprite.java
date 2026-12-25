/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.function.Function;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Stands in for a texture slot such as {@code #axis} in an OBJ material.
 *
 * <p>Forge asks the atlas for every texture an OBJ names before a blockstate has filled its
 * slots, and reports each slot as a missing file. Nothing is ever drawn with one, so this sprite
 * loads no file and takes no room in the atlas.
 */
@SideOnly(Side.CLIENT)
final class UnfilledSlotSprite extends TextureAtlasSprite {

    UnfilledSlotSprite(String slot) {
        super(new ResourceLocation(slot).toString());
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    /** Forge's stitcher skips a sprite whose load returns true. Its javadoc says the opposite. */
    @Override
    public boolean load(IResourceManager manager, ResourceLocation location,
                        Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
        return true;
    }
}
