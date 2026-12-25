/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * What state a batch of geometry is drawn under, as modern Minecraft's {@code RenderType} is.
 *
 * <p>Declared as data rather than as a pair of callbacks, so the state a batch needs can be read
 * without running it. That is what would let a Kirino-backed renderer map a type onto a pipeline
 * state object later without any call site changing. {@link Builder#extraState} is the escape
 * hatch for anything this does not model.
 *
 * <p>Identity is the name, so two types with the same name are the same batch.
 */
@SideOnly(Side.CLIENT)
public final class RenderType {

    private final String name;
    private final VertexFormat format;
    private final int mode;
    private final int bufferSize;
    private final int order;
    private final ResourceLocation texture;
    private final boolean blur;
    private final boolean mipmap;
    private final Blend blend;
    private final boolean depthTest;
    private final boolean depthWrite;
    private final boolean cull;
    private final boolean lightmap;
    private final boolean lighting;
    private final float alphaThreshold;
    private final float lineWidth;
    private final boolean sortOnUpload;
    private final Runnable extraSetup;
    private final Runnable extraClear;

    private RenderType(Builder builder) {
        this.name = builder.name;
        this.format = builder.format;
        this.mode = builder.mode;
        this.bufferSize = builder.bufferSize;
        this.order = builder.order;
        this.texture = builder.texture;
        this.blur = builder.blur;
        this.mipmap = builder.mipmap;
        this.blend = builder.blend;
        this.depthTest = builder.depthTest;
        this.depthWrite = builder.depthWrite;
        this.cull = builder.cull;
        this.lightmap = builder.lightmap;
        this.lighting = builder.lighting;
        this.alphaThreshold = builder.alphaThreshold;
        this.lineWidth = builder.lineWidth;
        this.sortOnUpload = builder.sortOnUpload;
        this.extraSetup = builder.extraSetup;
        this.extraClear = builder.extraClear;
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    /**
     * Only opaque, lit quads can be handed to an instancing backend. Anything that blends is drawn
     * in an order the backend does not know.
     */
    @Nullable ResourceLocation instancingTexture() {
        return this.blend == Blend.OFF && this.lightmap && this.mode == GL11.GL_QUADS ? this.texture : null;
    }

    public String name() {
        return this.name;
    }

    public VertexFormat format() {
        return this.format;
    }

    public int mode() {
        return this.mode;
    }

    public int bufferSize() {
        return this.bufferSize;
    }

    /**
     * Lower draws first. Opaque geometry wants a low number and translucent a high one, because
     * blending only looks right once what is behind it has been written.
     */
    public int order() {
        return this.order;
    }

    public ResourceLocation texture() {
        return this.texture;
    }

    public Blend blend() {
        return this.blend;
    }

    public boolean depthTest() {
        return this.depthTest;
    }

    public boolean depthWrite() {
        return this.depthWrite;
    }

    public boolean cull() {
        return this.cull;
    }

    public boolean lightmap() {
        return this.lightmap;
    }

    public float alphaThreshold() {
        return this.alphaThreshold;
    }

    /**
     * Whether the batch is depth sorted before upload. Needed for translucency, pointless and
     * expensive otherwise.
     */
    public boolean sortOnUpload() {
        return this.sortOnUpload;
    }

    public void setupState() {
        if (this.texture != null) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(this.texture);
            Minecraft.getMinecraft().getTextureManager().getTexture(this.texture)
                .setBlurMipmap(this.blur, this.mipmap);
        }
        switch (this.blend) {
            case OFF -> GlStateManager.disableBlend();
            case DEFAULT -> {
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            case TRANSLUCENT -> {
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            case ADDITIVE -> {
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            }
        }
        if (this.depthTest) {
            GlStateManager.enableDepth();
        } else {
            GlStateManager.disableDepth();
        }
        GlStateManager.depthMask(this.depthWrite);
        if (this.cull) {
            GlStateManager.enableCull();
        } else {
            GlStateManager.disableCull();
        }
        if (this.alphaThreshold > 0.0F) {
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(GL11.GL_GREATER, this.alphaThreshold);
        } else {
            GlStateManager.disableAlpha();
        }
        if (this.lighting) {
            GlStateManager.enableLighting();
        } else {
            GlStateManager.disableLighting();
        }
        if (this.lightmap) {
            Minecraft.getMinecraft().entityRenderer.enableLightmap();
        } else {
            Minecraft.getMinecraft().entityRenderer.disableLightmap();
        }
        if (!Float.isNaN(this.lineWidth)) {
            GlStateManager.glLineWidth(this.lineWidth);
        }
        if (this.extraSetup != null) {
            this.extraSetup.run();
        }
    }

    /**
     * Returns the state to the baseline 1.12.2 render code expects. Not a full restore, because
     * nothing knows what the previous state was, see the GL state discussion in
     * {@code docs/research/05-cleanroom-kirino.md}.
     */
    public void clearState() {
        if (this.extraClear != null) {
            this.extraClear.run();
        }
        if (this.texture != null) {
            Minecraft.getMinecraft().getTextureManager().getTexture(this.texture)
                .restoreLastBlurMipmap();
        }
        if (this.lightmap) {
            Minecraft.getMinecraft().entityRenderer.disableLightmap();
        }
        if (!Float.isNaN(this.lineWidth)) {
            GlStateManager.glLineWidth(1.0F);
        }
        if (this.alphaThreshold > 0.0F) {
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        }
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof RenderType type && this.name.equals(type.name);
    }

    @Override
    public int hashCode() {
        return this.name.hashCode();
    }

    @Override
    public String toString() {
        return "RenderType[" + this.name + "]";
    }

    public enum Blend {

        OFF,
        DEFAULT,
        TRANSLUCENT,
        ADDITIVE

    }

    public static final class Builder {

        private final String name;
        private VertexFormat format = DefaultVertexFormats.BLOCK;
        private int mode = GL11.GL_QUADS;
        private int bufferSize = 256;
        private int order;
        private ResourceLocation texture;
        private boolean blur;
        private boolean mipmap;
        private Blend blend = Blend.OFF;
        private boolean depthTest = true;
        private boolean depthWrite = true;
        private boolean cull = true;
        private boolean lightmap;
        private boolean lighting;
        private float alphaThreshold;
        private float lineWidth = Float.NaN;
        private boolean sortOnUpload;
        private Runnable extraSetup;
        private Runnable extraClear;

        private Builder(String name) {
            this.name = name;
        }

        public Builder format(VertexFormat format) {
            this.format = format;
            return this;
        }

        public Builder mode(int glMode) {
            this.mode = glMode;
            return this;
        }

        public Builder bufferSize(int bytes) {
            this.bufferSize = bytes;
            return this;
        }

        public Builder order(int order) {
            this.order = order;
            return this;
        }

        public Builder texture(ResourceLocation texture) {
            this.texture = texture;
            return this;
        }

        public Builder texture(ResourceLocation texture, boolean blur, boolean mipmap) {
            this.texture = texture;
            this.blur = blur;
            this.mipmap = mipmap;
            return this;
        }

        public Builder blend(Blend blend) {
            this.blend = blend;
            return this;
        }

        public Builder noDepthTest() {
            this.depthTest = false;
            return this;
        }

        public Builder noDepthWrite() {
            this.depthWrite = false;
            return this;
        }

        public Builder noCull() {
            this.cull = false;
            return this;
        }

        public Builder lightmap() {
            this.lightmap = true;
            return this;
        }

        public Builder lighting() {
            this.lighting = true;
            return this;
        }

        /**
         * Discards fragments at or below this alpha. 0 turns the test off, which is what an opaque
         * or a fully blended type wants.
         */
        public Builder alphaThreshold(float threshold) {
            this.alphaThreshold = threshold;
            return this;
        }

        public Builder lineWidth(float width) {
            this.lineWidth = width;
            return this;
        }

        public Builder sortOnUpload() {
            this.sortOnUpload = true;
            return this;
        }

        public Builder extraState(Runnable setup, Runnable clear) {
            this.extraSetup = setup;
            this.extraClear = clear;
            return this;
        }

        public RenderType build() {
            return new RenderType(this);
        }
    }
}
