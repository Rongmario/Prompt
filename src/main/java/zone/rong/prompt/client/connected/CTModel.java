/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.backport.block.Surroundings;
import zone.rong.prompt.client.CopycatModel;

/** Swaps each face's texture for the tile of its sheet that fits the neighbours. */
@SideOnly(Side.CLIENT)
public class CTModel extends BakedModelWrapper<IBakedModel> {

    private final CTBehaviour behaviour;

    public CTModel(IBakedModel base, CTBehaviour behaviour) {
        super(base);
        this.behaviour = behaviour;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
        if (!(state instanceof IExtendedBlockState extended)) {
            return this.originalModel.getQuads(state, side, rand);
        }
        // A multipart model keeps what it has worked out for each state instance it is handed.
        IBlockState listed = extended.getClean();
        List<BakedQuad> quads = this.originalModel.getQuads(listed, side, rand);
        Surroundings around = extended.getValue(Surroundings.PROPERTY);
        if (around == null) {
            return quads;
        }
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            CTShift shift = this.behaviour.getShift(listed, quad.getFace(), quad.getSprite(), rand);
            if (shift == null || quad.getSprite() != shift.originalSprite()) {
                result.add(quad);
                continue;
            }
            int size = shift.type().sheetSize();
            int index = shift.type()
                .index(this.behaviour.joined(around.world(), around.pos(), listed, quad.getFace()));
            result.add(CopycatModel.swapSprite(quad, shift.connectedSprite(), index % size,
                index / size, size));
        }
        return result;
    }
}
