/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.client.model.pipeline.UnpackedBakedQuad;
import net.minecraftforge.client.model.pipeline.VertexTransformer;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.decoration.copycat.CopycatBlock;

/**
 * Draws a copycat in the worn block's textures.
 *
 * <p>The copycat's own geometry is kept and each of its quads is re-pointed at the sprite the
 * material uses on that face, so a step stays a step and a panel stays a panel.
 *
 * <p>Create cuts the material's own model down to the copycat's shape, which keeps a material's
 * uneven faces and its own quads. This swaps sprites on Prompt's geometry instead, so a material
 * whose faces do not tile, a slab or a stair say, is not offered as a material at all.
 */
@SideOnly(Side.CLIENT)
public class CopycatModel implements IBakedModel {

    private static final EnumFacing[] SIDES = EnumFacing.values();

    private final IBakedModel base;

    private final Map<IBlockState, List<BakedQuad>[]> cache = new HashMap<>();

    public CopycatModel(IBakedModel base) {
        this.base = base;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side,
                                    long rand) {
        IBlockState material = state instanceof IExtendedBlockState
            ? ((IExtendedBlockState) state).getValue(CopycatBlock.MATERIAL) : null;
        if (material == null) {
            return this.base.getQuads(state, side, rand);
        }

        List<BakedQuad>[] quads = this.cache.get(material);
        if (quads == null) {
            quads = new List[SIDES.length + 1];
            this.cache.put(material, quads);
        }

        int index = side == null ? SIDES.length : side.ordinal();
        if (quads[index] == null) {
            quads[index] = this.retexture(state, side, rand, material);
        }
        return quads[index];
    }

    private List<BakedQuad> retexture(@Nullable IBlockState state, @Nullable EnumFacing side,
                                      long rand, IBlockState material) {
        IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher()
            .getModelForState(material);
        List<BakedQuad> source = this.base.getQuads(state, side, rand);
        List<BakedQuad> result = new ArrayList<>(source.size());
        for (BakedQuad quad : source) {
            TextureAtlasSprite sprite = spriteFor(model, material, quad.getFace(), rand);
            result.add(sprite == null ? quad : swapSprite(quad, sprite, 0, 0, 1));
        }
        return result;
    }

    /**
     * The sprite the material shows on that face, so grass keeps its green top. Its own
     * side-less quads stand in when the face has none of its own.
     */
    private static @Nullable TextureAtlasSprite spriteFor(IBakedModel model, IBlockState material,
                                                          EnumFacing face, long rand) {
        List<BakedQuad> quads = model.getQuads(material, face, rand);
        if (quads.isEmpty()) {
            quads = model.getQuads(material, null, rand);
        }
        for (BakedQuad quad : quads) {
            if (quad.getFace() == face) {
                return quad.getSprite();
            }
        }
        return quads.isEmpty() ? model.getParticleTexture() : quads.get(0).getSprite();
    }

    /**
     * Moves a quad onto another sprite, taken as a grid {@code size} tiles each way, keeping its
     * place within the tile.
     */
    public static BakedQuad swapSprite(BakedQuad quad, TextureAtlasSprite to, int tileX, int tileY,
                                       int size) {
        TextureAtlasSprite from = quad.getSprite();
        if (from == to) {
            return quad;
        }

        VertexFormat format = quad.getFormat();
        UnpackedBakedQuad.Builder builder = new UnpackedBakedQuad.Builder(format);
        VertexTransformer transformer = new VertexTransformer(builder) {

            @Override
            public void setTexture(TextureAtlasSprite texture) {
                super.setTexture(to);
            }

            @Override
            public void put(int element, float... data) {
                VertexFormatElement.EnumUsage usage = format.getElement(element).getUsage();
                if (usage == VertexFormatElement.EnumUsage.UV
                    && format.getElement(element).getIndex() == 0 && data.length >= 2) {
                    float u = to.getInterpolatedU((from.getUnInterpolatedU(data[0]) + 16 * tileX) / size);
                    float v = to.getInterpolatedV((from.getUnInterpolatedV(data[1]) + 16 * tileY) / size);
                    super.put(element, u, v, 0.0F, 1.0F);
                    return;
                }
                super.put(element, data);
            }
        };
        LightUtil.putBakedQuad(transformer, quad);
        return builder.build();
    }

    @Override
    public boolean isAmbientOcclusion() {
        return this.base.isAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return this.base.isGui3d();
    }

    @Override
    public boolean isBuiltInRenderer() {
        return this.base.isBuiltInRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleTexture() {
        return this.base.getParticleTexture();
    }

    @Override
    public ItemCameraTransforms getItemCameraTransforms() {
        return this.base.getItemCameraTransforms();
    }

    @Override
    public ItemOverrideList getOverrides() {
        return this.base.getOverrides();
    }
}
