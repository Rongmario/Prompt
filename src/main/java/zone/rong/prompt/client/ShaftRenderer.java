/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/** The whole shaft running through a block whose housing is chunk geometry. */
@SideOnly(Side.CLIENT)
public class ShaftRenderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {

    @Override
    protected SuperByteBuffer getRotatedModel(T blockEntity, IBlockState state) {
        return SuperByteBufferCache.block(shaft(axisOf(state)));
    }
}
