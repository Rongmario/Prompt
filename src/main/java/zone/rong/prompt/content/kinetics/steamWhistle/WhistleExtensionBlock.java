/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.steamWhistle;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A length of whistle pipe. In Create it lowers the note, here it only makes the whistle taller.
 */
public class WhistleExtensionBlock extends BaseBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(4 / 16.0D, 0, 4 / 16.0D, 12 / 16.0D, 1, 12 / 16.0D);

    public WhistleExtensionBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
