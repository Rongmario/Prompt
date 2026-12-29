/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.common.property.IExtendedBlockState;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlock;

/** Closes the gap where two hanging sides of a cloth meet at a corner. */
public class TableClothModel extends BakedModelWrapper<IBakedModel> {

    /** By the side the corner follows, in horizontal index order. */
    private static final PartialModel[] CORNERS = { AllPartialModels.TABLE_CLOTH_SOUTH_WEST,
        AllPartialModels.TABLE_CLOTH_NORTH_WEST, AllPartialModels.TABLE_CLOTH_NORTH_EAST,
        AllPartialModels.TABLE_CLOTH_SOUTH_EAST };

    public TableClothModel(IBakedModel original) {
        super(original);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side,
                                    long rand) {
        List<BakedQuad> quads = super.getQuads(state, side, rand);
        if (side == null || side.getAxis() == EnumFacing.Axis.Y
            || !(state instanceof IExtendedBlockState extended)) {
            return quads;
        }
        Integer covered = extended.getValue(TableClothBlock.COVERED);
        // The side itself is culled by the renderer, so only its clockwise neighbour matters here.
        if (covered == null || (covered & 1 << side.rotateY().getHorizontalIndex()) != 0) {
            return quads;
        }
        IBakedModel corner = CORNERS[side.getHorizontalIndex()].get();
        List<BakedQuad> result = new ArrayList<>(quads);
        for (EnumFacing from : EnumFacing.VALUES) {
            this.dye(corner.getQuads(null, from, rand), result);
        }
        this.dye(corner.getQuads(null, null, rand), result);
        return result;
    }

    private void dye(List<BakedQuad> corner, List<BakedQuad> into) {
        for (BakedQuad quad : corner) {
            into.add(CopycatModel.swapSprite(quad, this.getParticleTexture(), 0, 0, 1));
        }
    }

    @Override
    public boolean isAmbientOcclusion() {
        return false;
    }
}
