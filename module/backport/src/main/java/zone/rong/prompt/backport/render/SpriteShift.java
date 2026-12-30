/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Redirects a model's texture coordinates from its stitched sprite onto a taller scroll sheet,
 * which is how Create animates a belt surface without animating the model.
 *
 * <p>The sheet stays out of the block atlas. 1.12.2 rejects a non-square sprite that carries no
 * animation metadata, and declaring one as an animation would put a single frame in the atlas,
 * which is the opposite of what scrolling through the frames needs. So the sheet is bound as a
 * texture of its own and the shift maps into it directly.
 */
@SideOnly(Side.CLIENT)
public final class SpriteShift {

    private final ResourceLocation original;
    private final ResourceLocation sheetTexture;
    private final float frameSpan;

    private TextureAtlasSprite originalSprite;

    private SpriteShift(ResourceLocation original, ResourceLocation sheet, int frames) {
        this.original = original;
        this.sheetTexture = new ResourceLocation(sheet.getNamespace(), "textures/" + sheet.getPath() + ".png");
        this.frameSpan = 1.0F / frames;
    }

    /**
     * @param frames how many copies of the original the sheet stacks vertically
     */
    public static SpriteShift of(ResourceLocation original, ResourceLocation sheet, int frames) {
        return new SpriteShift(original, sheet, frames);
    }

    public ResourceLocation originalLocation() {
        return this.original;
    }

    /**
     * The sheet as a bindable texture path, which is what a render type wants.
     */
    public ResourceLocation sheetTexture() {
        return this.sheetTexture;
    }

    /**
     * Resolved lazily, because the atlas only holds the original once it has been stitched.
     */
    public TextureAtlasSprite original() {
        if (this.originalSprite == null) {
            this.originalSprite = Minecraft.getMinecraft().getTextureMapBlocks()
                .getAtlasSprite(this.original.toString());
        }
        return this.originalSprite;
    }

    public void invalidate() {
        this.originalSprite = null;
    }

    /**
     * Maps a coordinate out of the atlas and into the sheet's first frame, slid down by
     * {@code vScroll}. The frames repeat, so a scroll of up to one frame never runs off the sheet
     * and never seams.
     *
     * @param vScroll how far down the sheet to slide, as a fraction of the whole sheet
     */
    public ModelBuffer.UvShift scrolling(float vScroll) {
        return new Scroll(this, vScroll);
    }

    private record Scroll(SpriteShift sprite, float vScroll) implements ModelBuffer.UvShift {

        /** A half texel of a 16 pixel frame, which is finer than the eye follows on a moving belt. */
        private static final int STEPS_PER_FRAME = 32;

        @Override
        public void shift(float u, float v, float[] out) {
            TextureAtlasSprite from = this.sprite.original();
            out[0] = from.getUnInterpolatedU(u) / 16.0F;
            out[1] = from.getUnInterpolatedV(v) / 16.0F * this.sprite.frameSpan + this.vScroll;
        }

        @Override
        public ModelBuffer.UvShift snapped() {
            float step = this.sprite.frameSpan / STEPS_PER_FRAME;
            return new Scroll(this.sprite, Math.round(this.vScroll / step) * step);
        }
    }
}
