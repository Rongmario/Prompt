/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
