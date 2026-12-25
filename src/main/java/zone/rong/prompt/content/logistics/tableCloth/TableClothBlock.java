/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A table cloth.
 *
 * <p>Create lays goods out on it and sells them for a price, which needs its shop and its price
 * tags. Prompt keeps the cloth. See {@code docs/divergences.md}.
 */
public class TableClothBlock extends BaseBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 1 / 16.0D, 1);

    public TableClothBlock(BlockProperties properties) {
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
